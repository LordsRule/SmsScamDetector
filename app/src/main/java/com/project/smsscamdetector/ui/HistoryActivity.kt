package com.project.smsscamdetector.ui

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.project.smsscamdetector.R
import com.project.smsscamdetector.data.AppDatabase
import com.project.smsscamdetector.data.ScanResult
import com.project.smsscamdetector.databinding.ActivityHistoryBinding
import com.project.smsscamdetector.detector.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HistoryActivity : BaseActivity() {

    private lateinit var binding: ActivityHistoryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSystemBars(binding.root)
        binding.btnBack.setOnClickListener { finish() }

        val adapter = HistoryAdapter { item ->
            startActivity(Intent(this, DetailsActivity::class.java).putExtra(Extras.SCAN_ID, item.id))
        }
        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = adapter
        adapter.onListApplied = { refreshEmptyState(adapter) }

        // swipe a row away to delete it; the snackbar lets you bring it back
        val swipeToDelete = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                deleteWithUndo(adapter.currentList[position])
            }

            private val swipePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val deleteIcon = ContextCompat.getDrawable(this@HistoryActivity, R.drawable.ic_delete)
                ?.mutate()
                ?.also { DrawableCompat.setTint(it, ContextCompat.getColor(this@HistoryActivity, R.color.danger_text)) }

            // red area and a bin icon behind the row while it is being swiped
            override fun onChildDraw(
                canvas: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX != 0f) {
                    val row = viewHolder.itemView
                    val radius = resources.getDimension(R.dimen.card_radius)
                    val swipedRight = dX > 0
                    swipePaint.color = ContextCompat.getColor(this@HistoryActivity, R.color.danger_light)
                    val left = if (swipedRight) row.left.toFloat() else row.right + dX
                    val right = if (swipedRight) row.left + dX else row.right.toFloat()
                    canvas.drawRoundRect(RectF(left, row.top.toFloat(), right, row.bottom.toFloat()), radius, radius, swipePaint)

                    deleteIcon?.let { icon ->
                        val margin = resources.getDimensionPixelSize(R.dimen.gap_m)
                        val size = icon.intrinsicHeight
                        val top = row.top + (row.height - size) / 2
                        val iconLeft = if (swipedRight) row.left + margin else row.right - margin - size
                        // draw the icon only when the red area is wide enough for it
                        if (kotlin.math.abs(dX) > margin + size) {
                            icon.setBounds(iconLeft, top, iconLeft + size, top + size)
                            icon.draw(canvas)
                        }
                    }
                }
                super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }
        ItemTouchHelper(swipeToDelete).attachToRecyclerView(binding.recycler)

        binding.chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val level = when (checkedIds.firstOrNull()) {
                R.id.chipSafe -> RiskLevel.SAFE
                R.id.chipSuspicious -> RiskLevel.SUSPICIOUS
                R.id.chipHigh -> RiskLevel.HIGH
                else -> null
            }
            adapter.setFilter(level)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AppDatabase.get(this@HistoryActivity).scanDao().observeAll().collect { list ->
                    loaded = true
                    adapter.setAllItems(list)
                    refreshEmptyState(adapter)
                    binding.btnClear.isEnabled = list.isNotEmpty()
                }
            }
        }

        binding.btnClear.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_clear_history_title)
                .setMessage(R.string.dialog_clear_history_message)
                .setPositiveButton(R.string.btn_delete) { _, _ ->
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) { AppDatabase.get(this@HistoryActivity).scanDao().deleteAll() }
                    }
                }
                .setNegativeButton(R.string.btn_cancel, null)
                .show()
        }
    }

    private fun deleteWithUndo(item: ScanResult) {
        val dao = AppDatabase.get(this).scanDao()
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { dao.deleteById(item.id) }
            Snackbar.make(binding.root, R.string.snackbar_scan_deleted, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.btnClear)
                .setAction(R.string.btn_undo) {
                    // same id and time, so the row comes back where it was
                    lifecycleScope.launch { withContext(Dispatchers.IO) { dao.insert(item) } }
                }
                .show()
        }
    }

    // false until the database has answered once, so the "empty" card never flashes on open
    private var loaded = false

    private fun refreshEmptyState(adapter: HistoryAdapter) {
        if (!loaded) {
            binding.emptyState.visibility = View.GONE
            return
        }
        val empty = adapter.itemCount == 0
        binding.recycler.visibility = if (empty) View.GONE else View.VISIBLE
        binding.emptyState.visibility = if (empty) View.VISIBLE else View.GONE
        if (empty) {
            binding.tvEmpty.setText(
                if (adapter.totalCount() == 0) R.string.empty_history else R.string.empty_filter
            )
        }
    }
}
