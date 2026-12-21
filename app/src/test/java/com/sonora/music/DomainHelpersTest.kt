package com.sonora.music

import com.sonora.music.data.innertube.YouTubeAuth
import com.sonora.music.domain.findActiveLyricIndex
import com.sonora.music.domain.formatBytes
import com.sonora.music.domain.formatDuration
import com.sonora.music.domain.parseDurationText
import com.sonora.music.domain.parseLrcLyrics
import com.sonora.music.domain.upgradeThumbnailQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainHelpersTest {

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:09", formatDuration(9_000L))
        assertEquals("3:45", formatDuration(225_000L))
        assertEquals("1:02:05", formatDuration((3600L + 125L) * 1000L))
    }

    @Test
    fun parseDurationText_handlesStandardAndLongFormats() {
        assertEquals(225_000L, parseDurationText("3:45"))
        assertEquals(3_725_000L, parseDurationText("1:02:05"))
        assertEquals(0L, parseDurationText("invalid"))
        assertEquals(0L, parseDurationText(null))
    }

    @Test
    fun parseLrcLyrics_parsesMultipleTimestampsAndSorts() {
        val raw = """
            [00:12.50]First line
            [00:25.10][01:05.20]Chorus line
            [00:05.0]Intro line
        """.trimIndent()
        val parsed = parseLrcLyrics(raw)
        assertEquals(4, parsed.size)
        assertEquals(5_000L, parsed[0].timeMs)
        assertEquals("Intro line", parsed[0].text)
        assertEquals(12_500L, parsed[1].timeMs)
        assertEquals(25_100L, parsed[2].timeMs)
        assertEquals("Chorus line", parsed[2].text)
        assertEquals(65_200L, parsed[3].timeMs)
    }

    @Test
    fun findActiveLyricIndex_returnsExactCurrentLine() {
        val lines = parseLrcLyrics(
            """
            [00:10.00]Line A
            [00:20.00]Line B
            [00:30.00]Line C
            """.trimIndent()
        )
        assertEquals(-1, findActiveLyricIndex(lines, 5_000L))
        assertEquals(0, findActiveLyricIndex(lines, 10_000L))
        assertEquals(0, findActiveLyricIndex(lines, 19_999L))
        assertEquals(1, findActiveLyricIndex(lines, 24_000L))
        assertEquals(2, findActiveLyricIndex(lines, 45_000L))
    }

    @Test
    fun upgradeThumbnailQuality_upscalesGoogleUrls() {
        val low = "https://lh3.googleusercontent.com/abc=w120-h120-l90-rj"
        val upgraded = upgradeThumbnailQuality(low)
        assertTrue(upgraded != null && upgraded.contains("=w544-h544-l90-rj"))
    }

    @Test
    fun formatBytes_scalesCleanly() {
        assertEquals("0 MB", formatBytes(0L))
        assertEquals("512 KB", formatBytes(512 * 1024L))
        assertEquals("4.5 MB", formatBytes((4.5 * 1024 * 1024).toLong()))
        assertEquals("1.25 GB", formatBytes((1.25 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun youTubeAuth_parsesCookieAndBuildsValidSapisidHash() {
        val cookie = "SID=abc; SAPISID=my_secret_sid/xyz; PREF=f1=50000000"
        assertTrue(YouTubeAuth.hasValidSession(cookie))
        assertEquals("my_secret_sid/xyz", YouTubeAuth.extractSapisid(cookie))

        val header = YouTubeAuth.buildAuthorizationHeader(cookie, "https://music.youtube.com", 1700000000L)
        assertTrue(header != null && header.startsWith("SAPISIDHASH 1700000000_"))
        assertEquals(40, header!!.substringAfter("_").length)
    }

    @Test
    fun youTubeAuth_rejectsEmptyOrMissingSapisidCookie() {
        assertEquals(false, YouTubeAuth.hasValidSession(null))
        assertEquals(false, YouTubeAuth.hasValidSession("PREF=f1=500; YSC=123"))
        assertEquals(null, YouTubeAuth.buildAuthorizationHeader("PREF=f1=500"))
    }

    @Test
    fun eqPresets_allHaveFiveBands() {
        com.sonora.music.playback.EqPreset.entries.forEach { preset ->
            assertEquals(5, preset.bandsDb.size)
            assertTrue(preset.bassPercent in 0..100)
        }
        assertEquals(5, com.sonora.music.playback.EqSettings.BAND_LABELS.size)
    }
}
