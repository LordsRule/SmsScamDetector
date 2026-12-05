package com.project.smsscamdetector.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.project.smsscamdetector.R
import com.project.smsscamdetector.data.ScanManager
import com.project.smsscamdetector.databinding.ActivityScannerBinding
import com.project.smsscamdetector.detector.Samples
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ScannerActivity : BaseActivity() {

    private lateinit var binding: ActivityScannerBinding
    private var sampleIndex = 0

    private companion object {
        const val MAX_SHARED_LENGTH = 5000
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSystemBars(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPaste.setOnClickListener { pasteFromClipboard() }
        binding.btnSample.setOnClickListener {
            val s = Samples.all[sampleIndex % Samples.all.size]
            sampleIndex++
            binding.etSender.setText(s.sender)
            binding.etMessage.setText(s.text)
            binding.tilMessage.error = null
            binding.tvSampleName.text = getString(
                R.string.sample_loaded_format,
                s.title,
                s.expected.label(this)
            )
            binding.tvSampleName.visibility = View.VISIBLE
        }
        binding.btnClear.setOnClickListener {
            binding.etSender.text?.clear()
            binding.etMessage.text?.clear()
            binding.tilMessage.error = null
            binding.tvSampleName.text = ""
            binding.tvSampleName.visibility = View.GONE
        }
        binding.btnScan.setOnClickListener { scan() }

        if (savedInstanceState == null) loadSharedText()
    }

    // Text sent from another app (Share) or picked from selected text (PROCESS_TEXT).
    // It only fills the box; the person still taps "Check now".
    private fun loadSharedText() {
        val text = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
            else -> null
        }?.toString()?.trim().orEmpty().take(MAX_SHARED_LENGTH)
        if (text.isEmpty()) return
        binding.etMessage.setText(text)
        binding.tvSampleName.setText(R.string.shared_loaded)
        binding.tvSampleName.visibility = View.VISIBLE
    }

    private fun pasteFromClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (text.isEmpty()) {
            Toast.makeText(this, R.string.toast_clipboard_empty, Toast.LENGTH_SHORT).show()
            return
        }
        binding.etMessage.setText(text)
        binding.tilMessage.error = null
    }

    private fun scan() {
        val message = binding.etMessage.text?.toString()?.trim().orEmpty()
        if (message.isEmpty()) {
            binding.tilMessage.error = getString(R.string.error_empty_sms)
            return
        }
        binding.tilMessage.error = null
        val sender = binding.etSender.text?.toString()?.trim().orEmpty()
            .ifEmpty { getString(R.string.default_manual_sender) }

        binding.btnScan.isEnabled = false
        lifecycleScope.launch {
            try {
                val (_, id) = withContext(Dispatchers.IO) { ScanManager.scanAndSave(applicationContext, sender, message) }
                startActivity(Intent(this@ScannerActivity, WarningActivity::class.java).putExtra(Extras.SCAN_ID, id))
            } catch (e: Exception) {
                Toast.makeText(
                    this@ScannerActivity,
                    getString(R.string.toast_scan_failed, e.message.orEmpty()),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.btnScan.isEnabled = true
            }
        }
    }
}
