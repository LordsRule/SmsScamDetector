package com.project.smsscamdetector.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.project.smsscamdetector.R
import com.project.smsscamdetector.data.ScanManager
import com.project.smsscamdetector.detector.RiskLevel
import com.project.smsscamdetector.util.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!Prefs.isProtectionEnabled(context)) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isNullOrEmpty()) return
        val sender = parts[0].originatingAddress ?: context.getString(R.string.unknown_sender)
        val body = parts.joinToString("") { it.messageBody ?: "" }
        if (body.isBlank()) return

        val appContext = context.applicationContext
        val pending = goAsync() // keeps the receiver alive during background work
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val (result, id) = ScanManager.scanAndSave(appContext, sender, body)
                if (result.level != RiskLevel.SAFE) {
                    NotificationHelper.showWarning(appContext, id, result.level, result.score, sender)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
