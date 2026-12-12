package com.retrocam.app.ui.camera

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrocam.app.model.CameraZoomState
import com.retrocam.app.model.ZoomLogic
import com.retrocam.app.ui.theme.GlassOverlay
import kotlin.math.abs

@Composable
fun ZoomControls(
    zoomState: CameraZoomState,
    onSelectZoomRatio: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember(zoomState.minRatio, zoomState.maxRatio) {
        ZoomLogic.buildPresetRatios(zoomState.minRatio, zoomState.maxRatio)
    }
    if (!zoomState.isZoomSupported || presets.size <= 1) return

    val activeIndex = ZoomLogic.findClosestPresetIndex(zoomState.currentRatio, presets)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(GlassOverlay)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEachIndexed { index, presetRatio ->
            val isActive = index == activeIndex
            val displayRatio = if (isActive && abs(zoomState.currentRatio - presetRatio) >= 0.15f) {
                zoomState.currentRatio
            } else {
                presetRatio
            }

            val bgColor by animateColorAsState(
                targetValue = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                },
                animationSpec = tween(140),
                label = "zoomPillBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isActive) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    Color.White.copy(alpha = 0.88f)
                },
                animationSpec = tween(140),
                label = "zoomPillText"
            )

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 36.dp, minHeight = 28.dp)
                    .clip(CircleShape)
                    .background(bgColor)
                    .clickable { onSelectZoomRatio(presetRatio) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ZoomLogic.formatZoomLabel(displayRatio),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp
                    ),
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}
