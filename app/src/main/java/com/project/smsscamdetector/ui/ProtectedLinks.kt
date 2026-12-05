package com.project.smsscamdetector.ui

import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.project.smsscamdetector.R
import com.project.smsscamdetector.databinding.ItemProtectedLinkBinding
import com.project.smsscamdetector.detector.LinkProtector

object ProtectedLinks {

    fun addTo(parent: LinearLayout, url: String, allowReveal: Boolean) {
        val b = ItemProtectedLinkBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        b.tvLinkMasked.text = LinkProtector.defang(url)
        b.btnReveal.visibility = if (allowReveal) View.VISIBLE else View.GONE
        b.btnReveal.setOnClickListener {
            MaterialAlertDialogBuilder(parent.context)
                .setTitle(R.string.dialog_reveal_title)
                .setMessage(R.string.dialog_reveal_message)
                .setPositiveButton(R.string.btn_show_text) { _, _ ->
                    b.tvRevealed.text = url
                    b.tvRevealed.visibility = View.VISIBLE
                    b.btnReveal.visibility = View.GONE
                }
                .setNegativeButton(R.string.btn_cancel, null)
                .show()
        }
        parent.addView(b.root)
    }
}
