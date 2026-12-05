package com.project.smsscamdetector.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import com.project.smsscamdetector.R
import kotlin.math.min

class RiskMeterView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var score: Int = 0
    private var meterColor: Int = ContextCompat.getColor(context, R.color.safe)

    private val density = resources.displayMetrics.density
    private val strokePx = 12f * density
    private val arcRect = RectF()

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = strokePx
        color = ContextCompat.getColor(context, R.color.teal_light)
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = strokePx
        color = meterColor
    }

    private val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 28f, resources.displayMetrics)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        color = ContextCompat.getColor(context, R.color.ink)
    }

    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12f, resources.displayMetrics)
        color = ContextCompat.getColor(context, R.color.ink_muted)
    }

    fun setRisk(score: Int, color: Int) {
        this.score = score.coerceIn(0, 100)
        this.meterColor = color
        fillPaint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val pad = strokePx / 2f + 4f * density
        val diameter = min(width.toFloat() - 2f * pad, (height.toFloat() - 2f * pad) * 2f)
        if (diameter <= 0f) return

        val left = (width - diameter) / 2f
        val top = pad
        arcRect.set(left, top, left + diameter, top + diameter)

        canvas.drawArc(arcRect, 180f, 180f, false, trackPaint)
        val sweep = (score / 100f) * 180f
        if (sweep > 0f) {
            canvas.drawArc(arcRect, 180f, sweep, false, fillPaint)
        }

        val cx = width / 2f
        val baseline = arcRect.centerY() - 14f * density
        canvas.drawText(score.toString(), cx, baseline, scorePaint)
        canvas.drawText("/ 100", cx, baseline + 18f * density, subPaint)
    }
}
