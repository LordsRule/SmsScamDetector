package com.project.smsscamdetector.data

import android.content.Context
import com.project.smsscamdetector.detector.AnalysisResult
import com.project.smsscamdetector.detector.MlClassifier
import com.project.smsscamdetector.detector.ScamEngine

/** Runs the detector and saves the result. Call from a background thread / coroutine (Dispatchers.IO). */
object ScanManager {
    suspend fun scanAndSave(context: Context, sender: String, message: String): Pair<AnalysisResult, Long> {
        runCatching { MlClassifier.init(context) }   // a missing or broken model must never stop a scan
        val result = ScamEngine.analyze(sender, message)
        val id = AppDatabase.get(context).scanDao().insert(result.toEntity())
        return result to id
    }
}
