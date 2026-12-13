package com.project.smsscamdetector.detector

object ScamEngine {

    fun analyze(sender: String, message: String): AnalysisResult {
        val text = message.take(5000)
        val urls = UrlExtractor.extract(text)

        val findings = mutableListOf<Finding>()
        findings += ScamRules.checkLinks(urls)
        ScamRules.checkBanking(text)?.let { findings += it }
        ScamRules.checkCredentials(text)?.let { findings += it }
        ScamRules.checkThreat(text)?.let { findings += it }
        ScamRules.checkLure(text)?.let { findings += it }
        ScamRules.checkUrgency(text)?.let { findings += it }
        ScamRules.checkPrize(text)?.let { findings += it }
        // the ML signal is a bonus: if it fails for any reason, the rules still decide
        ScamRules.checkMl(runCatching { MlClassifier.probability(text) }.getOrNull())?.let { findings += it }
        ScamRules.checkCombo(findings)?.let { findings += it }

        // sender is judged last because it depends on whether the text already looked bad
        val textLooksBad = findings.any { it.code != ScamRules.C_LINK && it.code != ScamRules.C_ML }
        ScamRules.checkSender(sender, urls.isNotEmpty(), textLooksBad)?.let { findings += it }

        val score = RiskScorer.score(findings)
        return AnalysisResult(sender, message, urls, findings, score, RiskScorer.levelFor(score))
    }
}
