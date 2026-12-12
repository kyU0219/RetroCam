package com.retrocam.app.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/**
 * Continuous zoom indicator + slim logarithmic slider.
 * Updates live during 2-finger pinch gestures and supports smooth 1-finger dragging;
 * tapping the numeric badge resets zoom to 1.0x.
 */
@Composable
fun ZoomControls(
    zoomState: CameraZoomState,
    onSelectZoomRatio: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!zoomState.isZoomSupported) return

    val sliderFraction = ZoomLogic.ratioToSliderFraction(
        ratio = zoomState.currentRatio,
        minRatio = zoomState.minRatio,
        maxRatio = zoomState.maxRatio
    )

    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(GlassOverlay)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50)
            )
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable {
                    val resetTarget = ZoomLogic.clampRatio(1f, zoomState.minRatio, zoomState.maxRatio)
                    onSelectZoomRatio(resetTarget)
                }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ZoomLogic.formatZoomLabel(zoomState.currentRatio),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Slider(
            value = sliderFraction,
            onValueChange = { fraction ->
                val targetRatio = ZoomLogic.sliderFractionToRatio(
                    fraction = fraction,
                    minRatio = zoomState.minRatio,
                    maxRatio = zoomState.maxRatio
                )
                onSelectZoomRatio(targetRatio)
            },
            valueRange = 0f..1f,
            modifier = Modifier
                .width(128.dp)
                .height(24.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            )
        )
    }
}
