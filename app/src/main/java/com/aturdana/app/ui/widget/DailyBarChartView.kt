package com.aturdana.app.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.aturdana.app.R

/** Diagram batang sederhana (7 hari) tanpa library eksternal. */
class DailyBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var values: List<Long> = List(7) { 0L }
    private var labels: List<String> = emptyList()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.brand_cyan)
    }
    private val guidePaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.divider)
        strokeWidth = dp(1f)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, 12f, context.resources.displayMetrics
        )
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.poppins_regular)
    }
    private val rect = RectF()

    fun setBarColor(@ColorInt color: Int) {
        barPaint.color = color
        invalidate()
    }

    fun setData(values: List<Long>, labels: List<String>) {
        this.values = values
        this.labels = labels
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val count = values.size
        if (count == 0) return

        // Label lebih kecil bila batang banyak (mis. 12 bulan).
        labelPaint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, if (count > 7) 9f else 12f, context.resources.displayMetrics
        )

        val chartTop = dp(8f)
        val chartBottom = height - dp(26f)
        val chartHeight = chartBottom - chartTop

        for (i in 0..3) {
            val y = chartTop + chartHeight * i / 3f
            canvas.drawLine(0f, y, width.toFloat(), y, guidePaint)
        }

        val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
        val slot = width.toFloat() / count
        val barWidth = slot * 0.5f

        for (i in 0 until count) {
            val centerX = slot * i + slot / 2f
            val value = values[i]
            if (value > 0) {
                val barHeight = (chartHeight * (value.toFloat() / max)).coerceAtLeast(dp(4f))
                rect.set(centerX - barWidth / 2f, chartBottom - barHeight, centerX + barWidth / 2f, chartBottom)
                canvas.drawRoundRect(rect, dp(6f), dp(6f), barPaint)
            }
            labels.getOrNull(i)?.let { canvas.drawText(it, centerX, height - dp(6f), labelPaint) }
        }
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics)
}
