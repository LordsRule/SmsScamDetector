package com.project.smsscamdetector

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.project.smsscamdetector.data.AppDatabase
import com.project.smsscamdetector.data.shownLevel
import com.project.smsscamdetector.databinding.ActivityMainBinding
import com.project.smsscamdetector.detector.RiskLevel
import com.project.smsscamdetector.receiver.NotificationHelper
import com.project.smsscamdetector.ui.BaseActivity
import com.project.smsscamdetector.ui.DetailsActivity
import com.project.smsscamdetector.ui.Extras
import com.project.smsscamdetector.ui.HistoryActivity
import com.project.smsscamdetector.ui.HistoryAdapter
import com.project.smsscamdetector.ui.ScannerActivity
import com.project.smsscamdetector.util.Prefs
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var recentAdapter: HistoryAdapter

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            refreshStatus()
            // If the user chose "don't ask again", the only way left is the system settings page.
            val blocked = missingPermissions().filter { !ActivityCompat.shouldShowRequestPermissionRationale(this, it) }
            if (blocked.isNotEmpty()) showOpenSettingsDialog()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSystemBars(binding.root)
        NotificationHelper.ensureChannel(this)

        binding.switchProtection.isChecked = Prefs.isProtectionEnabled(this)
        binding.switchProtection.setOnCheckedChangeListener { _, checked ->
            Prefs.setProtectionEnabled(this, checked)
            refreshStatus()
        }
        binding.btnScan.setOnClickListener { startActivity(Intent(this, ScannerActivity::class.java)) }
        binding.btnHistory.setOnClickListener { startActivity(Intent(this, HistoryActivity::class.java)) }
        binding.btnSeeAll.setOnClickListener { startActivity(Intent(this, HistoryActivity::class.java)) }
        binding.btnPermissions.setOnClickListener { permissionLauncher.launch(requiredPermissions()) }
        binding.btnTheme.setOnClickListener { showThemeDialog() }
        binding.btnLanguage.setOnClickListener { showLanguageDialog() }
        binding.btnAbout.setOnClickListener { showAboutDialog() }

        recentAdapter = HistoryAdapter { item ->
            startActivity(Intent(this, DetailsActivity::class.java).putExtra(Extras.SCAN_ID, item.id))
        }
        binding.rvRecent.layoutManager = LinearLayoutManager(this)
        binding.rvRecent.adapter = recentAdapter

        observeCounts()
        if (savedInstanceState == null && missingPermissions().isNotEmpty()) {
            permissionLauncher.launch(requiredPermissions())
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun requiredPermissions(): Array<String> {
        val list = mutableListOf(Manifest.permission.RECEIVE_SMS)
        if (Build.VERSION.SDK_INT >= 33) list += Manifest.permission.POST_NOTIFICATIONS
        return list.toTypedArray()
    }

    private fun missingPermissions(): List<String> = requiredPermissions().filter {
        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
    }

    private fun refreshStatus() {
        val smsGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) ==
            PackageManager.PERMISSION_GRANTED
        val enabled = Prefs.isProtectionEnabled(this)
        val (titleRes, hintRes, shieldTint) = when {
            !smsGranted -> Triple(R.string.status_sms_needed_title, R.string.status_sms_needed_hint, R.color.ink_muted)
            !enabled -> Triple(R.string.protection_off, R.string.protection_sub, R.color.ink_muted)
            else -> Triple(R.string.protection_on, R.string.protection_sub, R.color.deep_teal)
        }
        binding.tvStatus.setText(titleRes)
        binding.tvStatusHint.setText(hintRes)
        binding.ivShield.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, shieldTint))
        binding.btnPermissions.visibility = if (missingPermissions().isEmpty()) View.GONE else View.VISIBLE
    }

    private fun observeCounts() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AppDatabase.get(this@MainActivity).scanDao().observeAll().collect { list ->
                    binding.tvTotal.text = getString(R.string.total_scans_format, list.size)
                    binding.tvSafeCount.text = list.count { it.shownLevel() == RiskLevel.SAFE }.toString()
                    binding.tvSuspiciousCount.text = list.count { it.shownLevel() == RiskLevel.SUSPICIOUS }.toString()
                    binding.tvHighCount.text = list.count { it.shownLevel() == RiskLevel.HIGH }.toString()

                    val recent = list.take(3)
                    recentAdapter.submitList(recent)
                    binding.rvRecent.visibility = if (recent.isEmpty()) View.GONE else View.VISIBLE
                    binding.emptyRecentCard.visibility = if (recent.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun showThemeDialog() {
        val modes = intArrayOf(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES
        )
        val labels = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark)
        )
        val current = Prefs.getThemeMode(this)
        val checkedIndex = modes.indexOf(current).let { if (it >= 0) it else 0 }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.theme_title)
            .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                val chosen = modes[which]
                Prefs.setThemeMode(this, chosen)
                AppCompatDelegate.setDefaultNightMode(chosen)
                dialog.dismiss()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun showLanguageDialog() {
        val tags = arrayOf("", "en", "hi")
        val labels = arrayOf(
            getString(R.string.language_system),
            getString(R.string.language_english),
            getString(R.string.language_hindi)
        )
        val current = AppCompatDelegate.getApplicationLocales()
        val currentTag = if (current.isEmpty()) "" else current.get(0)?.language ?: ""
        val checkedIndex = tags.indexOf(currentTag).let { if (it >= 0) it else 0 }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.language_title)
            .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                val tag = tags[which]
                // The screens restart by themselves in the new language.
                AppCompatDelegate.setApplicationLocales(
                    if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
                )
                dialog.dismiss()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun showAboutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.about_title)
            .setMessage(R.string.about_body)
            .setPositiveButton(R.string.btn_ok, null)
            .show()
    }

    private fun showOpenSettingsDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_permission_title)
            .setMessage(R.string.dialog_permission_message)
            .setPositiveButton(R.string.btn_open_settings) { _, _ ->
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
                )
            }
            .setNegativeButton(R.string.btn_not_now, null)
            .show()
    }
}
