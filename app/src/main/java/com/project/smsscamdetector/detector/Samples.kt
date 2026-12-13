package com.project.smsscamdetector.detector

// expected = rules-only result (used by ScamEngineTest); expectedWithMl = result when the ML model is also loaded.
data class Sample(
    val title: String,
    val sender: String,
    val text: String,
    val expected: RiskLevel,
    val expectedWithMl: RiskLevel? = null
)

/** Fake, harmless test messages. Only reserved ".test" / example.com addresses are used. */
object Samples {
    val all: List<Sample> = listOf(
        Sample("1. Fake bank", "AX-TESTBK",
            "Your bank account will be blocked today. Verify now: https://secure-bank-verify.example.test/login",
            RiskLevel.HIGH),
        Sample("2. Fake KYC", "VM-TESTKY",
            "Dear customer, your KYC has expired. Update immediately or your account will be suspended: http://kyc-update.example.test",
            RiskLevel.HIGH),
        Sample("3. Fake lottery", "+919800000001",
            "Congratulations! You have won ₹50,000. Click to claim: https://claim-prize.example.test",
            RiskLevel.HIGH),
        Sample("4. Fake delivery", "+919800000002",
            "Your parcel is held. Pay ₹10 redelivery fee: http://track-parcel.example.test/pay",
            RiskLevel.SUSPICIOUS,
            expectedWithMl = RiskLevel.HIGH),
        Sample("5. Normal message", "+919876543210",
            "Hi, are we meeting at 6 pm today? Bring the notes.",
            RiskLevel.SAFE),
        Sample("6. Normal message with a safe link", "Friend",
            "Meeting notes: https://example.com/notes",
            RiskLevel.SAFE),
        Sample("7. OTP request, no link", "+919800000003",
            "Sir, I am calling from bank support. Please share your OTP 482913 to stop the transaction.",
            RiskLevel.SUSPICIOUS),
        Sample("8. Real-style OTP message", "AX-TESTBK",
            "123456 is your OTP for login. Do not share it with anyone.",
            RiskLevel.SAFE),
        Sample("9. Hinglish KYC scam", "+919800000004",
            "Aapka account band ho jayega. Turant KYC update karein: http://kyc-help.example.test",
            RiskLevel.HIGH),
        Sample("10. Shortened link", "+919800000005",
            "Your refund is ready. Collect: bit.ly/3AbCdEf",
            RiskLevel.SUSPICIOUS),
        Sample("11. Electricity cut threat", "+919800000006",
            "Dear consumer your electricity power will be disconnected tonight as previous bill not updated. Call officer immediately",
            RiskLevel.HIGH),
        Sample("12. UPI collect trick", "+919800000007",
            "Rs 4999 collect request pending on your UPI. Enter UPI PIN to receive money: http://pay-recv.example.test",
            RiskLevel.HIGH),
        Sample("13. Genuine debit alert", "AX-TESTBK",
            "Rs 1,250.00 debited from a/c XX1234 on 27-Nov via UPI to SWIGGY. Not you? Call 18002586161",
            RiskLevel.SAFE),
        Sample("14. Hinglish chat with a friend", "+919876500000",
            "bhai kal 6 baje milte hain, notes le aana",
            RiskLevel.SAFE)
    )
}
