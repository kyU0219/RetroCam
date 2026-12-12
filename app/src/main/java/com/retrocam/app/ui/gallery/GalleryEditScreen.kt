package com.retrocam.app.ui.gallery

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.retrocam.app.R
import com.retrocam.app.imaging.RetroFilterShaders
import com.retrocam.app.model.DateStampConfig
import com.retrocam.app.model.GalleryAspectOption
import com.retrocam.app.model.RetroFilter
import com.retrocam.app.ui.camera.DateStampControlCard
import com.retrocam.app.ui.camera.DateStampOverlay
import com.retrocam.app.ui.camera.FilterSelectorBar
import com.retrocam.app.ui.camera.StatusPill
import com.retrocam.app.ui.theme.ObsidianBackground
import kotlinx.coroutines.delay

private enum class GalleryTopPanel {
    NONE,
    ASPECT_RATIO,
    DATE_STAMP
}

@Composable
fun GalleryEditScreen(
    photoUri: Uri,
    initialFilter: RetroFilter,
    initialDateStamp: DateStampConfig,
    onPickAnotherPhoto: () -> Unit,
    onBack: () -> Unit,
    viewModel: GalleryEditViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activePanel by remember { mutableStateOf(GalleryTopPanel.NONE) }

    LaunchedEffect(photoUri) {
        viewModel.loadPhoto(
            uri = photoUri,
            initialFilter = initialFilter,
            initialDateStamp = initialDateStamp
        )
    }

    LaunchedEffect(uiState.statusMessage?.id) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        delay(2400L)
        viewModel.clearStatusMessage(msg.id)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ObsidianBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GalleryTopBar(
                aspectOption = uiState.aspectOption,
                dateStamp = uiState.dateStamp,
                datePreviewText = uiState.resolvedDateText,
                activePanel = activePanel,
                onBack = onBack,
                onPickAnotherPhoto = onPickAnotherPhoto,
                onTogglePanel = { target ->
                    activePanel = if (activePanel == target) GalleryTopPanel.NONE else target
                },
                onAspectOptionSelected = { option ->
                    activePanel = GalleryTopPanel.NONE
                    viewModel.onAspectOptionSelected(option)
                },
                onDateStampToggle = viewModel::onDateStampToggle,
                onDateStampColorSelected = viewModel::onDateStampColorSelected
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                var previewSize by remember { mutableStateOf(IntSize.Zero) }
                val animatedAspect by animateFloatAsState(
                    targetValue = uiState.previewAspectRatio.coerceIn(0.35f, 2.8f),
                    animationSpec = tween(durationMillis = 180),
                    label = "galleryPreviewAspect"
                )
                val filterRenderEffect = remember(uiState.selectedFilter, previewSize) {
                    RetroFilterShaders.createComposeRenderEffect(
                        filter = uiState.selectedFilter,
                        width = previewSize.width,
                        height = previewSize.height
                    )
                }

                Box(
                    modifier = Modifier
                        .aspectRatio(animatedAspect)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .clipToBounds()
                        .onSizeChanged { previewSize = it }
                ) {
                    val bitmap = uiState.previewBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    renderEffect = filterRenderEffect
                                }
                        )

                        DateStampOverlay(
                            config = uiState.dateStamp,
                            containerSize = previewSize,
                            dateText = uiState.resolvedDateText,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(30.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.statusMessage != null,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(260)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp, start = 16.dp, end = 16.dp)
                    ) {
                        uiState.statusMessage?.let { message ->
                            StatusPill(message = message)
                        }
                    }
                }
            }

            FilterSelectorBar(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = viewModel::onFilterSelected,
                modifier = Modifier.padding(top = 8.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Button(
                    onClick = viewModel::saveEditedPhoto,
                    enabled = !uiState.isLoading && !uiState.isSaving && uiState.previewBitmap != null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.gallery_saving_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.gallery_save_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryTopBar(
    aspectOption: GalleryAspectOption,
    dateStamp: DateStampConfig,
    datePreviewText: String,
    activePanel: GalleryTopPanel,
    onBack: () -> Unit,
    onPickAnotherPhoto: () -> Unit,
    onTogglePanel: (GalleryTopPanel) -> Unit,
    onAspectOptionSelected: (GalleryAspectOption) -> Unit,
    onDateStampToggle: (Boolean) -> Unit,
    onDateStampColorSelected: (com.retrocam.app.model.DateStampColor) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GalleryIconPill(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    description = stringResource(R.string.gallery_back_description),
                    isActive = false,
                    onClick = onBack
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.gallery_edit_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GalleryIconPill(
                    icon = Icons.Rounded.PhotoLibrary,
                    description = stringResource(R.string.gallery_pick_another),
                    isActive = false,
                    onClick = onPickAnotherPhoto
                )
                GalleryIconPill(
                    icon = Icons.Rounded.DateRange,
                    description = stringResource(R.string.date_stamp_control_description),
                    isActive = activePanel == GalleryTopPanel.DATE_STAMP || dateStamp.enabled,
                    onClick = { onTogglePanel(GalleryTopPanel.DATE_STAMP) }
                )

                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (activePanel == GalleryTopPanel.ASPECT_RATIO) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (activePanel == GalleryTopPanel.ASPECT_RATIO) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onTogglePanel(GalleryTopPanel.ASPECT_RATIO) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AspectRatio,
                        contentDescription = null,
                        tint = if (activePanel == GalleryTopPanel.ASPECT_RATIO) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = aspectOption.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (activePanel == GalleryTopPanel.ASPECT_RATIO) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = activePanel == GalleryTopPanel.ASPECT_RATIO,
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
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GalleryAspectOption.entries.forEach { option ->
                    val isSelected = option == aspectOption
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        animationSpec = tween(140),
                        label = "galleryAspectBg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        animationSpec = tween(140),
                        label = "galleryAspectText"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .semantics { selected = isSelected }
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .clickable { onAspectOptionSelected(option) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activePanel == GalleryTopPanel.DATE_STAMP,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
        ) {
            DateStampControlCard(
                config = dateStamp,
                datePreviewText = datePreviewText,
                onToggle = onDateStampToggle,
                onColorSelected = onDateStampColorSelected,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun GalleryIconPill(
    icon: ImageVector,
    description: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .semantics { contentDescription = description }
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
            .clickable(onClick = onClick),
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
