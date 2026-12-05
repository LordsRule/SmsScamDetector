package com.project.smsscamdetector.ui

import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.view.Window
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.project.smsscamdetector.R
import com.project.smsscamdetector.detector.RiskLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun RiskLevel.color(ctx: Context): Int = ContextCompat.getColor(
    ctx, when (this) {
        RiskLevel.SAFE -> R.color.safe
        RiskLevel.SUSPICIOUS -> R.color.suspicious
        RiskLevel.HIGH -> R.color.danger
    }
)

fun RiskLevel.textColor(ctx: Context): Int = ContextCompat.getColor(
    ctx, when (this) {
        RiskLevel.SAFE -> R.color.safe_text
        RiskLevel.SUSPICIOUS -> R.color.suspicious_text
        RiskLevel.HIGH -> R.color.danger_text
    }
)

fun RiskLevel.softColor(ctx: Context): Int = ContextCompat.getColor(
    ctx, when (this) {
        RiskLevel.SAFE -> R.color.safe_light
        RiskLevel.SUSPICIOUS -> R.color.suspicious_light
        RiskLevel.HIGH -> R.color.danger_light
    }
)

fun RiskLevel.label(ctx: Context): String = ctx.getString(
    when (this) {
        RiskLevel.SAFE -> R.string.label_safe
        RiskLevel.SUSPICIOUS -> R.string.label_suspicious
        RiskLevel.HIGH -> R.string.label_high_risk
    }
)

fun formatTime(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))

fun applyEdgeToEdgeInsets(window: Window, root: View) {
    val isNight = (root.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val controller = WindowInsetsControllerCompat(window, window.decorView)
    controller.isAppearanceLightStatusBars = !isNight
    controller.isAppearanceLightNavigationBars = !isNight

    val baseLeft = root.paddingLeft
    val baseTop = root.paddingTop
    val baseRight = root.paddingRight
    val baseBottom = root.paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(
            baseLeft + bars.left,
            baseTop + bars.top,
            baseRight + bars.right,
            baseBottom + bars.bottom
        )
        insets
    }
    ViewCompat.requestApplyInsets(root)
}
