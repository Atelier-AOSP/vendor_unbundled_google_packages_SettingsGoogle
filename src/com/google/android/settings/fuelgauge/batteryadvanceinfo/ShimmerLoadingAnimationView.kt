/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.content.Context
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import com.google.android.settings.R
import kotlin.math.roundToInt

/** Animated placeholder lines shown while a battery usage summary loads. */
class ShimmerLoadingAnimationView
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) :
    View(context, attrs, defStyleAttr) {

    private val isRtl = layoutDirection == LAYOUT_DIRECTION_RTL
    private val resources: Resources = context.resources
    private val lineHeight = resources.getDimensionPixelSize(R.dimen.loading_bar_line_height)
    private val lineSpacing = resources.getDimensionPixelOffset(R.dimen.loading_bar_line_spacing)
    private val cornerRadius = resources.getDimension(R.dimen.loading_bar_corner_radius)
    private val colors =
        intArrayOf(
            context.getColor(R.color.loading_bar_primary),
            context.getColor(R.color.loading_bar_tertiary),
        )
    private val lineCount = (LINE_COUNT * resources.configuration.fontScale).roundToInt()
    private val lineSpaceCount = (lineCount - 1).coerceAtLeast(0)
    private val gradientPaint = Paint().apply { style = Paint.Style.FILL }
    private lateinit var lineRectangles: Array<RectF>
    private var animationStartTime = 0L

    private val viewHeight: Int
        get() = paddingTop + lineCount * lineHeight + lineSpaceCount * lineSpacing + paddingBottom

    private val viewWidthNoPadding: Int
        get() = measuredWidth - paddingStart - paddingEnd

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = viewHeight
        val isSizeChanged = width != measuredWidth || height != measuredHeight
        setMeasuredDimension(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
        if (isSizeChanged) {
            lineRectangles = createLineRectangles()
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (animationStartTime == 0L) {
            animationStartTime = SystemClock.elapsedRealtime()
        }
        var progress =
            ((SystemClock.elapsedRealtime() - animationStartTime) % ANIMATION_DURATION_MS) /
                ANIMATION_DURATION_MS
        if (isRtl) {
            progress = 1f - progress
        }
        for (index in lineRectangles.indices) {
            gradientPaint.shader =
                createLinearGradient(((index % lineCount) * LINE_PHASE_OFFSET + progress) % 1f)
            canvas.drawRoundRect(lineRectangles[index], cornerRadius, cornerRadius, gradientPaint)
        }
        postInvalidate()
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        if (visibility == VISIBLE && this.visibility != VISIBLE) {
            animationStartTime = 0L
        }
    }

    private fun createLineRectangles(): Array<RectF> =
        Array(lineCount) { index ->
            val top = paddingTop + index * lineHeight + lineSpacing * index
            val bottom = lineHeight + top
            val lineWidth =
                if (index == lineCount - 1) {
                    viewWidthNoPadding * LAST_LINE_WIDTH_NUMERATOR / LAST_LINE_WIDTH_DENOMINATOR
                } else {
                    viewWidthNoPadding.toFloat()
                }
            RectF(
                (if (isRtl) paddingLeft + viewWidthNoPadding - lineWidth else paddingLeft)
                    .toFloat(),
                top.toFloat(),
                (if (isRtl) paddingLeft + viewWidthNoPadding else paddingLeft + lineWidth)
                    .toFloat(),
                bottom.toFloat(),
            )
        }

    private fun createLinearGradient(offset: Float): Shader {
        val stopCount = colors.size * 2
        val colorAndPositions =
            Array(stopCount) { index ->
                var position = index.toFloat() / stopCount + offset
                if (position > 1f) {
                    position -= 1f
                }
                ColorAndPosition(colors[index % colors.size], position)
            }
        colorAndPositions.sortBy { it.position }
        val startX = viewWidthNoPadding * GRADIENT_START
        val endX = viewWidthNoPadding * GRADIENT_END
        val y = lineHeight * 2f
        return LinearGradient(
            startX,
            y,
            endX,
            y,
            colorAndPositions.map { it.color }.toIntArray(),
            colorAndPositions.map { it.position }.toFloatArray(),
            Shader.TileMode.REPEAT,
        )
    }

    private data class ColorAndPosition(val color: Int, val position: Float)

    private companion object {
        const val LINE_COUNT = 2f
        const val ANIMATION_DURATION_MS = 2000f
        const val LINE_PHASE_OFFSET = 0.833f
        const val LAST_LINE_WIDTH_NUMERATOR = 3f
        const val LAST_LINE_WIDTH_DENOMINATOR = 5f
        const val GRADIENT_START = -0.5f
        const val GRADIENT_END = 1.5f
    }
}
