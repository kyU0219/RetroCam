package com.retrocam.app.ui.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrocam.app.model.CompositionGuide
import com.retrocam.app.ui.theme.GlassOverlay
import kotlin.math.min

/**
 * Preview-only composition guide overlay.
 * Intentionally lives purely in the Compose UI layer and is never passed into
 * ImageProcessingPipeline, so guides never appear in saved JPEG images.
 */
@Composable
fun CompositionGuideOverlay(
    guide: CompositionGuide,
    opacity: Float,
    modifier: Modifier = Modifier
) {
    if (guide == CompositionGuide.NONE) return

    val safeOpacity = CompositionGuide.clampOpacity(opacity)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineColor = Color.White.copy(alpha = safeOpacity)
            val shadowColor = Color.Black.copy(alpha = safeOpacity * 0.42f)
            val strokePx = 1.25.dp.toPx()
            val emphasizedStrokePx = 2.0.dp.toPx()
            val dashEffect = PathEffect.dashPathEffect(
                floatArrayOf(8.dp.toPx(), 6.dp.toPx()),
                0f
            )
            val subtleDashEffect = PathEffect.dashPathEffect(
                floatArrayOf(5.dp.toPx(), 6.dp.toPx()),
                0f
            )

            when (guide) {
                CompositionGuide.NONE -> Unit
                CompositionGuide.RULE_OF_THIRDS -> drawGridGuide(
                    ratios = floatArrayOf(1f / 3f, 2f / 3f),
                    lineColor = lineColor,
                    shadowColor = shadowColor,
                    strokePx = strokePx
                )
                CompositionGuide.GOLDEN_RATIO -> drawGridGuide(
                    ratios = floatArrayOf(
                        CompositionGuide.GOLDEN_LOWER,
                        CompositionGuide.GOLDEN_UPPER
                    ),
                    lineColor = lineColor,
                    shadowColor = shadowColor,
                    strokePx = strokePx
                )
                CompositionGuide.SINGLE_POINT -> drawSinglePointGuide(
                    lineColor = lineColor,
                    shadowColor = shadowColor,
                    strokePx = strokePx,
                    dashEffect = dashEffect
                )
                CompositionGuide.TWO_POINT -> drawTwoPointGuide(
                    lineColor = lineColor,
                    shadowColor = shadowColor,
                    strokePx = strokePx,
                    dashEffect = dashEffect,
                    subtleDashEffect = subtleDashEffect
                )
                CompositionGuide.TRIANGLE -> drawTriangleGuide(
                    lineColor = lineColor,
                    shadowColor = shadowColor,
                    strokePx = strokePx,
                    dashEffect = dashEffect
                )
                CompositionGuide.VANISHING_POINT -> drawVanishingPointGuide(
                    lineColor = lineColor,
                    shadowColor = shadowColor,
                    strokePx = strokePx,
                    subtleDashEffect = subtleDashEffect
                )
                CompositionGuide.TWO_THIRDS -> drawTwoThirdsGuide(
                    lineColor = lineColor,
                    shadowColor = shadowColor,
                    strokePx = strokePx,
                    emphasizedStrokePx = emphasizedStrokePx,
                    subtleDashEffect = subtleDashEffect
                )
            }
        }

        if (guide == CompositionGuide.TWO_THIRDS) {
            // Crisp non-intrusive 1/3 & 2/3 zone indicators along right edge
            Text(
                text = "1/3",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                ),
                color = Color.White.copy(alpha = (safeOpacity * 0.9f).coerceAtLeast(0.35f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 12.dp)
            )
            Text(
                text = "2/3",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                ),
                color = Color.White.copy(alpha = (safeOpacity * 0.9f).coerceAtLeast(0.35f)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
            )
        }

        // Angle & composition guidance label pill
        guide.angleLabel?.let { angleLabel ->
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 12.dp, start = 12.dp)
                    .alpha(safeOpacity.coerceIn(0.45f, 0.95f))
                    .clip(RoundedCornerShape(50))
                    .background(GlassOverlay)
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${guide.displayName} · $angleLabel",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

private fun DrawScope.drawShadowedLine(
    start: Offset,
    end: Offset,
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float,
    pathEffect: PathEffect? = null
) {
    drawLine(
        color = shadowColor,
        start = start,
        end = end,
        strokeWidth = strokePx + 1.8.dp.toPx(),
        pathEffect = pathEffect
    )
    drawLine(
        color = lineColor,
        start = start,
        end = end,
        strokeWidth = strokePx,
        pathEffect = pathEffect
    )
}

private fun DrawScope.drawShadowedCircle(
    center: Offset,
    radius: Float,
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float,
    pathEffect: PathEffect? = null
) {
    drawCircle(
        color = shadowColor,
        radius = radius,
        center = center,
        style = Stroke(width = strokePx + 1.8.dp.toPx(), pathEffect = pathEffect)
    )
    drawCircle(
        color = lineColor,
        radius = radius,
        center = center,
        style = Stroke(width = strokePx, pathEffect = pathEffect)
    )
}

private fun DrawScope.drawGridGuide(
    ratios: FloatArray,
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float
) {
    val w = size.width
    val h = size.height

    ratios.forEach { r ->
        val x = w * r
        val y = h * r
        drawShadowedLine(Offset(x, 0f), Offset(x, h), lineColor, shadowColor, strokePx)
        drawShadowedLine(Offset(0f, y), Offset(w, y), lineColor, shadowColor, strokePx)
    }

    val dotRadius = 3.dp.toPx()
    ratios.forEach { rx ->
        ratios.forEach { ry ->
            val intersection = Offset(w * rx, h * ry)
            drawCircle(color = shadowColor, radius = dotRadius + 1.dp.toPx(), center = intersection)
            drawCircle(color = lineColor, radius = dotRadius, center = intersection)
        }
    }
}

private fun DrawScope.drawSinglePointGuide(
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float,
    dashEffect: PathEffect
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = min(size.width, size.height) * 0.25f

    drawShadowedCircle(
        center = center,
        radius = radius,
        lineColor = lineColor,
        shadowColor = shadowColor,
        strokePx = strokePx * 1.2f,
        pathEffect = dashEffect
    )

    val crossArm = 11.dp.toPx()
    drawShadowedLine(
        start = Offset(center.x - crossArm, center.y),
        end = Offset(center.x + crossArm, center.y),
        lineColor = lineColor,
        shadowColor = shadowColor,
        strokePx = strokePx
    )
    drawShadowedLine(
        start = Offset(center.x, center.y - crossArm),
        end = Offset(center.x, center.y + crossArm),
        lineColor = lineColor,
        shadowColor = shadowColor,
        strokePx = strokePx
    )
}

private fun DrawScope.drawTwoPointGuide(
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float,
    dashEffect: PathEffect,
    subtleDashEffect: PathEffect
) {
    val w = size.width
    val h = size.height
    val rectW = w * 0.34f
    val rectH = h * 0.28f
    val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

    val centerA = Offset(w * 0.31f, h * 0.33f)
    val centerB = Offset(w * 0.69f, h * 0.67f)

    // Subtle visual balance axis connecting the two subject zones
    drawShadowedLine(
        start = centerA,
        end = centerB,
        lineColor = lineColor.copy(alpha = lineColor.alpha * 0.55f),
        shadowColor = shadowColor.copy(alpha = shadowColor.alpha * 0.55f),
        strokePx = strokePx * 0.85f,
        pathEffect = subtleDashEffect
    )

    listOf(centerA, centerB).forEach { center ->
        val topLeft = Offset(center.x - rectW / 2f, center.y - rectH / 2f)
        val rectSize = Size(rectW, rectH)
        drawRoundRect(
            color = shadowColor,
            topLeft = topLeft,
            size = rectSize,
            cornerRadius = corner,
            style = Stroke(width = strokePx + 1.8.dp.toPx(), pathEffect = dashEffect)
        )
        drawRoundRect(
            color = lineColor,
            topLeft = topLeft,
            size = rectSize,
            cornerRadius = corner,
            style = Stroke(width = strokePx * 1.15f, pathEffect = dashEffect)
        )
        drawCircle(color = lineColor, radius = 2.5.dp.toPx(), center = center)
    }
}

private fun DrawScope.drawTriangleGuide(
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float,
    dashEffect: PathEffect
) {
    val w = size.width
    val h = size.height

    val topVertex = Offset(w * 0.50f, h * 0.25f)
    val bottomLeft = Offset(w * 0.24f, h * 0.72f)
    val bottomRight = Offset(w * 0.76f, h * 0.72f)
    val circleRadius = min(w, h) * 0.115f

    // Diagonal / triangle edges connecting the 3 dashed circles
    drawShadowedLine(topVertex, bottomLeft, lineColor, shadowColor, strokePx)
    drawShadowedLine(topVertex, bottomRight, lineColor, shadowColor, strokePx)
    drawShadowedLine(bottomLeft, bottomRight, lineColor, shadowColor, strokePx)

    listOf(topVertex, bottomLeft, bottomRight).forEach { vertex ->
        drawShadowedCircle(
            center = vertex,
            radius = circleRadius,
            lineColor = lineColor,
            shadowColor = shadowColor,
            strokePx = strokePx * 1.2f,
            pathEffect = dashEffect
        )
        drawCircle(color = lineColor, radius = 2.5.dp.toPx(), center = vertex)
    }
}

private fun DrawScope.drawVanishingPointGuide(
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float,
    subtleDashEffect: PathEffect
) {
    val w = size.width
    val h = size.height
    val vp = Offset(w * 0.50f, h * 0.48f)

    // Horizon line
    drawShadowedLine(
        start = Offset(0f, vp.y),
        end = Offset(w, vp.y),
        lineColor = lineColor,
        shadowColor = shadowColor,
        strokePx = strokePx * 1.1f
    )

    // Primary diagonal rays from all 4 corners
    listOf(
        Offset(0f, 0f),
        Offset(w, 0f),
        Offset(0f, h),
        Offset(w, h)
    ).forEach { corner ->
        drawShadowedLine(corner, vp, lineColor, shadowColor, strokePx)
    }

    // Secondary perspective rays from top & bottom edges
    val secondaryLineColor = lineColor.copy(alpha = lineColor.alpha * 0.65f)
    val secondaryShadowColor = shadowColor.copy(alpha = shadowColor.alpha * 0.65f)
    listOf(
        Offset(w * 0.25f, 0f),
        Offset(w * 0.75f, 0f),
        Offset(w * 0.25f, h),
        Offset(w * 0.75f, h)
    ).forEach { edgePoint ->
        drawShadowedLine(
            start = edgePoint,
            end = vp,
            lineColor = secondaryLineColor,
            shadowColor = secondaryShadowColor,
            strokePx = strokePx * 0.9f,
            pathEffect = subtleDashEffect
        )
    }

    // Vanishing point reticle
    drawShadowedCircle(
        center = vp,
        radius = 8.dp.toPx(),
        lineColor = lineColor,
        shadowColor = shadowColor,
        strokePx = strokePx * 1.2f
    )
    drawCircle(color = lineColor, radius = 2.5.dp.toPx(), center = vp)
}

private fun DrawScope.drawTwoThirdsGuide(
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float,
    emphasizedStrokePx: Float,
    subtleDashEffect: PathEffect
) {
    val w = size.width
    val h = size.height

    val upperThirdY = h / 3f
    val lowerThirdY = 2f * h / 3f

    // Emphasized 1/3 : 2/3 division line
    drawShadowedLine(
        start = Offset(0f, upperThirdY),
        end = Offset(w, upperThirdY),
        lineColor = lineColor,
        shadowColor = shadowColor,
        strokePx = emphasizedStrokePx
    )

    // Secondary 2/3 : 1/3 dashed line for alternate horizon framing
    drawShadowedLine(
        start = Offset(0f, lowerThirdY),
        end = Offset(w, lowerThirdY),
        lineColor = lineColor.copy(alpha = lineColor.alpha * 0.65f),
        shadowColor = shadowColor.copy(alpha = shadowColor.alpha * 0.65f),
        strokePx = strokePx,
        pathEffect = subtleDashEffect
    )

    // Subtle vertical thirds reference lines
    val verticalColor = lineColor.copy(alpha = lineColor.alpha * 0.45f)
    val verticalShadow = shadowColor.copy(alpha = shadowColor.alpha * 0.45f)
    listOf(w / 3f, 2f * w / 3f).forEach { x ->
        drawShadowedLine(
            start = Offset(x, 0f),
            end = Offset(x, h),
            lineColor = verticalColor,
            shadowColor = verticalShadow,
            strokePx = strokePx * 0.85f,
            pathEffect = subtleDashEffect
        )
    }
}
