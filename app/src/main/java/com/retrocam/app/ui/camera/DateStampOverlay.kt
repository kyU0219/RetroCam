package com.retrocam.app.ui.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.retrocam.app.imaging.SegmentPolygon
import com.retrocam.app.imaging.SevenSegmentDateGeometry
import com.retrocam.app.model.DateStampConfig
import com.retrocam.app.model.DateStampFormat
import kotlin.math.min

/**
 * Live preview 7-segment digital quartz-date overlay matching DateStampRenderer's
 * exact angular geometry, size, and bottom-right placement.
 */
@Composable
fun DateStampOverlay(
    config: DateStampConfig,
    containerSize: IntSize,
    dateText: String = DateStampFormat.formatDate(),
    modifier: Modifier = Modifier
) {
    if (!config.enabled || containerSize.width <= 0 || containerSize.height <= 0 || dateText.isBlank()) {
        return
    }

    val width = containerSize.width.toFloat()
    val height = containerSize.height.toFloat()
    val shortEdge = min(width, height)
    val digitHeight = (shortEdge * DateStampFormat.DIGIT_HEIGHT_RATIO).coerceAtLeast(10f)
    val rightMarginPx = shortEdge * DateStampFormat.RIGHT_MARGIN_RATIO
    val bottomMarginPx = shortEdge * DateStampFormat.BOTTOM_MARGIN_RATIO

    val path = remember(dateText, containerSize) {
        val stampWidth = SevenSegmentDateGeometry.measureWidth(dateText, digitHeight)
        val left = (width - rightMarginPx - stampWidth).coerceAtLeast(0f)
        val top = (height - bottomMarginPx - digitHeight).coerceAtLeast(0f)
        SevenSegmentDateGeometry.buildPolygons(
            text = dateText,
            left = left,
            top = top,
            digitHeight = digitHeight
        ).toComposePath()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawSevenSegmentStamp(
            path = path,
            digitHeight = digitHeight,
            fillColor = config.color.composeColor,
            glowColor = Color(config.color.argbGlowColor)
        )
    }
}

/**
 * Compact 7-segment digital date preview for the Date Stamp control card.
 */
@Composable
fun SevenSegmentDatePreview(
    dateText: String,
    color: Color,
    glowColor: Color,
    digitHeight: Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val digitHeightPx = with(density) { digitHeight.toPx() }
    val widthPx = remember(dateText, digitHeightPx) {
        SevenSegmentDateGeometry.measureWidth(dateText, digitHeightPx)
    }
    val widthDp = with(density) { widthPx.toDp() }

    val path = remember(dateText, digitHeightPx) {
        SevenSegmentDateGeometry.buildPolygons(
            text = dateText,
            left = 0f,
            top = 0f,
            digitHeight = digitHeightPx
        ).toComposePath()
    }

    Canvas(modifier = modifier.size(width = widthDp, height = digitHeight)) {
        drawSevenSegmentStamp(
            path = path,
            digitHeight = digitHeightPx,
            fillColor = color,
            glowColor = glowColor
        )
    }
}

private fun List<SegmentPolygon>.toComposePath(): Path = Path().apply {
    forEach { polygon ->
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

private fun DrawScope.drawSevenSegmentStamp(
    path: Path,
    digitHeight: Float,
    fillColor: Color,
    glowColor: Color
) {
    val shadowOffset = (digitHeight * 0.055f).coerceAtLeast(1f)

    // 1. Dark legibility backing
    translate(left = shadowOffset, top = shadowOffset) {
        drawPath(
            path = path,
            color = Color(0x66000000),
            style = Fill
        )
    }

    // 2. Subtle retro LED glow halo
    drawPath(
        path = path,
        color = glowColor.copy(alpha = 0.55f),
        style = Stroke(
            width = (digitHeight * 0.12f).coerceAtLeast(1.2f),
            join = StrokeJoin.Miter
        )
    )

    // 3. Sharp angular 7-segment fill
    drawPath(
        path = path,
        color = fillColor,
        style = Fill
    )
}
