package com.project.smsscamdetector.detector

/**
 * Finds links in SMS text.
 *
 * Why not android.util.Patterns.WEB_URL? It only accepts real IANA top-level domains, so it would
 * silently miss the safe ".test" demo links used in the test messages. This small extractor works
 * for any "http(s)://" or "www." link, and for bare domains only when the ending is a known one.
 */
object UrlExtractor {

    private val SCHEME_RX = Regex("""(?i)(?:https?://|www\.)[^\s<>"']+""")
    private val BARE_RX = Regex(
        """(?i)^((?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\.)+)([a-z]{2,24})(?::\d{1,5})?(?:[/?#]\S*)?$"""
    )
    private val IP_RX = Regex("""^\d{1,3}(?:\.\d{1,3}){3}(?::\d{1,5})?(?:[/?#]\S*)?$""")
    private val IP_ONLY_RX = Regex("""^\d{1,3}(?:\.\d{1,3}){3}$""")

    /** Endings accepted for links written without http(s):// (avoids "today.Bring" style false hits). */
    private val KNOWN_TLDS = setOf(
        "com", "in", "org", "net", "edu", "gov", "co", "io", "xyz", "top", "tk", "cc", "click", "icu",
        "ml", "ga", "cf", "gq", "buzz", "work", "live", "loan", "site", "online", "shop", "info", "me",
        "ly", "gl", "app", "link", "page", "biz", "us", "uk", "ru", "cn", "vip", "club", "fun", "store",
        "tech", "cyou", "sbs", "monster", "rest", "bond"
    )

    private val TRIM_END = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '"', '\'')
    private val TRIM_START = charArrayOf('(', '[', '{', '"', '\'', '<')

    fun extract(text: String): List<ExtractedUrl> {
        val safeText = text.take(5000)           // keeps very long messages fast
        val found = LinkedHashSet<String>()

        // 1) links that start with http://, https:// or www.
        SCHEME_RX.findAll(safeText).forEach { found += it.value.trimEnd(*TRIM_END) }

        // 2) bare domains such as "bit.ly/abc" or "kyc-update.com"
        val remaining = SCHEME_RX.replace(safeText, " ")
        for (token in remaining.split(Regex("\\s+"))) {
            val t = token.trimStart(*TRIM_START).trimEnd(*TRIM_END)
            if (t.length < 4) continue
            if (t.contains('@')) continue                      // e-mail address, not a link
            if (IP_RX.matches(t)) { found += t; continue }
            val m = BARE_RX.matchEntire(t) ?: continue
            if (m.groupValues[2].lowercase() in KNOWN_TLDS) found += t
        }
        return found.filter { it.isNotBlank() }.map { parse(it) }
    }

    fun parse(raw: String): ExtractedUrl {
        val hasScheme = raw.contains("://")
        val scheme = if (hasScheme) raw.substringBefore("://").lowercase() else ""
        val rest = if (hasScheme) raw.substringAfter("://") else raw
        val authority = rest.substringBefore('/').substringBefore('?').substringBefore('#')
        val hasUserInfo = authority.contains('@')
        val host = authority.substringAfterLast('@').substringBefore(':').lowercase()
        val path = rest.removePrefix(authority)
        return ExtractedUrl(raw, scheme, host, path, hasUserInfo)
    }

    fun isIpAddress(host: String): Boolean = IP_ONLY_RX.matches(host)
}
