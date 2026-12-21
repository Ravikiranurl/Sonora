package com.sonora.music.data.innertube

import com.sonora.music.domain.AlbumSummary
import com.sonora.music.domain.ArtistSummary
import com.sonora.music.domain.AudioQuality
import com.sonora.music.domain.DetailPageData
import com.sonora.music.domain.DetailType
import com.sonora.music.domain.HomeSection
import com.sonora.music.domain.HomeShelfItem
import com.sonora.music.domain.MoodChip
import com.sonora.music.domain.PlaylistSummary
import com.sonora.music.domain.SearchFilter
import com.sonora.music.domain.SearchResults
import com.sonora.music.domain.ShelfItemType
import com.sonora.music.domain.Song
import com.sonora.music.domain.parseDurationText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class HomeFeedResult(
    val moods: List<MoodChip>,
    val sections: List<HomeSection>
)

data class ResolvedStream(
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val contentLength: Long,
    val userAgent: String,
    val expiresAtMs: Long
)

class InnerTubeClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val streamCache = ConcurrentHashMap<String, ResolvedStream>()
    private val jioSaavn = JioSaavnClient(httpClient)

    @Volatile
    private var visitorData: String? = null

    @Volatile
    var authCookie: String? = null

    private fun ensureVisitorData(): String? {
        visitorData?.let { if (it.isNotBlank()) return it }
        return runCatching {
            val reqBody = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20250129.01.00")
                        put("hl", "en")
                        put("gl", "US")
                    }
                }
            }
            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false")
                .post(reqBody.toString().toRequestBody(jsonMediaType))
                .header("User-Agent", WEB_USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val parsed = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                parsed.obj("responseContext")?.str("visitorData")?.also {
                    if (it.isNotBlank()) visitorData = it
                }
            }
        }.getOrNull()
    }

    private fun webRemixContext(hl: String = "en", gl: String = "US"): JsonObject = buildJsonObject {
        putJsonObject("client") {
            put("clientName", "WEB_REMIX")
            put("clientVersion", "1.20250129.01.00")
            put("hl", hl)
            put("gl", gl)
            visitorData?.let { put("visitorData", it) }
        }
    }

    private suspend fun postMusic(endpoint: String, body: JsonObject): JsonObject =
        withContext(Dispatchers.IO) {
            val url = "https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false"
            val cookie = authCookie
            val authHeader = YouTubeAuth.buildAuthorizationHeader(cookie, "https://music.youtube.com")
            val request = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody(jsonMediaType))
                .header("User-Agent", WEB_USER_AGENT)
                .header("Origin", "https://music.youtube.com")
                .header("X-Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", "1.20250129.01.00")
                .apply {
                    visitorData?.let { header("X-Goog-Visitor-Id", it) }
                    if (!cookie.isNullOrBlank() && !authHeader.isNullOrBlank()) {
                        header("Cookie", cookie)
                        header("Authorization", authHeader)
                        header("X-Goog-AuthUser", "0")
                    }
                }
                .build()

            httpClient.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("InnerTube $endpoint failed (${response.code})")
                }
                val parsed = json.parseToJsonElement(text).jsonObject
                parsed.obj("responseContext")?.str("visitorData")?.let {
                    if (it.isNotBlank()) visitorData = it
                }
                parsed
            }
        }

    suspend fun fetchAccountInfo(): YouTubeAccountInfo? {
        if (!YouTubeAuth.hasValidSession(authCookie)) return null
        val body = buildJsonObject {
            put("context", webRemixContext())
        }
        val root = runCatching { postMusic("account/account_menu", body) }.getOrNull() ?: return null
        return findAccountHeader(root)
    }

    private fun findAccountHeader(node: JsonObject): YouTubeAccountInfo? {
        val actions = node.arr("actions").orEmpty()
        for (action in actions) {
            val header = action.obj()
                ?.obj("openPopupAction")
                ?.obj("popup")
                ?.obj("multiPageMenuRenderer")
                ?.obj("header")
                ?.obj("activeAccountHeaderRenderer")
            if (header != null) {
                val name = extractRunsText(header.obj("accountName")) ?: "YouTube User"
                val handle = extractRunsText(header.obj("channelHandle"))
                    ?: extractRunsText(header.obj("email"))
                    .orEmpty()
                val avatar = extractBestThumbnailObject(header.obj("accountPhoto"))
                return YouTubeAccountInfo(name = name, handle = handle, avatarUrl = avatar)
            }
        }
        return null
    }

    suspend fun fetchHome(params: String? = null): HomeFeedResult = coroutineScope {
        val homeDeferred = async {
            runCatching { fetchBrowseFeed("FEmusic_home", params) }.getOrNull()
        }
        // Only enrich default For You feed so mood filtering stays focused
        val exploreDeferred = async<HomeFeedResult?> {
            if (params.isNullOrBlank()) runCatching { fetchBrowseFeed("FEmusic_explore", null) }.getOrNull()
            else null
        }
        val saavnDeferred = async<List<HomeSection>> {
            if (params.isNullOrBlank()) runCatching { jioSaavn.fetchTrendingShelf() }.getOrDefault(emptyList())
            else emptyList()
        }

        val homeFeed = homeDeferred.await()
        val exploreFeed = exploreDeferred.await()
        val saavnSections = saavnDeferred.await()

        val moods = homeFeed?.moods.orEmpty()
        val combinedSections = mutableListOf<HomeSection>()
        val seenTitles = mutableSetOf<String>()

        fun addUnique(list: List<HomeSection>) {
            for (sec in list) {
                val key = sec.title.trim().lowercase()
                if (sec.items.isNotEmpty() && seenTitles.add(key)) {
                    combinedSections.add(sec)
                }
            }
        }

        // Put instant-play Top Trending right up front alongside Home & Explore
        addUnique(homeFeed?.sections.orEmpty())
        addUnique(saavnSections)
        addUnique(exploreFeed?.sections.orEmpty())

        if (combinedSections.isEmpty() && homeFeed == null && exploreFeed == null) {
            throw IllegalStateException("Check your internet connection and try again.")
        }

        HomeFeedResult(moods = moods, sections = combinedSections)
    }

    private suspend fun fetchBrowseFeed(browseId: String, params: String?): HomeFeedResult {
        val body = buildJsonObject {
            put("context", webRemixContext())
            put("browseId", browseId)
            if (!params.isNullOrBlank()) {
                put("params", params)
            }
        }
        val root = postMusic("browse", body)
        val tabContent = root.obj("contents")
            ?.obj("singleColumnBrowseResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.obj()
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")

        val moods = mutableListOf<MoodChip>()
        val chipItems = tabContent?.obj("header")
            ?.obj("chipCloudRenderer")
            ?.arr("chips")
            .orEmpty()
        for (chip in chipItems) {
            val renderer = chip.obj()?.obj("chipCloudChipRenderer") ?: continue
            val title = extractRunsText(renderer.obj("text")) ?: continue
            val chipParams = renderer.obj("navigationEndpoint")
                ?.obj("browseEndpoint")
                ?.str("params") ?: continue
            if (title.isNotBlank() && chipParams.isNotBlank()) {
                moods.add(MoodChip(title = title, params = chipParams))
            }
        }

        val sections = mutableListOf<HomeSection>()
        val sectionArray = tabContent?.arr("contents").orEmpty()
        for (entry in sectionArray) {
            val sectionObj = entry.obj() ?: continue
            val carousel = sectionObj.obj("musicCarouselShelfRenderer")
            if (carousel != null) {
                parseCarouselShelf(carousel)?.let { sections.add(it) }
                continue
            }
            val grid = sectionObj.obj("gridRenderer")
            if (grid != null) {
                val title = extractRunsText(grid.obj("header")?.obj("gridHeaderRenderer")?.obj("title")) ?: "Discover"
                val items = grid.arr("items").orEmpty().mapNotNull {
                    it.obj()?.obj("musicTwoRowItemRenderer")?.let(::parseTwoRowItem)
                }
                if (items.isNotEmpty()) {
                    sections.add(HomeSection(title = title, items = items))
                }
            }
        }

        return HomeFeedResult(moods = moods, sections = sections)
    }

    private fun parseCarouselShelf(carousel: JsonObject): HomeSection? {
        val header = carousel.obj("header")?.obj("musicCarouselShelfBasicHeaderRenderer")
        val title = extractRunsText(header?.obj("title")) ?: return null
        val subtitle = extractRunsText(header?.obj("strapline"))
        val items = mutableListOf<HomeShelfItem>()

        for (raw in carousel.arr("contents").orEmpty()) {
            val obj = raw.obj() ?: continue
            obj.obj("musicTwoRowItemRenderer")?.let { twoRow ->
                parseTwoRowItem(twoRow)?.let(items::add)
            }
            obj.obj("musicResponsiveListItemRenderer")?.let { listItem ->
                parseResponsiveListItem(listItem)?.let { song ->
                    items.add(
                        HomeShelfItem(
                            id = song.id,
                            title = song.title,
                            subtitle = song.artist,
                            thumbnailUrl = song.thumbnailUrl,
                            type = ShelfItemType.SONG,
                            artistId = song.artistId,
                            browseId = song.albumId,
                            durationMs = song.durationMs,
                            isExplicit = song.isExplicit
                        )
                    )
                }
            }
        }
        return if (items.isEmpty()) null else HomeSection(title = title, subtitle = subtitle, items = items)
    }

    private fun parseTwoRowItem(renderer: JsonObject): HomeShelfItem? {
        val title = extractRunsText(renderer.obj("title")) ?: return null
        val subtitle = extractRunsText(renderer.obj("subtitle")).orEmpty()
        val thumb = extractBestThumbnail(renderer.obj("thumbnailRenderer"))
        val nav = renderer.obj("navigationEndpoint")
        val videoId = nav?.obj("watchEndpoint")?.str("videoId")
        val browseEndpoint = nav?.obj("browseEndpoint")
        val browseId = browseEndpoint?.str("browseId")
        val pageType = browseEndpoint?.obj("browseEndpointContextSupportedConfigs")
            ?.obj("browseEndpointContextMusicConfig")
            ?.str("pageType")

        val isExplicit = hasExplicitBadge(renderer.arr("subtitleBadges"))

        return when {
            !videoId.isNullOrBlank() -> HomeShelfItem(
                id = videoId,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = thumb,
                type = ShelfItemType.SONG,
                isExplicit = isExplicit
            )
            pageType == "MUSIC_PAGE_TYPE_ALBUM" && !browseId.isNullOrBlank() -> HomeShelfItem(
                id = browseId,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = thumb,
                type = ShelfItemType.ALBUM,
                browseId = browseId,
                isExplicit = isExplicit
            )
            pageType == "MUSIC_PAGE_TYPE_ARTIST" && !browseId.isNullOrBlank() -> HomeShelfItem(
                id = browseId,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = thumb,
                type = ShelfItemType.ARTIST,
                browseId = browseId,
                artistId = browseId
            )
            !browseId.isNullOrBlank() -> HomeShelfItem(
                id = browseId,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = thumb,
                type = ShelfItemType.PLAYLIST,
                browseId = browseId,
                playlistId = browseId
            )
            else -> null
        }
    }

    suspend fun fetchSearchSuggestions(query: String): List<String> {
        if (query.isBlank()) return emptyList()
        val body = buildJsonObject {
            put("context", webRemixContext())
            put("input", query)
        }
        val root = postMusic("music/get_search_suggestions", body)
        val out = mutableListOf<String>()
        for (content in root.arr("contents").orEmpty()) {
            val section = content.obj()?.obj("searchSuggestionsSectionRenderer") ?: continue
            for (item in section.arr("contents").orEmpty()) {
                val renderer = item.obj()?.obj("searchSuggestionRenderer") ?: continue
                val text = renderer.obj("navigationEndpoint")?.obj("searchEndpoint")?.str("query")
                    ?: extractRunsText(renderer.obj("suggestion"))
                if (!text.isNullOrBlank()) out.add(text)
            }
        }
        return out.distinct().take(8)
    }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL): SearchResults {
        val songs = mutableListOf<Song>()
        val albums = mutableListOf<AlbumSummary>()
        val artists = mutableListOf<ArtistSummary>()
        val playlists = mutableListOf<PlaylistSummary>()

        val ytRes = runCatching {
            val body = buildJsonObject {
                put("context", webRemixContext())
                put("query", query)
                filter.params?.let { put("params", it) }
            }
            postMusic("search", body)
        }.getOrNull()

        val sectionList = ytRes?.obj("contents")
            ?.obj("tabbedSearchResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.obj()
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            .orEmpty()

        for (sec in sectionList) {
            val secObj = sec.obj() ?: continue

            // Top card result
            secObj.obj("musicCardShelfRenderer")?.let { card ->
                val title = extractRunsText(card.obj("title"))
                val subtitle = extractRunsText(card.obj("subtitle")).orEmpty()
                val thumb = extractBestThumbnail(card.obj("thumbnail"))
                val nav = card.obj("title")?.arr("runs")?.firstOrNull()?.obj()?.obj("navigationEndpoint")
                    ?: card.obj("onTap")
                val videoId = nav?.obj("watchEndpoint")?.str("videoId")
                val browseId = nav?.obj("browseEndpoint")?.str("browseId")
                val pageType = nav?.obj("browseEndpoint")
                    ?.obj("browseEndpointContextSupportedConfigs")
                    ?.obj("browseEndpointContextMusicConfig")
                    ?.str("pageType")

                if (title != null) {
                    when {
                        !videoId.isNullOrBlank() -> songs.add(
                            Song(
                                id = videoId,
                                title = title,
                                artist = cleanSubtitleForArtist(subtitle),
                                durationMs = extractDurationFromText(subtitle),
                                thumbnailUrl = thumb
                            )
                        )
                        pageType == "MUSIC_PAGE_TYPE_ARTIST" && !browseId.isNullOrBlank() -> artists.add(
                            ArtistSummary(browseId = browseId, name = title, subscribers = subtitle, thumbnailUrl = thumb)
                        )
                        pageType == "MUSIC_PAGE_TYPE_ALBUM" && !browseId.isNullOrBlank() -> albums.add(
                            AlbumSummary(browseId = browseId, title = title, artist = subtitle, thumbnailUrl = thumb)
                        )
                        !browseId.isNullOrBlank() -> playlists.add(
                            PlaylistSummary(id = browseId, title = title, subtitle = subtitle, thumbnailUrl = thumb)
                        )
                    }
                }
            }

            // Handle BOTH direct musicShelfRenderer AND YouTube's newer itemSectionRenderer wrapper!
            val candidateRenderers = mutableListOf<JsonObject>()
            secObj.obj("musicShelfRenderer")?.arr("contents")?.forEach { entry ->
                entry.obj()?.obj("musicResponsiveListItemRenderer")?.let(candidateRenderers::add)
            }
            secObj.obj("itemSectionRenderer")?.arr("contents")?.forEach { entry ->
                val eObj = entry.obj() ?: return@forEach
                eObj.obj("musicResponsiveListItemRenderer")?.let(candidateRenderers::add)
                eObj.obj("musicShelfRenderer")?.arr("contents")?.forEach { nested ->
                    nested.obj()?.obj("musicResponsiveListItemRenderer")?.let(candidateRenderers::add)
                }
            }

            for (renderer in candidateRenderers) {
                when (val classified = classifyListItem(renderer)) {
                    is ClassifiedItem.SongItem -> songs.add(classified.song)
                    is ClassifiedItem.AlbumItem -> albums.add(classified.album)
                    is ClassifiedItem.ArtistItem -> artists.add(classified.artist)
                    is ClassifiedItem.PlaylistItem -> playlists.add(classified.playlist)
                    null -> Unit
                }
            }
        }

        // Fast JioSaavn fallback/enrichment when searching Songs or All
        if ((filter == SearchFilter.ALL || filter == SearchFilter.SONGS) && songs.size < 5) {
            val fallbackSongs = runCatching { jioSaavn.searchSongs(query, 15) }.getOrDefault(emptyList())
            songs.addAll(fallbackSongs)
        }

        return SearchResults(
            songs = songs.distinctBy { it.id },
            albums = albums.distinctBy { it.browseId },
            artists = artists.distinctBy { it.browseId },
            playlists = playlists.distinctBy { it.id }
        )
    }

    suspend fun fetchNextRadio(videoId: String): List<Song> {
        val body = buildJsonObject {
            put("context", webRemixContext())
            put("videoId", videoId)
            put("playlistId", "RDAMVM$videoId")
            put("isAudioOnly", true)
        }
        val root = postMusic("next", body)
        val contents = root.obj("contents")
            ?.obj("singleColumnMusicWatchNextResultsRenderer")
            ?.obj("tabbedRenderer")
            ?.obj("watchNextTabbedResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.obj()
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("musicQueueRenderer")
            ?.obj("content")
            ?.obj("playlistPanelRenderer")
            ?.arr("contents")
            .orEmpty()

        val songs = mutableListOf<Song>()
        for (entry in contents) {
            val renderer = entry.obj()?.obj("playlistPanelVideoRenderer") ?: continue
            val id = renderer.str("videoId") ?: continue
            val title = extractRunsText(renderer.obj("title")) ?: continue
            val longByline = renderer.obj("longBylineText") ?: renderer.obj("shortBylineText")
            val bylineRuns = longByline?.arr("runs").orEmpty()
            val artistRun = bylineRuns.firstOrNull()?.obj()
            val artist = artistRun?.str("text") ?: extractRunsText(longByline).orEmpty()
            val artistId = artistRun?.obj("navigationEndpoint")?.obj("browseEndpoint")?.str("browseId")
            val durationMs = parseDurationText(extractRunsText(renderer.obj("lengthText")))
            val thumb = extractBestThumbnailObject(renderer.obj("thumbnail"))
            songs.add(
                Song(
                    id = id,
                    title = title,
                    artist = artist,
                    artistId = artistId,
                    durationMs = durationMs,
                    thumbnailUrl = thumb
                )
            )
        }
        return songs.distinctBy { it.id }
    }

    suspend fun fetchAlbumOrPlaylist(browseId: String): DetailPageData {
        val normalizedId = if (browseId.startsWith("VL") || browseId.startsWith("MPRE") || browseId.startsWith("FEmusic")) {
            browseId
        } else if (browseId.startsWith("PL") || browseId.startsWith("OLAK") || browseId.startsWith("RDCLAK")) {
            "VL$browseId"
        } else {
            browseId
        }
        val body = buildJsonObject {
            put("context", webRemixContext())
            put("browseId", normalizedId)
        }
        val root = postMusic("browse", body)

        val header = root.obj("header")?.obj("musicDetailHeaderRenderer")
            ?: root.obj("header")?.obj("musicEditablePlaylistDetailHeaderRenderer")
                ?.obj("header")?.obj("musicDetailHeaderRenderer")
            ?: findResponsiveHeader(root)

        val title = extractRunsText(header?.obj("title")) ?: "Playlist"
        val subtitle = extractRunsText(header?.obj("subtitle")) ?: ""
        val description = extractRunsText(header?.obj("description"))
            ?: extractRunsText(header?.obj("secondSubtitle"))
        val thumbnail = extractBestThumbnail(header?.obj("thumbnail"))
            ?: extractBestThumbnail(header?.obj("croppedSquareThumbnail"))

        val songs = mutableListOf<Song>()
        val isAlbum = normalizedId.startsWith("MPRE") || subtitle.contains("Album", ignoreCase = true) ||
            subtitle.contains("EP", ignoreCase = true) || subtitle.contains("Single", ignoreCase = true)

        val sectionContents = extractBrowseSections(root)
        for (sec in sectionContents) {
            val secObj = sec.obj() ?: continue
            val shelfItems = secObj.obj("musicShelfRenderer")?.arr("contents")
                ?: secObj.obj("musicPlaylistShelfRenderer")?.arr("contents")
                ?: emptyList()
            for (item in shelfItems) {
                val renderer = item.obj()?.obj("musicResponsiveListItemRenderer") ?: continue
                parseResponsiveListItem(
                    renderer = renderer,
                    fallbackArtist = if (isAlbum) cleanSubtitleForArtist(subtitle) else null,
                    fallbackThumb = if (isAlbum) thumbnail else null,
                    fallbackAlbum = if (isAlbum) title else null,
                    fallbackAlbumId = if (isAlbum) normalizedId else null
                )?.let(songs::add)
            }
        }

        val yearRegex = Regex("\\b(19|20)\\d{2}\\b")
        val year = yearRegex.find(subtitle)?.value

        return DetailPageData(
            id = normalizedId,
            title = title,
            subtitle = subtitle,
            description = description,
            thumbnailUrl = thumbnail,
            type = if (isAlbum) DetailType.ALBUM else DetailType.PLAYLIST,
            songs = songs,
            year = year
        )
    }

    suspend fun fetchArtist(browseId: String): DetailPageData {
        val body = buildJsonObject {
            put("context", webRemixContext())
            put("browseId", browseId)
        }
        val root = postMusic("browse", body)
        val header = root.obj("header")?.obj("musicImmersiveHeaderRenderer")
            ?: root.obj("header")?.obj("musicVisualHeaderRenderer")
        val name = extractRunsText(header?.obj("title")) ?: "Artist"
        val description = extractRunsText(header?.obj("description"))
        val subscribers = extractRunsText(
            header?.obj("subscriptionButton")?.obj("subscribeButtonRenderer")?.obj("subscriberCountText")
        ) ?: "Artist"
        val thumbnail = extractBestThumbnail(header?.obj("thumbnail"))
            ?: extractBestThumbnail(header?.obj("foregroundThumbnail"))

        val songs = mutableListOf<Song>()
        val albums = mutableListOf<AlbumSummary>()

        for (sec in extractBrowseSections(root)) {
            val secObj = sec.obj() ?: continue
            secObj.obj("musicShelfRenderer")?.arr("contents")?.forEach { item ->
                item.obj()?.obj("musicResponsiveListItemRenderer")?.let { renderer ->
                    parseResponsiveListItem(renderer, fallbackArtist = name)?.let(songs::add)
                }
            }
            secObj.obj("musicCarouselShelfRenderer")?.arr("contents")?.forEach { item ->
                item.obj()?.obj("musicTwoRowItemRenderer")?.let { twoRow ->
                    val parsed = parseTwoRowItem(twoRow) ?: return@let
                    if (parsed.type == ShelfItemType.ALBUM && parsed.browseId != null) {
                        albums.add(
                            AlbumSummary(
                                browseId = parsed.browseId,
                                title = parsed.title,
                                artist = name,
                                year = parsed.subtitle,
                                thumbnailUrl = parsed.thumbnailUrl,
                                isExplicit = parsed.isExplicit
                            )
                        )
                    }
                }
            }
        }

        return DetailPageData(
            id = browseId,
            title = name,
            subtitle = subscribers,
            description = description,
            thumbnailUrl = thumbnail,
            type = DetailType.ARTIST,
            songs = songs.distinctBy { it.id },
            relatedAlbums = albums.distinctBy { it.browseId }
        )
    }

    suspend fun resolveAudioStream(
        videoId: String,
        quality: AudioQuality = AudioQuality.HIGH,
        forceRefresh: Boolean = false,
        title: String = "",
        artist: String = "",
        durationMs: Long = 0L
    ): ResolvedStream = withContext(Dispatchers.IO) {
        val cacheKey = "${videoId}_${quality.name}"
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            streamCache[cacheKey]?.let { cached ->
                if (cached.expiresAtMs > now + 60_000L) {
                    return@withContext cached
                }
            }
        }

        val errors = mutableListOf<String>()

        // Tier 1: Direct full-length 320/160/96 kbps AAC MP4 via JioSaavn API
        // (Zero PoToken, zero 1MB CDN range cutoff, instant seeking across entire track)
        if (title.isNotBlank()) {
            try {
                val saavnStream = jioSaavn.resolveStream(title, artist, durationMs, quality)
                if (saavnStream != null) {
                    streamCache[cacheKey] = saavnStream
                    return@withContext saavnStream
                }
            } catch (e: Exception) {
                errors.add("JioSaavn: ${e.message}")
            }
        }

        // Tier 2: YouTube Music InnerTube (ANDROID_VR 1.65.10 / ANDROID / IOS with visitorData)
        if (!videoId.startsWith("saavn_")) {
            val vd = ensureVisitorData()
            for (profile in PLAYER_PROFILES) {
                try {
                    val stream = fetchStreamWithProfile(videoId, profile, quality, vd)
                    if (stream != null) {
                        streamCache[cacheKey] = stream
                        return@withContext stream
                    }
                } catch (e: Exception) {
                    errors.add("${profile.clientName}: ${e.message}")
                }
            }
        }

        // Tier 3: Audius Open Network fallback (verified HTTP 206 full-track streaming)
        if (title.isNotBlank()) {
            try {
                val audiusStream = jioSaavn.resolveAudiusFallback(title, artist)
                if (audiusStream != null) {
                    streamCache[cacheKey] = audiusStream
                    return@withContext audiusStream
                }
            } catch (e: Exception) {
                errors.add("Audius: ${e.message}")
            }
        }

        throw IllegalStateException("Unable to resolve playable audio stream for $videoId (${errors.take(3).joinToString("; ")})")
    }

    private fun fetchStreamWithProfile(
        videoId: String,
        profile: ClientProfile,
        quality: AudioQuality,
        visitorId: String?
    ): ResolvedStream? {
        val body = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", profile.clientName)
                    put("clientVersion", profile.clientVersion)
                    profile.androidSdkVersion?.let { put("androidSdkVersion", it) }
                    profile.deviceMake?.let { put("deviceMake", it) }
                    profile.deviceModel?.let { put("deviceModel", it) }
                    profile.osName?.let { put("osName", it) }
                    profile.osVersion?.let { put("osVersion", it) }
                    visitorId?.let { put("visitorData", it) }
                    put("hl", "en")
                    put("gl", "US")
                    put("utcOffsetMinutes", 0)
                }
            }
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }

        val request = Request.Builder()
            .url("${profile.baseUrl}/youtubei/v1/player?prettyPrint=false")
            .post(body.toString().toRequestBody(jsonMediaType))
            .header("User-Agent", profile.userAgent)
            .header("X-YouTube-Client-Name", profile.clientId)
            .header("X-YouTube-Client-Version", profile.clientVersion)
            .apply { visitorId?.let { header("X-Goog-Visitor-Id", it) } }
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val text = response.body?.string().orEmpty()
            val root = json.parseToJsonElement(text).jsonObject
            val status = root.obj("playabilityStatus")?.str("status")
            if (status != null && status != "OK") return null

            val streamingData = root.obj("streamingData") ?: return null
            val expiresInSec = streamingData.str("expiresInSeconds")?.toLongOrNull() ?: 18_000L
            val adaptiveFormats = streamingData.arr("adaptiveFormats").orEmpty()

            val audioCandidates = adaptiveFormats.mapNotNull { el ->
                val f = el.obj() ?: return@mapNotNull null
                val mime = f.str("mimeType") ?: return@mapNotNull null
                if (!mime.startsWith("audio/")) return@mapNotNull null
                val url = f.str("url") ?: return@mapNotNull null
                if (url.isBlank()) return@mapNotNull null
                val bitrate = f.int("bitrate") ?: f.int("averageBitrate") ?: 0
                val contentLength = f.str("contentLength")?.toLongOrNull() ?: -1L
                AudioCandidate(url = url, mimeType = mime, bitrate = bitrate, contentLength = contentLength)
            }

            if (audioCandidates.isEmpty()) return null
            val picked = pickBestAudio(audioCandidates, quality)
            return ResolvedStream(
                url = picked.url,
                mimeType = picked.mimeType.substringBefore(";"),
                bitrate = picked.bitrate,
                contentLength = picked.contentLength,
                userAgent = profile.userAgent,
                expiresAtMs = System.currentTimeMillis() + expiresInSec * 1000L
            )
        }
    }

    private fun fetchStreamFromPiped(
        baseUrl: String,
        videoId: String,
        quality: AudioQuality
    ): ResolvedStream? {
        val req = Request.Builder()
            .url("$baseUrl/streams/$videoId")
            .header("User-Agent", WEB_USER_AGENT)
            .build()
        httpClient.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return null
            val text = response.body?.string().orEmpty()
            val root = json.parseToJsonElement(text).jsonObject
            val streams = root.arr("audioStreams").orEmpty()
            val candidates = streams.mapNotNull { el ->
                val o = el.obj() ?: return@mapNotNull null
                val url = o.str("url") ?: return@mapNotNull null
                val mime = o.str("mimeType") ?: "audio/mp4"
                val bitrate = o.int("bitrate") ?: 0
                val size = o.long("contentLength") ?: -1L
                if (url.isBlank()) return@mapNotNull null
                AudioCandidate(url = url, mimeType = mime, bitrate = bitrate, contentLength = size)
            }
            if (candidates.isEmpty()) return null
            val picked = pickBestAudio(candidates, quality)
            return ResolvedStream(
                url = picked.url,
                mimeType = picked.mimeType.substringBefore(";"),
                bitrate = picked.bitrate,
                contentLength = picked.contentLength,
                userAgent = WEB_USER_AGENT,
                expiresAtMs = System.currentTimeMillis() + 3_600_000L
            )
        }
    }

    private fun pickBestAudio(candidates: List<AudioCandidate>, quality: AudioQuality): AudioCandidate {
        val targetBps = quality.targetBitrateKbps * 1000
        return when (quality) {
            AudioQuality.LOW -> candidates.minByOrNull { it.bitrate } ?: candidates.first()
            AudioQuality.MEDIUM -> candidates.minByOrNull { kotlin.math.abs(it.bitrate - targetBps) } ?: candidates.first()
            AudioQuality.HIGH -> candidates.sortedWith(
                compareByDescending<AudioCandidate> { it.mimeType.contains("mp4", ignoreCase = true) || it.mimeType.contains("opus", ignoreCase = true) }
                    .thenByDescending { it.bitrate }
            ).first()
        }
    }

    private sealed class ClassifiedItem {
        data class SongItem(val song: Song) : ClassifiedItem()
        data class AlbumItem(val album: AlbumSummary) : ClassifiedItem()
        data class ArtistItem(val artist: ArtistSummary) : ClassifiedItem()
        data class PlaylistItem(val playlist: PlaylistSummary) : ClassifiedItem()
    }

    private fun classifyListItem(renderer: JsonObject): ClassifiedItem? {
        val flexColumns = renderer.arr("flexColumns").orEmpty()
        val firstCol = flexColumns.getOrNull(0)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")
        val title = extractRunsText(firstCol) ?: return null
        val secondCol = flexColumns.getOrNull(1)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")
        val subtitle = extractRunsText(secondCol).orEmpty()
        val thumb = extractBestThumbnail(renderer.obj("thumbnail"))
        val isExplicit = hasExplicitBadge(renderer.arr("badges"))

        val videoId = renderer.obj("playlistItemData")?.str("videoId")
            ?: firstCol?.arr("runs")?.firstOrNull()?.obj()
                ?.obj("navigationEndpoint")?.obj("watchEndpoint")?.str("videoId")
            ?: renderer.obj("overlay")?.obj("musicItemThumbnailOverlayRenderer")
                ?.obj("content")?.obj("musicPlayButtonRenderer")
                ?.obj("playNavigationEndpoint")?.obj("watchEndpoint")?.str("videoId")

        val navBrowse = renderer.obj("navigationEndpoint")?.obj("browseEndpoint")
        val browseId = navBrowse?.str("browseId")
        val pageType = navBrowse?.obj("browseEndpointContextSupportedConfigs")
            ?.obj("browseEndpointContextMusicConfig")
            ?.str("pageType")

        return when {
            !videoId.isNullOrBlank() -> {
                val runs = secondCol?.arr("runs").orEmpty()
                val artistRun = runs.firstOrNull { r ->
                    val t = r.obj()?.str("text").orEmpty()
                    t != "Song" && t != "Video" && t != " • " && t != "·" && t.isNotBlank()
                }?.obj()
                val artist = artistRun?.str("text") ?: cleanSubtitleForArtist(subtitle)
                val artistId = artistRun?.obj("navigationEndpoint")?.obj("browseEndpoint")?.str("browseId")
                val fixedDuration = renderer.arr("fixedColumns")?.firstOrNull()?.obj()
                    ?.obj("musicResponsiveListItemFixedColumnRenderer")
                    ?.obj("text")?.let(::extractRunsText)
                val durationMs = parseDurationText(fixedDuration).takeIf { it > 0L }
                    ?: extractDurationFromText(subtitle)
                ClassifiedItem.SongItem(
                    Song(
                        id = videoId,
                        title = title,
                        artist = artist,
                        artistId = artistId,
                        durationMs = durationMs,
                        thumbnailUrl = thumb,
                        isExplicit = isExplicit
                    )
                )
            }
            pageType == "MUSIC_PAGE_TYPE_ALBUM" && !browseId.isNullOrBlank() -> ClassifiedItem.AlbumItem(
                AlbumSummary(
                    browseId = browseId,
                    title = title,
                    artist = cleanSubtitleForArtist(subtitle),
                    year = Regex("\\b(19|20)\\d{2}\\b").find(subtitle)?.value,
                    thumbnailUrl = thumb,
                    isExplicit = isExplicit
                )
            )
            pageType == "MUSIC_PAGE_TYPE_ARTIST" && !browseId.isNullOrBlank() -> ClassifiedItem.ArtistItem(
                ArtistSummary(
                    browseId = browseId,
                    name = title,
                    subscribers = subtitle,
                    thumbnailUrl = thumb
                )
            )
            !browseId.isNullOrBlank() -> ClassifiedItem.PlaylistItem(
                PlaylistSummary(
                    id = browseId,
                    title = title,
                    subtitle = subtitle,
                    thumbnailUrl = thumb
                )
            )
            else -> null
        }
    }

    private fun parseResponsiveListItem(
        renderer: JsonObject,
        fallbackArtist: String? = null,
        fallbackThumb: String? = null,
        fallbackAlbum: String? = null,
        fallbackAlbumId: String? = null
    ): Song? {
        val flexColumns = renderer.arr("flexColumns").orEmpty()
        val firstCol = flexColumns.getOrNull(0)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")
        val title = extractRunsText(firstCol) ?: return null
        val secondCol = flexColumns.getOrNull(1)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")
        val subtitle = extractRunsText(secondCol).orEmpty()

        val videoId = renderer.obj("playlistItemData")?.str("videoId")
            ?: firstCol?.arr("runs")?.firstOrNull()?.obj()
                ?.obj("navigationEndpoint")?.obj("watchEndpoint")?.str("videoId")
            ?: renderer.obj("overlay")?.obj("musicItemThumbnailOverlayRenderer")
                ?.obj("content")?.obj("musicPlayButtonRenderer")
                ?.obj("playNavigationEndpoint")?.obj("watchEndpoint")?.str("videoId")
            ?: return null

        val fixedDuration = renderer.arr("fixedColumns")?.firstOrNull()?.obj()
            ?.obj("musicResponsiveListItemFixedColumnRenderer")
            ?.obj("text")?.let(::extractRunsText)
        val durationMs = parseDurationText(fixedDuration).takeIf { it > 0L }
            ?: extractDurationFromText(subtitle)

        val artist = cleanSubtitleForArtist(subtitle).ifBlank { fallbackArtist.orEmpty() }
        val artistId = secondCol?.arr("runs")?.firstOrNull()?.obj()
            ?.obj("navigationEndpoint")?.obj("browseEndpoint")?.str("browseId")

        return Song(
            id = videoId,
            title = title,
            artist = artist,
            artistId = artistId,
            album = fallbackAlbum,
            albumId = fallbackAlbumId,
            durationMs = durationMs,
            thumbnailUrl = extractBestThumbnail(renderer.obj("thumbnail")) ?: fallbackThumb,
            isExplicit = hasExplicitBadge(renderer.arr("badges"))
        )
    }

    private fun extractBrowseSections(root: JsonObject): List<JsonElement> {
        val singleCol = root.obj("contents")?.obj("singleColumnBrowseResultsRenderer")
            ?.arr("tabs")?.firstOrNull()?.obj()
            ?.obj("tabRenderer")?.obj("content")?.obj("sectionListRenderer")?.arr("contents")
        if (singleCol != null) return singleCol

        val twoColMain = root.obj("contents")?.obj("twoColumnBrowseResultsRenderer")
            ?.obj("secondaryContents")?.obj("sectionListRenderer")?.arr("contents")
        if (twoColMain != null) return twoColMain

        return emptyList()
    }

    private fun findResponsiveHeader(root: JsonObject): JsonObject? {
        return root.obj("contents")?.obj("twoColumnBrowseResultsRenderer")
            ?.arr("tabs")?.firstOrNull()?.obj()
            ?.obj("tabRenderer")?.obj("content")?.obj("sectionListRenderer")
            ?.arr("contents")?.firstOrNull()?.obj()
            ?.obj("musicResponsiveHeaderRenderer")
    }

    private fun extractRunsText(node: JsonObject?): String? {
        if (node == null) return null
        node.str("simpleText")?.let { return it }
        val runs = node.arr("runs") ?: return null
        val joined = runs.mapNotNull { it.obj()?.str("text") }.joinToString("")
        return joined.ifBlank { null }
    }

    private fun extractBestThumbnail(wrapper: JsonObject?): String? {
        if (wrapper == null) return null
        val direct = wrapper.obj("musicThumbnailRenderer")?.obj("thumbnail")
            ?: wrapper.obj("croppedSquareThumbnailRenderer")?.obj("thumbnail")
            ?: wrapper.obj("thumbnail")
            ?: wrapper
        return extractBestThumbnailObject(direct)
    }

    private fun extractBestThumbnailObject(thumbnailObj: JsonObject?): String? {
        val list = thumbnailObj?.arr("thumbnails") ?: return null
        return list.mapNotNull { it.obj() }
            .maxByOrNull { (it.int("width") ?: 0) * (it.int("height") ?: 0) }
            ?.str("url")
            ?.let { raw ->
                if (raw.startsWith("//")) "https:$raw" else raw
            }
    }

    private fun hasExplicitBadge(badges: JsonArray?): Boolean {
        if (badges == null) return false
        return badges.any { b ->
            b.obj()?.obj("musicInlineBadgeRenderer")?.obj("icon")?.str("iconType") == "MUSIC_EXPLICIT_BADGE"
        }
    }

    private fun cleanSubtitleForArtist(subtitle: String): String {
        val parts = subtitle.split(" • ", " · ").map { it.trim() }.filter { it.isNotBlank() }
        val filtered = parts.filterNot { p ->
            p.equals("Song", true) || p.equals("Video", true) || p.equals("Album", true) ||
                p.equals("EP", true) || p.equals("Single", true) || p.equals("Playlist", true) ||
                Regex("^\\d+:\\d{2}(:\\d{2})?$").matches(p) ||
                Regex("^\\d+(\\.\\d+)?[KMB]?\\s+plays?$", RegexOption.IGNORE_CASE).matches(p) ||
                Regex("^\\d+(\\.\\d+)?[KMB]?\\s+views?$", RegexOption.IGNORE_CASE).matches(p) ||
                Regex("^(19|20)\\d{2}$").matches(p)
        }
        return filtered.firstOrNull() ?: parts.firstOrNull().orEmpty()
    }

    private fun extractDurationFromText(subtitle: String): Long {
        val match = Regex("\\b(\\d{1,2}:\\d{2}(?::\\d{2})?)\\b").find(subtitle)
        return parseDurationText(match?.groupValues?.getOrNull(1))
    }

    private data class AudioCandidate(
        val url: String,
        val mimeType: String,
        val bitrate: Int,
        val contentLength: Long
    )

    private data class ClientProfile(
        val clientName: String,
        val clientId: String,
        val clientVersion: String,
        val baseUrl: String,
        val userAgent: String,
        val androidSdkVersion: Int? = null,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val osName: String? = null,
        val osVersion: String? = null
    )

    companion object {
        private const val WEB_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0.0.0 Safari/537.36"

        private val PLAYER_PROFILES = listOf(
            ClientProfile(
                clientName = "ANDROID_VR",
                clientId = "28",
                clientVersion = "1.65.10",
                baseUrl = "https://www.youtube.com",
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                androidSdkVersion = 32,
                deviceMake = "Oculus",
                deviceModel = "Quest 3",
                osName = "Android",
                osVersion = "12L"
            ),
            ClientProfile(
                clientName = "ANDROID",
                clientId = "3",
                clientVersion = "20.10.38",
                baseUrl = "https://www.youtube.com",
                userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
                androidSdkVersion = 34,
                osName = "Android",
                osVersion = "14"
            ),
            ClientProfile(
                clientName = "IOS",
                clientId = "5",
                clientVersion = "20.03.02",
                baseUrl = "https://www.youtube.com",
                userAgent = "com.google.ios.youtube/20.03.02 (iPhone16,2; U; CPU iOS 18_2 like Mac OS X;)",
                deviceMake = "Apple",
                deviceModel = "iPhone16,2",
                osName = "iPhone",
                osVersion = "18.2.22C152"
            )
        )
    }
}

private fun JsonElement.obj(): JsonObject? = this as? JsonObject
private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
