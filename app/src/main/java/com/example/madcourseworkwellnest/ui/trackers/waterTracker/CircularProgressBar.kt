package com.example.madcourseworkwellnest.ui.trackers.waterTracker // Adjust to your package structure

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.madcourseworkwellnest.R // Make sure this R is correctly imported

class CircularProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.blue_light_bg) // Use your light blue color
        style = Paint.Style.STROKE
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.blue_progress) // Define a new color for the progress, e.g., a darker blue
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND // Makes the ends of the progress arc rounded
    }

    private val innerCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE // Inner circle color
        style = Paint.Style.FILL
    }

    private var strokeWidth = 0f
    private val rectF = RectF()
    private var progress = 0 // Progress in percentage (0-100)

    init {
        // You can define a custom attribute for stroke width if needed,
        // or set a default and adjust programmatically.
        // For simplicity, setting a default here.
        strokeWidth = resources.displayMetrics.density * 20 // Example: 20dp stroke width
        backgroundPaint.strokeWidth = strokeWidth
        progressPaint.strokeWidth = strokeWidth
    }

    fun setProgress(progress: Int) {
        this.progress = progress.coerceIn(0, 100) // Ensure progress is between 0 and 100
        invalidate() // Redraw the view
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val centerX = w / 2f
        val centerY = h / 2f
        val radius = (minOf(w, h) / 2f) - (strokeWidth / 2f) // Adjust for stroke width

        rectF.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw the background circle (the "track")
        canvas.drawOval(rectF, backgroundPaint)

        // Draw the progress arc
        val sweepAngle = 360 * progress / 100f
        canvas.drawArc(rectF, -90f, sweepAngle, false, progressPaint) // Start from top (-90 degrees)

        // Draw the inner white circle to create the "hollow" effect
        // The radius of the inner circle should be smaller than the progress bar's inner edge
        val innerCircleRadius = (rectF.width() / 2f) - strokeWidth
        canvas.drawCircle(rectF.centerX(), rectF.centerY(), innerCircleRadius, innerCirclePaint)
    }
}