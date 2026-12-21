package com.sonora.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.music.domain.DetailType
import com.sonora.music.domain.Song
import com.sonora.music.ui.components.AuroraAmbientBackground
import com.sonora.music.ui.components.CreatePlaylistDialog
import com.sonora.music.ui.components.FloatingMiniPlayer
import com.sonora.music.ui.components.FullPlayerOverlay
import com.sonora.music.ui.components.GlassCard
import com.sonora.music.ui.components.PlaylistPickerSheet
import com.sonora.music.ui.components.SongOptionsSheet
import com.sonora.music.ui.components.bounceClick
import com.sonora.music.ui.screens.DetailScreen
import com.sonora.music.ui.screens.HomeScreen
import com.sonora.music.ui.screens.LibraryScreen
import com.sonora.music.ui.screens.SearchScreen
import com.sonora.music.ui.screens.SettingsScreen
import com.sonora.music.ui.screens.YouTubeLoginScreen
import com.sonora.music.ui.theme.LocalSonoraColors

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    SEARCH("Search", Icons.Rounded.Search, Icons.Outlined.Search),
    LIBRARY("Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun SonoraMainScreen(viewModel: SonoraViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val likedSongs by viewModel.likedSongs.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val downloadedSongs by viewModel.downloadedSongs.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedIds.collectAsStateWithLifecycle()
    val downloadTotalBytes by viewModel.downloadTotalBytes.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val localSongs by viewModel.localSongs.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val extra = LocalSonoraColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var showingDetail by remember { mutableStateOf(false) }
    var showingLogin by remember { mutableStateOf(false) }
    var lastDetailRequest by remember { mutableStateOf<Pair<String, DetailType>?>(null) }
    var playerExpanded by remember { mutableStateOf(false) }

    var optionSong by remember { mutableStateOf<Song?>(null) }
    var optionRemoveFromPlaylistId by remember { mutableStateOf<String?>(null) }
    var pickerSong by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var pendingSongForNewPlaylist by remember { mutableStateOf<Song?>(null) }
    var editingPlaylist by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    BackHandler(enabled = showingLogin) {
        showingLogin = false
    }
    BackHandler(enabled = !showingLogin && playerExpanded) {
        playerExpanded = false
    }
    BackHandler(enabled = !showingLogin && !playerExpanded && showingDetail) {
        showingDetail = false
    }

    val openRemoteDetail: (String, DetailType) -> Unit = { id, type ->
        lastDetailRequest = id to type
        showingDetail = true
        viewModel.openRemoteDetail(id, type)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Ambient drifting & breathing GPU-blurred Aurora backdrop across the entire app
        AuroraAmbientBackground()

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (playerState.currentSong != null) 168.dp else 94.dp)
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .navigationBarsPadding()
                        .padding(bottom = 10.dp)
                ) {
                    FloatingMiniPlayer(
                        playerState = playerState,
                        onExpand = { playerExpanded = true },
                        onTogglePlayPause = { viewModel.player.togglePlayPause() },
                        onSkipNext = { viewModel.player.skipNext() },
                        onSkipPrevious = { viewModel.player.skipPrevious() },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    FloatingGlassDock(
                        activeTab = activeTab,
                        onSelectTab = { tab ->
                            activeTab = tab
                            showingDetail = false
                        }
                    )
                }
            }
        ) { innerPadding ->
            val contentBottomPadding = PaddingValues(
                bottom = innerPadding.calculateBottomPadding()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                AnimatedContent(
                    targetState = if (showingDetail) null else activeTab,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(tween(260), initialScale = 0.97f)) togetherWith
                            (fadeOut(tween(170)) + scaleOut(tween(170), targetScale = 0.98f))
                    },
                    label = "screenTransition"
                ) { tab ->
                    if (tab == null) {
                        DetailScreen(
                            detailState = detailState,
                            currentSongId = playerState.currentSong?.id,
                            isPlaying = playerState.isPlaying,
                            downloadedIds = downloadedIds,
                            bottomPadding = contentBottomPadding,
                            onBack = { showingDetail = false },
                            onRetry = {
                                lastDetailRequest?.let { (id, type) -> viewModel.openRemoteDetail(id, type) }
                            },
                            onPlayAll = { songs, startIdx, label, shuffle ->
                                viewModel.player.playQueue(songs, startIdx, label, shuffle)
                            },
                            onSongMore = { song ->
                                optionSong = song
                                val curDetail = detailState.data
                                optionRemoveFromPlaylistId = if (curDetail?.isUserCreated == true) curDetail.id else null
                            },
                            onOpenAlbum = { albumId -> openRemoteDetail(albumId, DetailType.ALBUM) },
                            onEditPlaylist = { id, name, desc -> editingPlaylist = Triple(id, name, desc) },
                            onDeletePlaylist = { id ->
                                viewModel.deletePlaylist(id)
                                showingDetail = false
                            }
                        )
                    } else {
                        when (tab) {
                            MainTab.HOME -> HomeScreen(
                                homeState = homeState,
                                recentlyPlayed = recentlyPlayed,
                                likedCount = likedSongs.size,
                                downloadCount = downloadedSongs.size,
                                likedIds = likedIds,
                                currentSongId = playerState.currentSong?.id,
                                isPlaying = playerState.isPlaying,
                                downloadedIds = downloadedIds,
                                accountAvatarUrl = settings.ytAccountAvatarUrl,
                                isSignedIn = settings.isSignedIn,
                                bottomPadding = contentBottomPadding,
                                onMoodClick = { params -> viewModel.loadHome(params) },
                                onShelfItemClick = { item ->
                                    viewModel.handleShelfItemClick(item, openRemoteDetail)
                                },
                                onPlaySong = { song -> viewModel.player.playSong(song, "Quick Picks") },
                                onPlayQueue = { list, label, shuffle ->
                                    viewModel.player.playQueue(list, 0, label, shuffle)
                                },
                                onToggleLike = viewModel::toggleLike,
                                onSongMore = { song ->
                                    optionSong = song
                                    optionRemoveFromPlaylistId = null
                                },
                                onQuickSearchClick = { activeTab = MainTab.SEARCH },
                                onVibeSearch = { q ->
                                    activeTab = MainTab.SEARCH
                                    viewModel.executeSearch(q)
                                },
                                onOpenLiked = {
                                    lastDetailRequest = null
                                    showingDetail = true
                                    viewModel.openLikedSongsDetail()
                                },
                                onOpenDownloads = {
                                    lastDetailRequest = null
                                    showingDetail = true
                                    viewModel.openDownloadsDetail()
                                },
                                onOpenLibrary = { activeTab = MainTab.LIBRARY },
                                onAccountClick = {
                                    if (settings.isSignedIn) activeTab = MainTab.SETTINGS
                                    else showingLogin = true
                                },
                                onRetry = { viewModel.loadHome(homeState.selectedMoodParams) }
                            )

                            MainTab.SEARCH -> SearchScreen(
                                searchState = searchState,
                                recentSearches = settings.recentSearches,
                                currentSongId = playerState.currentSong?.id,
                                isPlaying = playerState.isPlaying,
                                downloadedIds = downloadedIds,
                                bottomPadding = contentBottomPadding,
                                onQueryChange = viewModel::onSearchQueryChange,
                                onSearch = { q -> viewModel.executeSearch(q) },
                                onFilterSelect = viewModel::onSearchFilterSelect,
                                onRemoveRecent = viewModel::removeRecentSearch,
                                onClearRecents = viewModel::clearRecentSearches,
                                onPlaySong = { song -> viewModel.player.playSong(song, "Search") },
                                onSongMore = { song ->
                                    optionSong = song
                                    optionRemoveFromPlaylistId = null
                                },
                                onOpenDetail = openRemoteDetail
                            )

                            MainTab.LIBRARY -> LibraryScreen(
                                likedCount = likedSongs.size,
                                downloadCount = downloadedSongs.size,
                                playlists = playlists,
                                localSongs = localSongs,
                                recentlyPlayed = recentlyPlayed,
                                currentSongId = playerState.currentSong?.id,
                                isPlaying = playerState.isPlaying,
                                downloadedIds = downloadedIds,
                                bottomPadding = contentBottomPadding,
                                onCreatePlaylist = {
                                    pendingSongForNewPlaylist = null
                                    showCreatePlaylistDialog = true
                                },
                                onOpenLiked = {
                                    lastDetailRequest = null
                                    showingDetail = true
                                    viewModel.openLikedSongsDetail()
                                },
                                onOpenDownloads = {
                                    lastDetailRequest = null
                                    showingDetail = true
                                    viewModel.openDownloadsDetail()
                                },
                                onOpenPlaylist = { plId ->
                                    lastDetailRequest = null
                                    showingDetail = true
                                    viewModel.openUserPlaylistDetail(plId)
                                },
                                onScanLocal = viewModel::refreshLocalAudio,
                                onPlaySong = { song, list, label ->
                                    val idx = list.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                    viewModel.player.playQueue(list, idx, label)
                                },
                                onSongMore = { song ->
                                    optionSong = song
                                    optionRemoveFromPlaylistId = null
                                }
                            )

                            MainTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                downloadBytes = downloadTotalBytes,
                                bottomPadding = contentBottomPadding,
                                onThemeModeChange = viewModel::setThemeMode,
                                onDynamicAccentChange = viewModel::setDynamicAccent,
                                onAudioQualityChange = viewModel::setAudioQuality,
                                onSkipSilenceChange = viewModel::setSkipSilence,
                                onAutoplayRadioChange = viewModel::setAutoplayRadio,
                                onClearLyricsCache = viewModel::clearLyricsCache,
                                onClearHistory = viewModel::clearHistory,
                                onSignInClick = { showingLogin = true },
                                onSignOutClick = viewModel::signOutYouTube
                            )
                        }
                    }
                }
            }
        }

        // Full-screen Now Playing Overlay
        AnimatedVisibility(
            visible = playerExpanded && playerState.currentSong != null,
            enter = slideInVertically(tween(340), initialOffsetY = { it }) + fadeIn(tween(220)),
            exit = slideOutVertically(tween(280), targetOffsetY = { it }) + fadeOut(tween(180))
        ) {
            val currentSong = playerState.currentSong
            FullPlayerOverlay(
                playerState = playerState,
                lyricsState = lyricsState,
                isLiked = currentSong?.id in likedIds,
                skipSilence = settings.skipSilence,
                onDismiss = { playerExpanded = false },
                onTogglePlayPause = { viewModel.player.togglePlayPause() },
                onSeek = { ms -> viewModel.player.seekTo(ms) },
                onSkipNext = { viewModel.player.skipNext() },
                onSkipPrevious = { viewModel.player.skipPrevious() },
                onToggleShuffle = { viewModel.player.toggleShuffle() },
                onCycleRepeat = { viewModel.player.cycleRepeatMode() },
                onToggleLike = { currentSong?.let(viewModel::toggleLike) },
                onMoreOptions = {
                    currentSong?.let {
                        optionSong = it
                        optionRemoveFromPlaylistId = null
                    }
                },
                onRetry = { viewModel.player.retryCurrent() },
                onSelectQueueIndex = { idx -> viewModel.player.skipToQueueIndex(idx) },
                onMoveQueueItem = { from, to -> viewModel.player.moveQueueItem(from, to) },
                onRemoveQueueItem = { idx -> viewModel.player.removeFromQueue(idx) },
                onClearQueue = { viewModel.player.clearQueue() },
                onSetSpeed = { sp -> viewModel.player.setPlaybackSpeed(sp) },
                onSetSleepTimer = viewModel::setSleepTimer,
                onToggleSkipSilence = viewModel::setSkipSilence
            )
        }
        // Full-screen YouTube / Google Login WebView Overlay
        AnimatedVisibility(
            visible = showingLogin,
            enter = slideInVertically(tween(300), initialOffsetY = { it }) + fadeIn(tween(200)),
            exit = slideOutVertically(tween(260), targetOffsetY = { it }) + fadeOut(tween(180))
        ) {
            YouTubeLoginScreen(
                onBack = { showingLogin = false },
                onLoginSuccess = { cookie ->
                    showingLogin = false
                    viewModel.onYouTubeLoginSuccess(cookie)
                }
            )
        }
    }

    // Shared Bottom Sheets & Dialogs
    optionSong?.let { song ->
        val removeFromId = optionRemoveFromPlaylistId
        SongOptionsSheet(
            song = song,
            isLiked = song.id in likedIds,
            isDownloaded = song.id in downloadedIds,
            downloadInfo = activeDownloads[song.id],
            onDismiss = {
                optionSong = null
                optionRemoveFromPlaylistId = null
            },
            onToggleLike = { viewModel.toggleLike(song) },
            onAddToPlaylist = { pickerSong = song },
            onPlayNext = {
                viewModel.player.addToQueueNext(song)
                viewModel.showToast("Will play next")
            },
            onAddToQueue = {
                viewModel.player.addToQueueEnd(song)
                viewModel.showToast("Added to queue")
            },
            onToggleDownload = { viewModel.toggleDownload(song) },
            onOpenArtist = song.artistId?.let { artistId ->
                {
                    playerExpanded = false
                    openRemoteDetail(artistId, DetailType.ARTIST)
                }
            },
            onRemoveFromPlaylist = removeFromId?.let { plId ->
                { viewModel.removeSongFromPlaylist(plId, song.id) }
            }
        )
    }

    pickerSong?.let { song ->
        PlaylistPickerSheet(
            playlists = playlists,
            onDismiss = { pickerSong = null },
            onSelectPlaylist = { pl -> viewModel.addSongToPlaylist(pl.id, pl.name, song) },
            onCreateNew = {
                pendingSongForNewPlaylist = song
                showCreatePlaylistDialog = true
            }
        )
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = {
                showCreatePlaylistDialog = false
                pendingSongForNewPlaylist = null
            },
            onConfirm = { name, desc ->
                viewModel.createPlaylist(name, desc, pendingSongForNewPlaylist)
                showCreatePlaylistDialog = false
                pendingSongForNewPlaylist = null
            }
        )
    }

    editingPlaylist?.let { (id, name, desc) ->
        CreatePlaylistDialog(
            initialName = name,
            initialDescription = desc,
            title = "Edit playlist",
            confirmLabel = "Save",
            onDismiss = { editingPlaylist = null },
            onConfirm = { newName, newDesc ->
                viewModel.renamePlaylist(id, newName, newDesc)
                editingPlaylist = null
            }
        )
    }
}

@Composable
private fun FloatingGlassDock(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val extra = LocalSonoraColors.current
    val isLight = !extra.isAmoled && MaterialTheme.colorScheme.background.red > 0.7f
    val dockTint = if (isLight) Color.White.copy(alpha = 0.88f) else Color(0xFF12121A).copy(alpha = 0.84f)

    GlassCard(
        shape = CircleShape,
        tint = dockTint,
        borderAlpha = 0.22f,
        elevation = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val tint = if (selected) extra.accent else extra.textMuted
                val pillWidth by animateDpAsState(
                    targetValue = if (selected) 94.dp else 46.dp,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "dockPill"
                )
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .width(pillWidth)
                        .clip(CircleShape)
                        .background(
                            if (selected) extra.accent.copy(alpha = 0.2f) else Color.Transparent
                        )
                        .bounceClick(pressedScale = 0.9f) { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        AnimatedVisibility(visible = selected) {
                            Row {
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
