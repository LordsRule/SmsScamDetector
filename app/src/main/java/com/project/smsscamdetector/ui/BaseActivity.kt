package com.project.smsscamdetector.ui

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.project.smsscamdetector.util.Prefs

abstract class BaseActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(Prefs.getThemeMode(this))
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
    }

    protected fun setupSystemBars(root: View) {
        applyEdgeToEdgeInsets(window, root)
    }
}
