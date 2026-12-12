package com.retrocam.app.ui.camera

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrocam.app.R
import com.retrocam.app.model.AspectRatioOption
import com.retrocam.app.model.CompositionGuide
import com.retrocam.app.model.DateStampColor
import com.retrocam.app.model.DateStampConfig
import com.retrocam.app.model.DateStampFormat
import com.retrocam.app.model.FlashOption
import kotlin.math.roundToInt

enum class TopControlPanel {
    NONE,
    ASPECT_RATIO,
    COMPOSITION_GUIDE,
    DATE_STAMP
}

@Composable
fun CameraTopControls(
    aspectRatio: AspectRatioOption,
    flashOption: FlashOption,
    hasFlashUnit: Boolean,
    compositionGuide: CompositionGuide,
    guideOpacity: Float,
    dateStamp: DateStampConfig,
    activePanel: TopControlPanel,
    onTogglePanel: (TopControlPanel) -> Unit,
    onAspectRatioSelected: (AspectRatioOption) -> Unit,
    onFlashClick: () -> Unit,
    onCompositionGuideSelected: (CompositionGuide) -> Unit,
    onGuideOpacityChanged: (Float) -> Unit,
    onDateStampToggle: (Boolean) -> Unit,
    onDateStampColorSelected: (DateStampColor) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RETROCAM",
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 2.0.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopIconPill(
                    icon = when (flashOption) {
                        FlashOption.OFF -> Icons.Rounded.FlashOff
                        FlashOption.ON -> Icons.Rounded.FlashOn
                        FlashOption.AUTO -> Icons.Rounded.FlashAuto
                    },
                    description = stringResource(
                        R.string.flash_control_description,
                        flashOption.displayName
                    ),
                    isActive = hasFlashUnit && flashOption != FlashOption.OFF,
                    enabled = hasFlashUnit,
                    onClick = onFlashClick
                )
                TopIconPill(
                    icon = if (compositionGuide == CompositionGuide.NONE) {
                        Icons.Rounded.GridOff
                    } else {
                        Icons.Rounded.GridOn
                    },
                    description = stringResource(
                        R.string.guide_control_description,
                        compositionGuide.displayName
                    ),
                    isActive = activePanel == TopControlPanel.COMPOSITION_GUIDE ||
                        compositionGuide != CompositionGuide.NONE,
                    enabled = true,
                    onClick = { onTogglePanel(TopControlPanel.COMPOSITION_GUIDE) }
                )
                TopIconPill(
                    icon = Icons.Rounded.DateRange,
                    description = stringResource(R.string.date_stamp_control_description),
                    isActive = activePanel == TopControlPanel.DATE_STAMP || dateStamp.enabled,
                    enabled = true,
                    onClick = { onTogglePanel(TopControlPanel.DATE_STAMP) }
                )
                AspectRatioTriggerPill(
                    aspectRatio = aspectRatio,
                    isExpanded = activePanel == TopControlPanel.ASPECT_RATIO,
                    onClick = { onTogglePanel(TopControlPanel.ASPECT_RATIO) }
                )
            }
        }

        // Expandable Aspect Ratio Picker
        AnimatedVisibility(
            visible = activePanel == TopControlPanel.ASPECT_RATIO,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AspectRatioOption.entries.forEach { option ->
                    val isSelected = option == aspectRatio
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        animationSpec = tween(140),
                        label = "aspectBg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        animationSpec = tween(140),
                        label = "aspectText"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .semantics { selected = isSelected }
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .clickable { onAspectRatioSelected(option) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = textColor
                        )
                    }
                }
            }
        }

        // Expandable Composition Guide Picker + Opacity Slider
        AnimatedVisibility(
            visible = activePanel == TopControlPanel.COMPOSITION_GUIDE,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(vertical = 8.dp)
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = CompositionGuide.entries,
                        key = { it.name }
                    ) { guide ->
                        val isSelected = guide == compositionGuide
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            animationSpec = tween(140),
                            label = "guideChipBg"
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            animationSpec = tween(140),
                            label = "guideChipText"
                        )

                        Box(
                            modifier = Modifier
                                .semantics { selected = isSelected }
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .clickable { onCompositionGuideSelected(guide) }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = guide.shortName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = textColor,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (compositionGuide != CompositionGuide.NONE) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.guide_opacity_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = guideOpacity,
                            onValueChange = onGuideOpacityChanged,
                            valueRange = CompositionGuide.MIN_OPACITY..CompositionGuide.MAX_OPACITY,
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${(guideOpacity * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Expandable Date Stamp Panel
        AnimatedVisibility(
            visible = activePanel == TopControlPanel.DATE_STAMP,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
        ) {
            DateStampControlCard(
                config = dateStamp,
                datePreviewText = DateStampFormat.formatDate(),
                onToggle = onDateStampToggle,
                onColorSelected = onDateStampColorSelected,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
fun DateStampControlCard(
    config: DateStampConfig,
    datePreviewText: String,
    onToggle: (Boolean) -> Unit,
    onColorSelected: (DateStampColor) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.date_stamp_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = datePreviewText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (config.enabled) {
                        config.color.composeColor
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Switch(
                checked = config.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        if (config.enabled) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DateStampColor.entries.forEach { colorOption ->
                    val isSelected = colorOption == config.color
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        animationSpec = tween(140),
                        label = "dateColorBg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            colorOption.composeColor
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(140),
                        label = "dateColorBorder"
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .semantics { selected = isSelected }
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .border(
                                width = 1.5.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onColorSelected(colorOption) }
                            .padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colorOption.composeColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = colorOption.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopIconPill(
    icon: ImageVector,
    description: String,
    isActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .semantics { contentDescription = description }
            .alpha(if (enabled) 1f else 0.38f)
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (isActive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            )
            .border(
                width = 1.dp,
                color = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun AspectRatioTriggerPill(
    aspectRatio: AspectRatioOption,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val description = stringResource(R.string.aspect_ratio_control_description, aspectRatio.label)

    Row(
        modifier = Modifier
            .semantics { contentDescription = description }
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(
                if (isExpanded) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            )
            .border(
                width = 1.dp,
                color = if (isExpanded) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.AspectRatio,
            contentDescription = null,
            tint = if (isExpanded) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = aspectRatio.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isExpanded) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
