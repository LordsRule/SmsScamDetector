package com.project.smsscamdetector.detector

/** Helpers that make dangerous links harmless to display or copy. */
object LinkProtector {

    /** https://a.b/c  ->  hxxps://a[.]b/c  (cannot be tapped or auto-linked anywhere). */
    fun defang(url: String): String =
        url.replaceFirst(Regex("^http", RegexOption.IGNORE_CASE), "hxxp").replace(".", "[.]")

    /** Replaces every link in the message with a plain placeholder. */
    fun removeLinks(message: String, urls: List<String>, placeholder: String = "[link removed]"): String {
        var out = message
        urls.sortedByDescending { it.length }.forEach { out = out.replace(it, placeholder) }
        return out
    }

    /** Replaces every link in the message with its defanged (non-clickable) form. */
    fun defangMessage(message: String, urls: List<String>): String {
        var out = message
        urls.sortedByDescending { it.length }.forEach { out = out.replace(it, defang(it)) }
        return out
    }
}
