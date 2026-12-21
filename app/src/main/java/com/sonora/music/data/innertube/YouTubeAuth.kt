package com.sonora.music.data.innertube

import java.security.MessageDigest

data class YouTubeAccountInfo(
    val name: String,
    val handle: String = "",
    val avatarUrl: String? = null
)

object YouTubeAuth {
    private const val ORIGIN = "https://music.youtube.com"

    fun parseCookieMap(cookieHeader: String?): Map<String, String> {
        if (cookieHeader.isNullOrBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (part in cookieHeader.split(";")) {
            val idx = part.indexOf('=')
            if (idx <= 0) continue
            val key = part.substring(0, idx).trim()
            val value = part.substring(idx + 1).trim()
            if (key.isNotEmpty() && value.isNotEmpty()) {
                map[key] = value
            }
        }
        return map
    }

    fun extractSapisid(cookieHeader: String?): String? {
        val cookies = parseCookieMap(cookieHeader)
        return cookies["SAPISID"]
            ?: cookies["__Secure-3PAPISID"]
            ?: cookies["__Secure-1PAPISID"]
    }

    fun hasValidSession(cookieHeader: String?): Boolean = !extractSapisid(cookieHeader).isNullOrBlank()

    /**
     * Generates the standard InnerTube SAPISIDHASH Authorization header:
     * `SAPISIDHASH <unixSeconds>_<sha1("<unixSeconds> <sapisid> <origin>")>`
     */
    fun buildAuthorizationHeader(
        cookieHeader: String?,
        origin: String = ORIGIN,
        timestampSeconds: Long = System.currentTimeMillis() / 1000L
    ): String? {
        val sapisid = extractSapisid(cookieHeader) ?: return null
        return buildSapisidHash(sapisid, origin, timestampSeconds)
    }

    fun buildSapisidHash(
        sapisid: String,
        origin: String = ORIGIN,
        timestampSeconds: Long = System.currentTimeMillis() / 1000L
    ): String {
        val input = "$timestampSeconds $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        val hex = buildString(digest.size * 2) {
            for (b in digest) {
                val v = b.toInt() and 0xFF
                append("0123456789abcdef"[v ushr 4])
                append("0123456789abcdef"[v and 0x0F])
            }
        }
        return "SAPISIDHASH ${timestampSeconds}_$hex"
    }
}
