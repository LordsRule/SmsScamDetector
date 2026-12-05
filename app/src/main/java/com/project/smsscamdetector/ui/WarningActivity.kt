package com.project.smsscamdetector.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.project.smsscamdetector.R
import com.project.smsscamdetector.data.AppDatabase
import com.project.smsscamdetector.data.ScanResult
import com.project.smsscamdetector.data.findings
import com.project.smsscamdetector.data.riskLevel
import com.project.smsscamdetector.data.urlList
import com.project.smsscamdetector.databinding.ActivityWarningBinding
import com.project.smsscamdetector.detector.LinkProtector
import com.project.smsscamdetector.detector.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WarningActivity : BaseActivity() {

    private lateinit var binding: ActivityWarningBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWarningBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSystemBars(binding.root)
        binding.root.visibility = View.INVISIBLE   // shown again in render(), once the row is loaded
        binding.btnTopBack.setOnClickListener { finish() }

        val id = intent.getLongExtra(Extras.SCAN_ID, -1L)
        lifecycleScope.launch {
            val s = withContext(Dispatchers.IO) { AppDatabase.get(this@WarningActivity).scanDao().getById(id) }
            if (s == null) { finish(); return@launch }
            render(s)
        }
    }

    private fun render(s: ScanResult) {
        binding.root.visibility = View.VISIBLE
        val level = s.riskLevel()
        val fillColor = level.color(this)
        val textColor = level.textColor(this)
        val softColor = level.softColor(this)
        val hasLinks = s.urlList().isNotEmpty()

        binding.root.setBackgroundColor(softColor)
        binding.riskMeter.setRisk(s.score, fillColor)
        binding.tvLevel.text = level.label(this)
        binding.tvLevel.setTextColor(textColor)
        binding.tvLevel.backgroundTintList = ColorStateList.valueOf(softColor)

        binding.tvBannerTitle.setText(
            when (level) {
                RiskLevel.HIGH -> R.string.banner_high_title
                RiskLevel.SUSPICIOUS -> R.string.banner_suspicious_title
                RiskLevel.SAFE -> R.string.banner_safe_title
            }
        )
        binding.tvBannerSub.setText(
            when {
                s.markedSafe -> R.string.banner_marked_safe_sub
                level == RiskLevel.SAFE -> R.string.banner_safe_sub
                hasLinks -> R.string.banner_link_sub
                else -> R.string.banner_risky_sub
            }
        )

        binding.reasonsContainer.removeAllViews()
        val findings = s.findings()
        if (findings.isEmpty()) {
            binding.reasonsContainer.addView(reasonRow(getString(R.string.no_warning_signs), fillColor))
        } else {
            findings.forEach { binding.reasonsContainer.addView(reasonRow(it.localizedReason(this), fillColor)) }
        }

        binding.tvTip.setText(
            when (level) {
                RiskLevel.HIGH -> R.string.tip_high
                RiskLevel.SUSPICIOUS -> R.string.tip_suspicious
                RiskLevel.SAFE -> R.string.tip_safe
            }
        )
        binding.tvTip.setTextColor(textColor)

        binding.linksContainer.removeAllViews()
        if (hasLinks && level != RiskLevel.SAFE) {
            binding.tvLinksHeader.visibility = View.VISIBLE
            s.urlList().forEach { ProtectedLinks.addTo(binding.linksContainer, it, allowReveal = false) }
        } else {
            binding.tvLinksHeader.visibility = View.GONE
        }

        binding.btnViewSafely.setOnClickListener {
            startActivity(Intent(this, ProtectedViewerActivity::class.java).putExtra(Extras.SCAN_ID, s.id))
        }
        binding.btnDetails.setOnClickListener {
            startActivity(Intent(this, DetailsActivity::class.java).putExtra(Extras.SCAN_ID, s.id))
        }
        binding.btnCopySafe.setOnClickListener { copyWithoutLinks(s) }
        binding.btnBack.setOnClickListener { finish() }
        updateReportButton(s.reported)
        binding.btnReport.setOnClickListener { report(s) }

        // nothing to correct when the detector already says safe
        binding.btnMarkSafe.visibility = if (level == RiskLevel.SAFE) View.GONE else View.VISIBLE
        binding.btnMarkSafe.setText(if (s.markedSafe) R.string.btn_unmark_safe else R.string.btn_mark_safe)
        binding.btnMarkSafe.setOnClickListener {
            if (s.markedSafe) setMarkedSafe(s.id, false) else confirmMarkSafe(s.id)
        }
    }

    private fun confirmMarkSafe(id: Long) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_mark_safe_title)
            .setMessage(R.string.dialog_mark_safe_message)
            .setPositiveButton(R.string.btn_mark_safe) { _, _ -> setMarkedSafe(id, true) }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun setMarkedSafe(id: Long, value: Boolean) {
        lifecycleScope.launch {
            val updated = withContext(Dispatchers.IO) {
                val dao = AppDatabase.get(this@WarningActivity).scanDao()
                dao.setMarkedSafe(id, value)
                dao.getById(id)
            } ?: return@launch
            Toast.makeText(
                this@WarningActivity,
                if (value) R.string.toast_marked_safe else R.string.toast_safe_mark_removed,
                Toast.LENGTH_SHORT
            ).show()
            render(updated)
        }
    }

    private fun reasonRow(text: String, dotColor: Int): LinearLayout {
        val density = resources.displayMetrics.density
        val dotSize = resources.getDimensionPixelSize(R.dimen.dot_size)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val dot = View(this).apply {
            setBackgroundResource(R.drawable.bg_dot)
            backgroundTintList = ColorStateList.valueOf(dotColor)
            layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginEnd = resources.getDimensionPixelSize(R.dimen.gap_m)
            }
        }
        val label = TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(ContextCompat.getColor(this@WarningActivity, R.color.ink))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        row.addView(dot)
        row.addView(label)
        return row
    }

    private fun copyWithoutLinks(s: ScanResult) {
        val text = LinkProtector.removeLinks(s.message, s.urlList())
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.clip_label_safe_sms), text))
        Toast.makeText(this, R.string.toast_copied_without_links, Toast.LENGTH_SHORT).show()
    }

    private fun report(s: ScanResult) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { AppDatabase.get(this@WarningActivity).scanDao().markReported(s.id) }
            updateReportButton(true)
            MaterialAlertDialogBuilder(this@WarningActivity)
                .setTitle(R.string.dialog_reported_title)
                .setMessage(R.string.dialog_reported_message)
                .setPositiveButton(R.string.btn_ok, null)
                .show()
        }
    }

    private fun updateReportButton(reported: Boolean) {
        binding.btnReport.isEnabled = !reported
        binding.btnReport.setText(if (reported) R.string.btn_reported else R.string.btn_report)
    }
}
