package com.project.smsscamdetector.detector

// Each check returns a Finding (reason + points) or null. Keyword lists are regexes, case-insensitive.
// Points are tuned by hand against ScamEngineTest and the sample messages.
object ScamRules {

    const val P_LINK = 15
    const val P_URL_STRUCTURE = 25
    const val P_NO_HTTPS = 10
    const val P_ODD_TLD = 15
    const val P_BRAND = 15
    const val P_BANKING = 20
    const val P_CREDENTIAL = 30
    const val P_URGENCY = 15
    const val P_PRIZE = 20
    const val P_THREAT = 20
    const val P_LURE = 20
    const val P_COMBO = 15
    const val P_SENDER = 5
    const val P_SENDER_DEMAND = 10

    private fun rx(vararg patterns: String) = patterns.map { Regex(it, RegexOption.IGNORE_CASE) }

    private val URGENCY = rx(
        "urgent(ly)?", "immediately", "blocked", "suspended", "deactivated", "within 24 (hours|hrs)",
        "last warning", "final (notice|warning)", "act now", "expires? today", "will expire",
        "legal action", "arrest", "will be disconnected", "disconnection", "blacklisted",
        "avoid (penalty|fine|legal)", "call (the )?officer", "pay (today|now|immediately)", "apply now",
        "turant", "band ho (jayega|jaayega)", "abhi karein"
    )
    private val BANKING = rx(
        "\\bkyc\\b", "bank account", "verify (your )?(account|details|identity)", "verify now",
        "account.{0,25}(blocked|suspended|locked|closed|deactivated|expired?)",
        "\\bpan (card|number)\\b", "\\baadh?aar\\b", "(debit|credit) card.{0,25}(blocked|expired|suspended)",
        "net ?banking", "\\bsim\\b.{0,15}\\b(blocked|kyc)\\b", "khata band"
    )
    private val CREDENTIAL = rx(
        "\\b(share|send|give|provide|tell|enter|submit|forward|reply with)\\s+(your\\s+|the\\s+|us\\s+)?(otp|pin|cvv|password|passcode|mpin|upi pin|card number)\\b",
        "\\b(cvv|mpin|upi pin|atm pin)\\b",
        // Hinglish: "otp bata do", "pin bhej do"
        "\\b(otp|pin|cvv)\\s+(bata\\s*do|batao|bhej\\s*do|bhejo|de\\s*do|dedo)\\b",
        "collect request"
    )
    private val PRIZE = rx(
        "congratulations", "\\bwinner\\b", "you (have |'ve )?won\\b", "\\blottery\\b", "\\bjackpot\\b",
        "free gift", "cash prize", "lucky draw", "claim (your|now|prize|reward|gift)", "\\bprize\\b",
        "inaam", "jeet gaye"
    )
    // "Pay or lose service" pretexts that pose as a government office or utility
    private val THREAT = rx(
        "(electricity|power|bijli|bijlee|gas|water)\\b.{0,50}(disconnect\\w*|cut off|band ho)",
        "e-?challan", "\\bchallan\\b.{0,30}(pending|pay|due)", "traffic (fine|violation)",
        "fastag.{0,30}(blacklist\\w*|block\\w*|suspend\\w*|penalty)",
        "income tax.{0,30}(refund|notice)", "(pending|unpaid) (bill|fine|dues)", "court notice"
    )
    // Easy-money bait: fake jobs, loans, returns
    private val LURE = rx(
        "earn\\s+(rs\\.?|₹|inr)?\\s*[\\d,]+", "work from home", "part[- ]?time (job|work)",
        "daily (income|payout|earning)", "pre-?approved loan",
        "loan.{0,40}(no documents|without documents|instant|in \\d+ min)",
        "guaranteed (returns?|profit)", "double your (money|investment)"
    )

    // Real bank SMS say "do not share your OTP" - strip those sentences before looking for OTP requests.
    private val NEGATED = Regex(
        "(do not|don't|dont|never|should not|must not|kisi ko na)\\s+(share|disclose|give|reveal|tell|send|forward)\\b[^.!?\\n]*",
        RegexOption.IGNORE_CASE
    )

    private val SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "cutt.ly", "rb.gy", "ow.ly", "shorturl.at",
        "tiny.cc", "rebrand.ly", "bit.do", "s.id", "t.ly", "buff.ly"
    )
    // Free hosting where anyone can publish a page, so "google.com" in the link proves nothing
    private val OPEN_HOSTS = setOf(
        "sites.google.com", "docs.google.com", "drive.google.com", "forms.gle", "script.google.com",
        "storage.googleapis.com"
    )
    private val RISKY_TLDS = setOf(
        "xyz", "top", "tk", "cc", "click", "icu", "ml", "ga", "cf", "gq", "buzz", "work", "live", "loan",
        "site", "online", "shop", "vip", "club", "fun", "cyou", "sbs", "monster", "rest", "bond", "link"
    )
    private val TRUSTED_TLDS = setOf("com", "org", "net", "in", "edu", "gov")
    private val PHISHY_WORDS = listOf(
        "verify", "verification", "secure", "update", "kyc", "login", "signin", "claim", "refund",
        "prize", "reward", "unlock", "confirm", "bank", "account"
    )
    private val BRANDS = listOf(
        "sbi", "onlinesbi", "sbibank", "hdfc", "icici", "axisbank", "kotak", "pnb", "paytm", "phonepe",
        "gpay", "googlepay", "amazon", "flipkart", "irctc", "uidai", "aadhaar", "incometax", "epfo",
        "jio", "airtel", "netflix", "paypal", "whatsapp", "instagram", "facebook", "indiapost",
        "fedex", "bluedart", "delhivery", "dhl"
    )
    private val OFFICIAL_DOMAINS = setOf(
        "sbi.co.in", "onlinesbi.sbi", "hdfcbank.com", "icicibank.com", "axisbank.com", "kotak.com",
        "pnbindia.in", "paytm.com", "phonepe.com", "amazon.in", "amazon.com", "flipkart.com",
        "irctc.co.in", "uidai.gov.in", "incometax.gov.in", "epfindia.gov.in", "jio.com", "airtel.in",
        "google.com", "apple.com", "microsoft.com", "paypal.com", "netflix.com", "whatsapp.com",
        "facebook.com", "instagram.com", "indiapost.gov.in", "fedex.com", "bluedart.com",
        "delhivery.com", "dhl.com"
    )

    const val C_LINK = "link"
    const val C_LINK_STRUCTURE = "link_structure"
    const val C_ODD_TLD = "odd_tld"
    const val C_BRAND = "brand"
    const val C_NO_HTTPS = "no_https"
    const val C_BANKING = "banking"
    const val C_CREDENTIAL = "credential"
    const val C_URGENCY = "urgency"
    const val C_PRIZE = "prize"
    const val C_THREAT = "threat"
    const val C_LURE = "lure"
    const val C_COMBO = "combo"
    const val C_SENDER_LINK = "sender_link"
    const val C_SENDER_DEMAND = "sender_demand"
    const val C_ML = "ml"

    private val WHITESPACE = Regex("\\s+")

    // Phrases are cut out of the SMS itself. Squash tabs and line breaks, because the
    // history table uses them as separators.
    private fun matches(text: String, patterns: List<Regex>): List<String> =
        patterns.mapNotNull { it.find(text)?.value?.replace(WHITESPACE, " ")?.trim()?.let { v -> shorten(v) } }

    // Long matches are cut at a word end so the user never sees half a word.
    private fun shorten(s: String): String {
        if (s.length <= 30) return s
        val cut = s.take(30)
        val space = cut.lastIndexOf(' ')
        return (if (space > 12) cut.substring(0, space) else cut) + "\u2026"
    }

    private fun quoteList(items: List<String>) = items.distinct().take(3).joinToString(", ") { "\"$it\"" }

    private fun isOfficial(host: String) =
        host !in OPEN_HOSTS && OFFICIAL_DOMAINS.any { host == it || host.endsWith(".$it") }

    private fun textFinding(text: String, patterns: List<Regex>, points: Int, code: String, english: String): Finding? {
        val hits = matches(text, patterns)
        if (hits.isEmpty()) return null
        val shown = quoteList(hits)
        return Finding("$english ($shown)", points, code, shown)
    }

    fun checkUrgency(text: String): Finding? =
        textFinding(text, URGENCY, P_URGENCY, C_URGENCY, "Urgent or threatening language")

    fun checkBanking(text: String): Finding? =
        textFinding(text, BANKING, P_BANKING, C_BANKING, "Bank / KYC / account request")

    fun checkCredentials(text: String): Finding? =
        textFinding(NEGATED.replace(text, " "), CREDENTIAL, P_CREDENTIAL, C_CREDENTIAL, "Asks for OTP / PIN / password")

    fun checkPrize(text: String): Finding? =
        textFinding(text, PRIZE, P_PRIZE, C_PRIZE, "Prize / lottery wording")

    fun checkMl(p: Float?): Finding? {
        p ?: return null
        val pts = when {
            p >= 0.95f -> 40
            p >= 0.85f -> 20
            else -> return null
        }
        val pct = (p * 100).toInt()
        return Finding("Message wording matches known scams ($pct% confidence)", pts, C_ML, "$pct")
    }

    fun checkThreat(text: String): Finding? =
        textFinding(text, THREAT, P_THREAT, C_THREAT, "Pretends to be a utility or government office")

    fun checkLure(text: String): Finding? =
        textFinding(text, LURE, P_LURE, C_LURE, "Easy-money offer: job, loan or returns")

    // A demand and a deadline together is the classic scam shape, so it gets extra weight.
    fun checkCombo(findings: List<Finding>): Finding? {
        val demandCodes = setOf(C_BANKING, C_CREDENTIAL, C_THREAT, C_PRIZE, C_LURE)
        val demand = findings.any { it.code in demandCodes }
        val pressure = findings.any { it.code == C_URGENCY }
        return if (demand && pressure)
            Finding("Asks for something and pushes a deadline at the same time", P_COMBO, C_COMBO)
        else null
    }

    fun checkLinks(urls: List<ExtractedUrl>): List<Finding> {
        if (urls.isEmpty()) return emptyList()
        val out = mutableListOf<Finding>()
        out += Finding(
            if (urls.size == 1) "Contains a link" else "Contains ${urls.size} links",
            P_LINK, C_LINK, urls.size.toString()
        )

        val structure = linkedMapOf<String, String>()   // code -> English text
        val oddEndings = linkedSetOf<String>()
        val brands = linkedSetOf<String>()
        var noHttps = false

        for (u in urls) {
            if (u.scheme == "http") noHttps = true
            if (isOfficial(u.host)) continue
            val ip = UrlExtractor.isIpAddress(u.host)
            val tokens = u.host.split('.', '-').filter { it.isNotEmpty() }

            if (u.host in SHORTENERS) structure["shortener"] = "link shortener hides the real address"
            if (u.host in OPEN_HOSTS) structure["openhost"] = "free page-hosting site, anyone can put a page here"
            if (ip) structure["ip"] = "IP address instead of a domain name"
            if (u.hasUserInfo) structure["userinfo"] = "contains an @ sign to disguise the address"
            if (!ip && u.host.count { it == '-' } >= 3) structure["hyphens"] = "many hyphens in the domain"
            if (!ip && u.host.count { it.isDigit() } >= 4) structure["digits"] = "many digits in the domain"
            if (u.raw.length > 75) structure["longlink"] = "very long link"
            if (u.host.contains("xn--")) structure["punycode"] = "look-alike (punycode) domain"
            PHISHY_WORDS.firstOrNull { w -> tokens.any { it.contains(w) } }
                ?.let { structure["phishy:$it"] = "domain contains \"$it\"" }

            if (!ip && u.host !in SHORTENERS) {
                val tld = u.host.substringAfterLast('.')
                if (tld in RISKY_TLDS || tld !in TRUSTED_TLDS) oddEndings += ".$tld"
            }
            BRANDS.firstOrNull { b -> tokens.any { it == b || (b.length >= 4 && it.contains(b)) } }
                ?.let { brands += it }
        }

        if (structure.isNotEmpty()) {
            val shown = structure.entries.take(3)
            out += Finding(
                "Suspicious link: ${shown.joinToString("; ") { it.value }}",
                P_URL_STRUCTURE, C_LINK_STRUCTURE, shown.joinToString(",") { it.key }
            )
        }
        if (oddEndings.isNotEmpty()) {
            val shown = oddEndings.take(3).joinToString(", ")
            out += Finding("Unusual or high-risk domain ending ($shown)", P_ODD_TLD, C_ODD_TLD, shown)
        }
        if (brands.isNotEmpty()) {
            val shown = brands.take(3).joinToString(", ")
            out += Finding("Link imitates a known brand ($shown)", P_BRAND, C_BRAND, shown)
        }
        if (noHttps) out += Finding("Link does not use HTTPS", P_NO_HTTPS, C_NO_HTTPS)
        return out
    }

    // Weak signal. A normal 10-digit number sending a link, or sending a demand when the text already looks bad.
    fun checkSender(sender: String, hasLinks: Boolean, textLooksBad: Boolean): Finding? {
        val digits = sender.filter { it.isDigit() }
        val plainNumber = sender.all { it.isDigit() || it == '+' || it == ' ' || it == '-' } && digits.length >= 10
        if (!plainNumber) return null
        return when {
            hasLinks -> Finding(
                "Link sent from a regular phone number, not a registered sender ID (weak signal)",
                P_SENDER, C_SENDER_LINK
            )
            textLooksBad -> Finding(
                "Demand sent from a regular phone number, not a registered sender ID (weak signal)",
                P_SENDER_DEMAND, C_SENDER_DEMAND
            )
            else -> null
        }
    }
}
