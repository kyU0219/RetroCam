package com.retrocam.app.imaging

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.retrocam.app.model.DateStampConfig
import com.retrocam.app.model.DateStampFormat
import kotlin.math.min

/**
 * Burns an angular 7-segment digital quartz-date stamp onto the bottom-right corner
 * of the processed Bitmap using the exact same geometry and proportions as DateStampOverlay.
 */
object DateStampRenderer {

    fun applyDateStamp(
        source: Bitmap,
        config: DateStampConfig,
        dateText: String = DateStampFormat.formatDate()
    ): Bitmap {
        if (!config.enabled || dateText.isBlank()) return source

        val target = if (source.isMutable && source.config == Bitmap.Config.ARGB_8888) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
                ?: error("Failed to copy bitmap for date stamp rendering")
        }

        val width = target.width.toFloat()
        val height = target.height.toFloat()
        val shortEdge = min(width, height)

        val digitHeight = (shortEdge * DateStampFormat.DIGIT_HEIGHT_RATIO).coerceAtLeast(12f)
        val rightMarginPx = shortEdge * DateStampFormat.RIGHT_MARGIN_RATIO
        val bottomMarginPx = shortEdge * DateStampFormat.BOTTOM_MARGIN_RATIO

        val stampWidth = SevenSegmentDateGeometry.measureWidth(dateText, digitHeight)
        val left = (width - rightMarginPx - stampWidth).coerceAtLeast(0f)
        val top = (height - bottomMarginPx - digitHeight).coerceAtLeast(0f)

        val polygons = SevenSegmentDateGeometry.buildPolygons(
            text = dateText,
            left = left,
            top = top,
            digitHeight = digitHeight
        )
        if (polygons.isEmpty()) return target

        val combinedPath = Path().apply {
            polygons.forEach { polygon ->
                val pts = polygon.points
                if (pts.isNotEmpty()) {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x, pts[i].y)
                    }
                    close()
                }
            }
        }

        val canvas = Canvas(target)
        val shadowOffset = (digitHeight * 0.055f).coerceAtLeast(1f)

        // 1. Dark drop shadow for crisp readability on bright areas
        val backingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x66000000
        }
        canvas.save()
        canvas.translate(shadowOffset, shadowOffset)
        canvas.drawPath(combinedPath, backingPaint)
        canvas.restore()

        // 2. Subtle retro quartz-LED glow halo
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (digitHeight * 0.12f).coerceAtLeast(1.5f)
            strokeJoin = Paint.Join.MITER
            color = config.color.argbGlowColor
            alpha = 140
        }
        canvas.drawPath(combinedPath, glowPaint)

        // 3. Sharp angular 7-segment fill
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = config.color.argbColor
            setShadowLayer(
                digitHeight * 0.18f,
                0f,
                digitHeight * 0.03f,
                config.color.argbGlowColor
            )
        }
        canvas.drawPath(combinedPath, fillPaint)

        return target
    }
}
