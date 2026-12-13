package com.project.smsscamdetector.detector

import android.content.Context
import org.json.JSONObject
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

object MlClassifier {

    @Volatile
    private var vocab: Map<String, Int>? = null
    private var idf: FloatArray = FloatArray(0)
    private var coef: FloatArray = FloatArray(0)
    private var bias: Float = 0f

    private val URL_REGEX = Regex("(https?://|www\\.)\\S+")
    private val NUM_REGEX = Regex("\\d+")
    // Same idea as the Python token_pattern (words of 2+ letters/digits). Written with \p{L}\p{N} on purpose:
    // the "(?U)" flag works on a PC but is not accepted by Android's regex engine, and it crashed the app.
    private val TOKEN_REGEX = Regex("[\\p{L}\\p{N}_]{2,}")

    fun init(context: Context) {
        if (vocab != null) return
        try {
            val json = context.assets.open("scam_model.json").bufferedReader().use { it.readText() }
            val obj = JSONObject(json)

            val vocabObj = obj.getJSONObject("vocab")
            val parsedVocab = HashMap<String, Int>(vocabObj.length())
            val keys = vocabObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                parsedVocab[k] = vocabObj.getInt(k)
            }

            val idfArr = obj.getJSONArray("idf")
            val parsedIdf = FloatArray(idfArr.length()) { i -> idfArr.getDouble(i).toFloat() }

            val coefArr = obj.getJSONArray("coef")
            val parsedCoef = FloatArray(coefArr.length()) { i -> coefArr.getDouble(i).toFloat() }

            val parsedBias = obj.getDouble("bias").toFloat()

            idf = parsedIdf
            coef = parsedCoef
            bias = parsedBias
            vocab = parsedVocab
        } catch (_: Throwable) {
            vocab = null   // no model: the rules still work on their own
        }
    }

    /** Chance (0..1) that the message is a scam, or null when the model is not loaded. Never throws. */
    fun probability(message: String): Float? = try {
        score(message)
    } catch (_: Throwable) {
        null
    }

    private fun score(message: String): Float? {
        val v = vocab ?: return null

        var t = message.lowercase()
        t = URL_REGEX.replace(t, " ")
        t = NUM_REGEX.replace(t, " numtok ")
        val tokens = TOKEN_REGEX.findAll(t).map { it.value }.toList()
        val grams = tokens + tokens.zipWithNext { a, b -> "$a $b" }

        val tf = HashMap<Int, Int>()
        for (g in grams) {
            val idx = v[g] ?: continue
            tf[idx] = (tf[idx] ?: 0) + 1
        }
        if (tf.isEmpty()) return 0f

        var normSq = 0f
        val weights = HashMap<Int, Float>(tf.size)
        for ((idx, count) in tf) {
            val w = (1f + ln(count.toFloat())) * idf[idx]
            weights[idx] = w
            normSq += w * w
        }
        val norm = sqrt(normSq)
        if (norm == 0f) return 0f

        var z = bias
        for ((idx, w) in weights) {
            z += (w / norm) * coef[idx]
        }
        return 1f / (1f + exp(-z))
    }
}
