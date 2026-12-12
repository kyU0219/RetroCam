package com.retrocam.app.model

import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

data class CameraZoomState(
    val currentRatio: Float = 1f,
    val minRatio: Float = 1f,
    val maxRatio: Float = 1f
) {
    val isZoomSupported: Boolean
        get() = maxRatio > minRatio + 0.05f
}

object ZoomLogic {
    fun clampRatio(target: Float, minRatio: Float, maxRatio: Float): Float {
        val safeMin = minRatio.coerceAtLeast(0.1f)
        val safeMax = maxRatio.coerceAtLeast(safeMin)
        return target.coerceIn(safeMin, safeMax)
    }

    fun applyPinchScale(
        baseRatio: Float,
        scaleFactor: Float,
        minRatio: Float,
        maxRatio: Float
    ): Float {
        if (!scaleFactor.isFinite() || scaleFactor <= 0f) {
            return clampRatio(baseRatio, minRatio, maxRatio)
        }
        return clampRatio(baseRatio * scaleFactor, minRatio, maxRatio)
    }

    /**
     * Maps a zoom ratio onto a perceptually uniform [0f, 1f] logarithmic slider fraction.
     */
    fun ratioToSliderFraction(ratio: Float, minRatio: Float, maxRatio: Float): Float {
        val safeMin = minRatio.coerceAtLeast(0.1f)
        val safeMax = maxRatio.coerceAtLeast(safeMin)
        if (safeMax <= safeMin + 0.001f) return 0f
        val clamped = clampRatio(ratio, safeMin, safeMax)
        val frac = ln(clamped / safeMin) / ln(safeMax / safeMin)
        return frac.coerceIn(0f, 1f)
    }

    /**
     * Maps a [0f, 1f] slider fraction back to a continuous zoom ratio.
     */
    fun sliderFractionToRatio(fraction: Float, minRatio: Float, maxRatio: Float): Float {
        val safeMin = minRatio.coerceAtLeast(0.1f)
        val safeMax = maxRatio.coerceAtLeast(safeMin)
        val f = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
        if (safeMax <= safeMin + 0.001f) return safeMin
        val ratio = safeMin * exp(f * ln(safeMax / safeMin))
        return clampRatio(ratio, safeMin, safeMax)
    }

    /**
     * Formats continuous zoom ratio to 1 decimal place (e.g., "1.0x", "1.5x").
     */
    fun formatZoomLabel(ratio: Float): String {
        val safe = if (ratio.isFinite() && ratio > 0f) ratio else 1f
        val roundedTenth = (safe * 10f).roundToInt() / 10f
        return String.format(Locale.US, "%.1fx", roundedTenth)
    }
}
