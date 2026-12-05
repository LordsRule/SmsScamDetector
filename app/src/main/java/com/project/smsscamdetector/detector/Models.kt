package com.project.smsscamdetector.detector

enum class RiskLevel(val label: String) {
    SAFE("SAFE"),
    SUSPICIOUS("SUSPICIOUS"),
    HIGH("HIGH RISK");

    companion object {
        fun fromName(name: String): RiskLevel = values().firstOrNull { it.name == name } ?: SAFE
    }
}

/** One warning sign that fired, and how many points it added. */
data class Finding(
    val reason: String,        // English sentence, also used as a fallback
    val points: Int,
    val code: String = "",     // which rule fired, so the UI can show a translated sentence
    val detail: String = ""    // matched phrases / domains to plug into that sentence
)

/** A link found inside an SMS, split into parts. */
data class ExtractedUrl(
    val raw: String,
    val scheme: String,        // "http", "https" or "" when the link had none
    val host: String,          // lower-case domain or IP
    val path: String,
    val hasUserInfo: Boolean   // true when the link contains "user@" (a disguise trick)
)

data class AnalysisResult(
    val sender: String,
    val message: String,
    val urls: List<ExtractedUrl>,
    val findings: List<Finding>,
    val score: Int,
    val level: RiskLevel
)
