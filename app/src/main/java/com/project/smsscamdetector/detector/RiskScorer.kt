package com.project.smsscamdetector.detector

object RiskScorer {
    const val SUSPICIOUS_MIN = 30   // 0-29 safe, 30-59 suspicious, 60-100 high risk
    const val HIGH_MIN = 60

    fun score(findings: List<Finding>): Int = findings.sumOf { it.points }.coerceIn(0, 100)

    fun levelFor(score: Int): RiskLevel = when {
        score >= HIGH_MIN -> RiskLevel.HIGH
        score >= SUSPICIOUS_MIN -> RiskLevel.SUSPICIOUS
        else -> RiskLevel.SAFE
    }
}
