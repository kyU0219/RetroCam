package com.retrocam.app.imaging

import kotlin.math.max

data class SegmentPoint(
    val x: Float,
    val y: Float
)

data class SegmentPolygon(
    val points: List<SegmentPoint>
)

/**
 * Pure geometric generator for angular 7-segment digital quartz-date characters (`0`-`9`, `/`, `-`, `.`, `:`).
 * Shared by both Compose live preview (`DateStampOverlay`) and Android Bitmap burn-in (`DateStampRenderer`)
 * so preview and exported JPEG match pixel-for-pixel without relying on external font files.
 */
object SevenSegmentDateGeometry {

    // Segment bit flags: A=top, B=top-right, C=bottom-right, D=bottom, E=bottom-left, F=top-left, G=middle
    private const val SEG_A = 1 shl 0
    private const val SEG_B = 1 shl 1
    private const val SEG_C = 1 shl 2
    private const val SEG_D = 1 shl 3
    private const val SEG_E = 1 shl 4
    private const val SEG_F = 1 shl 5
    private const val SEG_G = 1 shl 6

    const val CELL_ASPECT_WIDTH: Float = 0.54f
    const val CHAR_SPACING_RATIO: Float = 0.18f
    private const val SLASH_WIDTH_RATIO: Float = 0.36f
    private const val THICKNESS_RATIO: Float = 0.135f
    private const val GAP_RATIO: Float = 0.024f

    fun segmentMaskForDigit(ch: Char): Int = when (ch) {
        '0' -> SEG_A or SEG_B or SEG_C or SEG_D or SEG_E or SEG_F
        '1' -> SEG_B or SEG_C
        '2' -> SEG_A or SEG_B or SEG_D or SEG_E or SEG_G
        '3' -> SEG_A or SEG_B or SEG_C or SEG_D or SEG_G
        '4' -> SEG_B or SEG_C or SEG_F or SEG_G
        '5' -> SEG_A or SEG_C or SEG_D or SEG_F or SEG_G
        '6' -> SEG_A or SEG_C or SEG_D or SEG_E or SEG_F or SEG_G
        '7' -> SEG_A or SEG_B or SEG_C
        '8' -> SEG_A or SEG_B or SEG_C or SEG_D or SEG_E or SEG_F or SEG_G
        '9' -> SEG_A or SEG_B or SEG_C or SEG_D or SEG_F or SEG_G
        '-' -> SEG_G
        else -> 0
    }

    fun measureWidth(text: String, digitHeight: Float): Float {
        if (text.isEmpty() || digitHeight <= 0f) return 0f
        val spacing = digitHeight * CHAR_SPACING_RATIO
        var total = 0f
        text.forEachIndexed { index, ch ->
            total += charWidth(ch, digitHeight)
            if (index < text.lastIndex) {
                total += spacing
            }
        }
        return total
    }

    fun buildPolygons(
        text: String,
        left: Float,
        top: Float,
        digitHeight: Float
    ): List<SegmentPolygon> {
        if (text.isEmpty() || digitHeight <= 0f) return emptyList()

        val result = mutableListOf<SegmentPolygon>()
        val spacing = digitHeight * CHAR_SPACING_RATIO
        val t = max(digitHeight * THICKNESS_RATIO, 1f)
        val gap = digitHeight * GAP_RATIO

        var cursorX = left
        text.forEachIndexed { index, ch ->
            val w = charWidth(ch, digitHeight)
            when (ch) {
                '/' -> result.add(buildSlashPolygon(cursorX, top, w, digitHeight, t))
                '.' -> result.add(buildDotPolygon(cursorX + (w - t) * 0.5f, top + digitHeight - t, t))
                ':' -> {
                    val dotX = cursorX + (w - t) * 0.5f
                    result.add(buildDotPolygon(dotX, top + digitHeight * 0.28f - t * 0.5f, t))
                    result.add(buildDotPolygon(dotX, top + digitHeight * 0.72f - t * 0.5f, t))
                }
                else -> {
                    val mask = segmentMaskForDigit(ch)
                    if (mask != 0) {
                        addDigitSegments(
                            out = result,
                            mask = mask,
                            x = cursorX,
                            y = top,
                            w = w,
                            h = digitHeight,
                            t = t,
                            gap = gap
                        )
                    }
                }
            }
            cursorX += w
            if (index < text.lastIndex) {
                cursorX += spacing
            }
        }
        return result
    }

    private fun charWidth(ch: Char, digitHeight: Float): Float = when (ch) {
        '/' -> digitHeight * SLASH_WIDTH_RATIO
        '.', ':' -> digitHeight * 0.22f
        else -> digitHeight * CELL_ASPECT_WIDTH
    }

    private fun addDigitSegments(
        out: MutableList<SegmentPolygon>,
        mask: Int,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        t: Float,
        gap: Float
    ) {
        val halfT = t * 0.5f
        val midY = y + h * 0.5f

        if ((mask and SEG_A) != 0) {
            out.add(horizontalBar(x + halfT + gap, x + w - halfT - gap, y + halfT, t))
        }
        if ((mask and SEG_G) != 0) {
            out.add(horizontalBar(x + halfT + gap, x + w - halfT - gap, midY, t))
        }
        if ((mask and SEG_D) != 0) {
            out.add(horizontalBar(x + halfT + gap, x + w - halfT - gap, y + h - halfT, t))
        }
        if ((mask and SEG_F) != 0) {
            out.add(verticalBar(x + halfT, y + halfT + gap, midY - gap, t))
        }
        if ((mask and SEG_B) != 0) {
            out.add(verticalBar(x + w - halfT, y + halfT + gap, midY - gap, t))
        }
        if ((mask and SEG_E) != 0) {
            out.add(verticalBar(x + halfT, midY + gap, y + h - halfT - gap, t))
        }
        if ((mask and SEG_C) != 0) {
            out.add(verticalBar(x + w - halfT, midY + gap, y + h - halfT - gap, t))
        }
    }

    // Crisp beveled horizontal hexagonal LED segment
    private fun horizontalBar(
        xStart: Float,
        xEnd: Float,
        centerY: Float,
        thickness: Float
    ): SegmentPolygon {
        val halfT = thickness * 0.5f
        val bevel = halfT.coerceAtMost((xEnd - xStart) * 0.35f)
        return SegmentPolygon(
            listOf(
                SegmentPoint(xStart, centerY),
                SegmentPoint(xStart + bevel, centerY - halfT),
                SegmentPoint(xEnd - bevel, centerY - halfT),
                SegmentPoint(xEnd, centerY),
                SegmentPoint(xEnd - bevel, centerY + halfT),
                SegmentPoint(xStart + bevel, centerY + halfT)
            )
        )
    }

    // Crisp beveled vertical hexagonal LED segment
    private fun verticalBar(
        centerX: Float,
        yStart: Float,
        yEnd: Float,
        thickness: Float
    ): SegmentPolygon {
        val halfT = thickness * 0.5f
        val bevel = halfT.coerceAtMost((yEnd - yStart) * 0.35f)
        return SegmentPolygon(
            listOf(
                SegmentPoint(centerX, yStart),
                SegmentPoint(centerX + halfT, yStart + bevel),
                SegmentPoint(centerX + halfT, yEnd - bevel),
                SegmentPoint(centerX, yEnd),
                SegmentPoint(centerX - halfT, yEnd - bevel),
                SegmentPoint(centerX - halfT, yStart + bevel)
            )
        )
    }

    // Angular quartz-style diagonal slash `/`
    private fun buildSlashPolygon(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        thickness: Float
    ): SegmentPolygon {
        val stroke = thickness * 0.92f
        val insetY = h * 0.06f
        return SegmentPolygon(
            listOf(
                SegmentPoint(x + w - stroke, y + insetY),
                SegmentPoint(x + w, y + insetY),
                SegmentPoint(x + stroke, y + h - insetY),
                SegmentPoint(x, y + h - insetY)
            )
        )
    }

    private fun buildDotPolygon(x: Float, y: Float, size: Float): SegmentPolygon =
        SegmentPolygon(
            listOf(
                SegmentPoint(x, y),
                SegmentPoint(x + size, y),
                SegmentPoint(x + size, y + size),
                SegmentPoint(x, y + size)
            )
        )
}
