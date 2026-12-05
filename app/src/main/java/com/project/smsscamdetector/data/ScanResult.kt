package com.project.smsscamdetector.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.project.smsscamdetector.detector.AnalysisResult
import com.project.smsscamdetector.detector.Finding
import com.project.smsscamdetector.detector.RiskLevel

@Entity(tableName = "scan_results")
data class ScanResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val message: String,
    val urls: String,        // links separated by new lines
    val score: Int,
    val level: String,       // RiskLevel name: SAFE / SUSPICIOUS / HIGH
    val reasons: String,     // one line per finding: "<points>\t<reason>\t<code>\t<detail>" (older rows have only the first two)
    val timestamp: Long,
    val reported: Boolean = false,
    // the user said "this one is fine"; the detector verdict (level, score, reasons) is kept as it was
    @ColumnInfo(name = "marked_safe", defaultValue = "0") val markedSafe: Boolean = false
)

fun AnalysisResult.toEntity(): ScanResult = ScanResult(
    sender = sender,
    message = message,
    urls = urls.joinToString("\n") { it.raw },
    score = score,
    level = level.name,
    reasons = findings.joinToString("\n") { "${it.points}\t${it.reason}\t${it.code}\t${it.detail}" },
    timestamp = System.currentTimeMillis()
)

fun ScanResult.riskLevel(): RiskLevel = RiskLevel.fromName(level)

/** What the app shows in history and counts: the user's call wins over the detector. */
fun ScanResult.shownLevel(): RiskLevel = if (markedSafe) RiskLevel.SAFE else riskLevel()

fun ScanResult.urlList(): List<String> = urls.split("\n").filter { it.isNotBlank() }

private val CODE_FORMAT = Regex("[a-z_]{3,20}")

fun ScanResult.findings(): List<Finding> = reasons.split("\n").mapNotNull { line ->
    val firstTab = line.indexOf('\t')
    if (firstTab < 0) return@mapNotNull null
    val points = line.substring(0, firstTab).toIntOrNull() ?: 0
    val parts = line.split("\t", limit = 4)
    val code = parts.getOrNull(2)
    if (code != null && CODE_FORMAT.matches(code)) {
        Finding(parts[1], points, code, parts.getOrElse(3) { "" })
    } else {
        // old row (or odd text): everything after the first tab is the reason
        Finding(line.substring(firstTab + 1), points)
    }
}
