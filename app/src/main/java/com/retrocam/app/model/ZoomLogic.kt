package com.retrocam.app.model

import java.util.Locale
import kotlin.math.abs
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
        currentRatio: Float,
        scaleFactor: Float,
        minRatio: Float,
        maxRatio: Float
    ): Float {
        if (!scaleFactor.isFinite() || scaleFactor <= 0f) {
            return clampRatio(currentRatio, minRatio, maxRatio)
        }
        return clampRatio(currentRatio * scaleFactor, minRatio, maxRatio)
    }

    /**
     * Builds up to 4 clean zoom presets tailored to the device's supported zoom range.
     */
    fun buildPresetRatios(minRatio: Float, maxRatio: Float): List<Float> {
        val presets = mutableListOf<Float>()

        if (minRatio <= 0.75f) {
            val wideRounded = (minRatio * 10f).roundToInt() / 10f
            presets.add(wideRounded.coerceIn(minRatio, 0.7f))
        }

        if (1f in minRatio..maxRatio) {
            presets.add(1f)
        } else {
            presets.add(minRatio)
        }

        if (maxRatio >= 2f) {
            presets.add(2f)
        }
        if (maxRatio >= 3f) {
            presets.add(3f)
        } else if (maxRatio >= 1.5f && presets.none { abs(it - maxRatio) < 0.25f } && presets.size < 3) {
            val roundedMax = (maxRatio * 10f).roundToInt() / 10f
            presets.add(roundedMax)
        }

        return presets.distinctBy { (it * 10f).roundToInt() }
    }

    fun findClosestPresetIndex(currentRatio: Float, presets: List<Float>): Int {
        if (presets.isEmpty()) return -1
        var bestIdx = 0
        var bestDiff = Float.MAX_VALUE
        presets.forEachIndexed { index, ratio ->
            val diff = abs(currentRatio - ratio)
            if (diff < bestDiff) {
                bestDiff = diff
                bestIdx = index
            }
        }
        return bestIdx
    }

    fun formatZoomLabel(ratio: Float): String {
        val roundedTenth = (ratio * 10f).roundToInt() / 10f
        val isWhole = abs(roundedTenth - roundedTenth.roundToInt()) < 0.05f
        return if (isWhole) {
            "${roundedTenth.roundToInt()}x"
        } else {
            String.format(Locale.US, "%.1fx", roundedTenth)
        }
    }
}
