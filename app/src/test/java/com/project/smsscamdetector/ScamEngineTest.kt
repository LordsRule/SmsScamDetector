package com.project.smsscamdetector

import com.project.smsscamdetector.data.ScanResult
import com.project.smsscamdetector.data.findings
import com.project.smsscamdetector.data.shownLevel
import com.project.smsscamdetector.data.toEntity
import com.project.smsscamdetector.detector.LinkProtector
import com.project.smsscamdetector.detector.RiskLevel
import com.project.smsscamdetector.detector.ScamRules
import com.project.smsscamdetector.detector.ScamEngine
import com.project.smsscamdetector.detector.Samples
import com.project.smsscamdetector.detector.UrlExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Run with: right-click this file in Android Studio -> Run 'ScamEngineTest'. No phone needed. */
class ScamEngineTest {

    @Test
    fun builtInSamplesGiveExpectedLevels() {
        for (s in Samples.all) {
            val r = ScamEngine.analyze(s.sender, s.text)
            assertEquals("${s.title} (score ${r.score})", s.expected, r.level)
        }
    }

    @Test
    fun scoreNeverGoesAbove100() {
        val r = ScamEngine.analyze("+919800000000",
            "URGENT! Your KYC is blocked. Share your OTP now and claim your lottery prize: http://bit.ly/a-b-c-d-1234")
        assertTrue(r.score <= 100)
        assertEquals(RiskLevel.HIGH, r.level)
    }

    @Test
    fun emptyMessageIsSafe() {
        val r = ScamEngine.analyze("", "")
        assertEquals(0, r.score)
        assertEquals(RiskLevel.SAFE, r.level)
    }

    @Test
    fun extractsDotTestLinksAndShortLinks() {
        assertEquals(listOf("https://a-b.example.test/login"), UrlExtractor.extract("Go: https://a-b.example.test/login.").map { it.raw })
        assertEquals(listOf("bit.ly/3Abc"), UrlExtractor.extract("Collect: bit.ly/3Abc").map { it.raw })
    }

    @Test
    fun plainSentencesAndEmailsAreNotLinks() {
        assertTrue(UrlExtractor.extract("See you at 6pm.Bring the notes. e.g. today").isEmpty())
        assertTrue(UrlExtractor.extract("Mail me at abc@gmail.com").isEmpty())
    }

    @Test
    fun veryLongMessageDoesNotCrash() {
        val long = "Verify now http://kyc-update.example.test " + "hello ".repeat(5000)
        val r = ScamEngine.analyze("x", long)
        assertTrue(r.score in 0..100)
    }

    @Test
    fun defangedLinkCannotBeAutoLinked() {
        val d = LinkProtector.defang("https://secure-bank.example.test/login")
        assertEquals("hxxps://secure-bank[.]example[.]test/login", d)
        assertFalse(d.startsWith("http"))
    }

    @Test
    fun indianScamPatternsAreCaught() {
        val scams = listOf(
            "+919811100001" to "Dear consumer your electricity power will be disconnected tonight 9.30 pm as bill not updated. Call officer immediately",
            "+919811100003" to "Your vehicle has a pending e-challan of Rs 500. Pay today to avoid court notice: echallan-pay.xyz",
            "+919811100006" to "Your FASTag is blacklisted. Recharge now to avoid penalty: fastag-help.top",
            "+919811100005" to "Sir apna OTP bata do warna aapka SIM band ho jayega",
            "+919811100007" to "Pre-approved loan Rs 2,00,000 in 5 min no documents. Apply now: quick-cash.xyz"
        )
        for ((sender, text) in scams) {
            val r = ScamEngine.analyze(sender, text)
            assertTrue("missed: $text (score ${r.score})", r.level != RiskLevel.SAFE)
        }
    }

    @Test
    fun genuineMessagesStayCalm() {
        val genuine = listOf(
            "AX-HDFCBK" to "Rs 1,250.00 debited from a/c XX1234 on 27-Nov via UPI to SWIGGY. Not you? Call 18002586161",
            "AX-AMAZON" to "482913 is your Amazon OTP. Do not share it with anyone.",
            "VM-SBIINB" to "Dear customer, your KYC update is due. Please visit nearest branch with documents. Ignore if done. -SBI",
            "AX-DELHVY" to "Your Delhivery shipment 1234567 is out for delivery today. Track: https://www.delhivery.com/track",
            "+919876500000" to "bhai kal 6 baje milte hain, notes le aana"
        )
        for ((sender, text) in genuine) {
            val r = ScamEngine.analyze(sender, text)
            assertEquals("false alarm: $text (score ${r.score})", RiskLevel.SAFE, r.level)
        }
    }

    @Test
    fun savedFindingsKeepTheirCodeAndDetail() {
        for (s in Samples.all) {
            val r = ScamEngine.analyze(s.sender, s.text)
            assertEquals(s.title, r.findings, r.toEntity().findings())
            assertTrue(s.title, r.findings.all { it.code.isNotEmpty() })
        }
    }

    @Test
    fun oldHistoryRowsWithoutCodeStillRead() {
        val old = ScanResult(1, "x", "m", "", 40, "SUSPICIOUS",
            "25\tSuspicious link: domain contains \"verify\"\n15\tContains a link", 0L)
        val f = old.findings()
        assertEquals(2, f.size)
        assertEquals("", f[0].code)
        assertEquals(25, f[0].points)
        assertEquals("Suspicious link: domain contains \"verify\"", f[0].reason)
    }

    @Test
    fun matchedPhrasesNeverHoldLineBreaksOrTabs() {
        val r = ScamEngine.analyze("+919800000000", "Please share\nyour\totp now")
        assertTrue(r.findings.none { '\n' in it.reason || '\t' in it.reason || '\n' in it.detail || '\t' in it.detail })
    }

    @Test
    fun deadlineBonusNeedsRealUrgencyWords() {
        val r = ScamEngine.analyze("AX-HDFCBK", "Dear customer, your KYC update is pending. Details: https://www.hdfcbank.com/kyc")
        assertTrue(r.findings.none { it.code == ScamRules.C_COMBO })
    }

    @Test
    fun longMatchedPhraseIsCutAtAWordEnd() {
        val r = ScamEngine.analyze("+919811100001", "Dear consumer your electricity power will be disconnected tonight")
        val hit = r.findings.first { it.code == ScamRules.C_THREAT }
        assertFalse(hit.detail.contains("disc\""))
        assertTrue(hit.detail.contains("\u2026"))
    }

    @Test
    fun markedSafeShowsAsSafeButKeepsTheDetectorVerdict() {
        val row = ScanResult(1, "x", "m", "", 100, "HIGH", "", 0L)
        assertEquals(RiskLevel.HIGH, row.shownLevel())
        val marked = row.copy(markedSafe = true)
        assertEquals(RiskLevel.SAFE, marked.shownLevel())
        assertEquals("HIGH", marked.level)
        assertEquals(100, marked.score)
    }
}
