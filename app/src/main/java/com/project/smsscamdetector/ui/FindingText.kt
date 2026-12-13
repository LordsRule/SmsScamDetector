package com.project.smsscamdetector.ui

import android.content.Context
import com.project.smsscamdetector.R
import com.project.smsscamdetector.detector.Finding
import com.project.smsscamdetector.detector.ScamRules

/** The sentence to show for a finding, in the app language. Old history rows have no code and keep their saved text. */
fun Finding.localizedReason(context: Context): String = when (code) {
    ScamRules.C_LINK -> {
        val count = detail.toIntOrNull() ?: 1
        if (count <= 1) context.getString(R.string.finding_link_one)
        else context.getString(R.string.finding_link_many, count)
    }
    ScamRules.C_LINK_STRUCTURE -> context.getString(R.string.finding_link_structure, structureText(context, detail))
    ScamRules.C_ODD_TLD -> context.getString(R.string.finding_odd_tld, detail)
    ScamRules.C_BRAND -> context.getString(R.string.finding_brand, detail)
    ScamRules.C_NO_HTTPS -> context.getString(R.string.finding_no_https)
    ScamRules.C_BANKING -> context.getString(R.string.finding_banking, detail)
    ScamRules.C_CREDENTIAL -> context.getString(R.string.finding_credential, detail)
    ScamRules.C_URGENCY -> context.getString(R.string.finding_urgency, detail)
    ScamRules.C_PRIZE -> context.getString(R.string.finding_prize, detail)
    ScamRules.C_THREAT -> context.getString(R.string.finding_threat, detail)
    ScamRules.C_LURE -> context.getString(R.string.finding_lure, detail)
    ScamRules.C_COMBO -> context.getString(R.string.finding_combo)
    ScamRules.C_SENDER_LINK -> context.getString(R.string.finding_sender_link)
    ScamRules.C_SENDER_DEMAND -> context.getString(R.string.finding_sender_demand)
    ScamRules.C_ML -> context.getString(R.string.finding_ml, detail)
    else -> reason
}

private fun structureText(context: Context, detail: String): String =
    detail.split(",").filter { it.isNotBlank() }.joinToString("; ") { token ->
        when {
            token == "shortener" -> context.getString(R.string.struct_shortener)
            token == "openhost" -> context.getString(R.string.struct_openhost)
            token == "ip" -> context.getString(R.string.struct_ip)
            token == "userinfo" -> context.getString(R.string.struct_userinfo)
            token == "hyphens" -> context.getString(R.string.struct_hyphens)
            token == "digits" -> context.getString(R.string.struct_digits)
            token == "longlink" -> context.getString(R.string.struct_longlink)
            token == "punycode" -> context.getString(R.string.struct_punycode)
            token.startsWith("phishy:") -> context.getString(R.string.struct_phishy, token.removePrefix("phishy:"))
            else -> token
        }
    }
