package com.project.smsscamdetector.ui

import android.os.Bundle
import android.view.View
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.project.smsscamdetector.R
import com.project.smsscamdetector.data.AppDatabase
import com.project.smsscamdetector.data.ScanResult
import com.project.smsscamdetector.data.findings
import com.project.smsscamdetector.data.riskLevel
import com.project.smsscamdetector.data.urlList
import com.project.smsscamdetector.databinding.ActivityDetailsBinding
import com.project.smsscamdetector.detector.LinkProtector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DetailsActivity : BaseActivity() {

    private lateinit var binding: ActivityDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSystemBars(binding.root)
        binding.root.visibility = View.INVISIBLE   // shown again in render(), once the row is loaded
        binding.btnBack.setOnClickListener { finish() }

        val id = intent.getLongExtra(Extras.SCAN_ID, -1L)
        lifecycleScope.launch {
            val s = withContext(Dispatchers.IO) { AppDatabase.get(this@DetailsActivity).scanDao().getById(id) }
            if (s == null) { finish(); return@launch }
            render(s)
        }
    }

    private fun render(s: ScanResult) {
        binding.root.visibility = View.VISIBLE
        val level = s.riskLevel()
        binding.tvHeader.text = getString(R.string.details_header_format, level.label(this), s.score)
        binding.tvHeader.setTextColor(level.textColor(this))
        val meta = getString(R.string.details_meta_format, s.sender, formatTime(s.timestamp))
        binding.tvMeta.text = if (s.markedSafe) meta + "\n" + getString(R.string.details_marked_safe_note) else meta
        // Defang links so they cannot be tapped by accident.
        binding.tvMessage.text = LinkProtector.defangMessage(s.message, s.urlList())

        binding.findingsContainer.removeAllViews()
        val findings = s.findings()
        if (findings.isEmpty()) {
            binding.findingsContainer.addView(row("-", getString(R.string.details_no_rules)))
        } else {
            findings.forEach { binding.findingsContainer.addView(row("+${it.points}", it.localizedReason(this))) }
        }
        val raw = findings.sumOf { it.points }
        binding.tvTotal.text = getString(
            if (raw > 100) R.string.details_total_capped_format else R.string.details_total_format,
            raw
        )
    }

    private fun row(points: String, reason: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val p = TextView(this).apply {
            text = points
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@DetailsActivity, R.color.ink))
            gravity = Gravity.START
            layoutParams = LinearLayout.LayoutParams((56 * resources.displayMetrics.density).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val r = TextView(this).apply {
            text = reason
            textSize = 14f
            setTextColor(ContextCompat.getColor(this@DetailsActivity, R.color.ink))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        row.addView(p)
        row.addView(r)
        return row
    }
}
