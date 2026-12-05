package com.project.smsscamdetector.ui

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.util.Linkify
import android.view.View
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.project.smsscamdetector.R
import com.project.smsscamdetector.data.AppDatabase
import com.project.smsscamdetector.data.ScanResult
import com.project.smsscamdetector.data.riskLevel
import com.project.smsscamdetector.data.urlList
import com.project.smsscamdetector.databinding.ActivityProtectedViewerBinding
import com.project.smsscamdetector.detector.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProtectedViewerActivity : BaseActivity() {

    private lateinit var binding: ActivityProtectedViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProtectedViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSystemBars(binding.root)
        binding.root.visibility = View.INVISIBLE   // shown again in render(), once the row is loaded
        binding.btnBack.setOnClickListener { finish() }

        val id = intent.getLongExtra(Extras.SCAN_ID, -1L)
        lifecycleScope.launch {
            val s = withContext(Dispatchers.IO) { AppDatabase.get(this@ProtectedViewerActivity).scanDao().getById(id) }
            if (s == null) { finish(); return@launch }
            render(s)
        }
    }

    private fun render(s: ScanResult) {
        binding.root.visibility = View.VISIBLE
        val level = s.riskLevel()
        val urls = s.urlList()

        binding.tvSender.text = getString(R.string.protected_sender_format, s.sender)
        binding.tvTime.text = formatTime(s.timestamp)
        binding.tvBadge.text = getString(R.string.protected_badge_format, level.label(this), s.score)
        binding.tvBadge.backgroundTintList = ColorStateList.valueOf(level.softColor(this))
        binding.tvBadge.setTextColor(level.textColor(this))

        if (level == RiskLevel.SAFE) {
            binding.tvMessage.text = s.message
            Linkify.addLinks(binding.tvMessage, Linkify.WEB_URLS)
            binding.tvMessage.setLinkTextColor(ContextCompat.getColor(this, R.color.deep_teal))
            binding.tvNote.setText(R.string.protected_note_safe)
            binding.tvLinksHeader.visibility = View.GONE
        } else {
            binding.tvMessage.text = buildProtectedText(s.message, urls)
            binding.tvMessage.autoLinkMask = 0
            binding.tvMessage.linksClickable = false
            // Disable text movement so no span or link can be tapped.
            binding.tvMessage.movementMethod = null
            binding.tvNote.setText(R.string.protected_note_risky)
            binding.linksContainer.removeAllViews()
            if (urls.isNotEmpty()) {
                binding.tvLinksHeader.visibility = View.VISIBLE
                urls.forEach { ProtectedLinks.addTo(binding.linksContainer, it, allowReveal = true) }
            } else binding.tvLinksHeader.visibility = View.GONE
        }
    }

    private fun buildProtectedText(message: String, urls: List<String>): CharSequence {
        val label = getString(R.string.link_protected_tag)
        val highlightBg = ContextCompat.getColor(this, R.color.danger_light)
        val highlightText = ContextCompat.getColor(this, R.color.danger_text)
        val sb = SpannableStringBuilder(message)
        urls.sortedByDescending { it.length }.forEach { url ->
            var start = sb.indexOf(url)
            while (start >= 0) {
                sb.replace(start, start + url.length, label)
                val end = start + label.length
                sb.setSpan(BackgroundColorSpan(highlightBg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(ForegroundColorSpan(highlightText), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                start = sb.indexOf(url, end)
            }
        }
        return sb
    }
}
