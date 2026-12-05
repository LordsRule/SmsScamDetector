package com.project.smsscamdetector.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.project.smsscamdetector.R
import com.project.smsscamdetector.data.ScanResult
import com.project.smsscamdetector.data.shownLevel
import com.project.smsscamdetector.databinding.ItemScanRowBinding
import com.project.smsscamdetector.detector.RiskLevel

class HistoryAdapter(private val onClick: (ScanResult) -> Unit) :
    ListAdapter<ScanResult, HistoryAdapter.VH>(Diff) {

    private var allItems: List<ScanResult> = emptyList()
    private var filterLevel: RiskLevel? = null

    class VH(val binding: ItemScanRowBinding) : RecyclerView.ViewHolder(binding.root)

    fun setAllItems(items: List<ScanResult>): Int {
        allItems = items
        return applyFilter()
    }

    fun setFilter(level: RiskLevel?): Int {
        filterLevel = level
        return applyFilter()
    }

    fun totalCount(): Int = allItems.size

    // Called after the list on screen has really changed. Empty/non-empty must be decided here,
    // not right after submitList(), because the diff is applied a moment later.
    var onListApplied: (() -> Unit)? = null

    private fun applyFilter(): Int {
        val filtered = if (filterLevel == null) {
            allItems
        } else {
            allItems.filter { it.shownLevel() == filterLevel }
        }
        submitList(filtered) { onListApplied?.invoke() }
        return filtered.size
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemScanRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context
        val level = item.shownLevel()
        with(holder.binding) {
            viewDot.backgroundTintList = ColorStateList.valueOf(level.color(ctx))
            tvPreview.text = item.message.lineSequence().firstOrNull().orEmpty().ifBlank { item.sender }
            val formattedTime = formatTime(item.timestamp)
            tvTime.text = when {
                item.markedSafe -> ctx.getString(R.string.history_time_marked_safe_format, formattedTime)
                item.reported -> ctx.getString(R.string.history_time_reported_format, formattedTime)
                else -> formattedTime
            }
            tvBadge.text = level.label(ctx)
            tvBadge.setTextColor(level.textColor(ctx))
            tvBadge.backgroundTintList = ColorStateList.valueOf(level.softColor(ctx))
            root.setOnClickListener { onClick(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<ScanResult>() {
        override fun areItemsTheSame(a: ScanResult, b: ScanResult) = a.id == b.id
        override fun areContentsTheSame(a: ScanResult, b: ScanResult) = a == b
    }
}
