package com.retrocam.app.ui.camera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.retrocam.app.R
import com.retrocam.app.imaging.RetroFilterShaders
import com.retrocam.app.ui.theme.GlassOverlay
import com.retrocam.app.ui.theme.ObsidianBackground
import kotlinx.coroutines.delay

@Composable
fun CameraScreen(
    viewModel: CameraViewModel = viewModel(),
    onOpenGalleryPicker: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasRequestedPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        hasRequestedPermission = true
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !hasRequestedPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        CameraPermissionGate(
            showSettingsAction = hasRequestedPermission,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                context.startActivity(intent)
            }
        )
        return
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cameraController = remember(context) { CameraController(context.applicationContext) }
    val surfaceRequest by cameraController.surfaceRequest.collectAsStateWithLifecycle()
    val zoomState by cameraController.zoomState.collectAsStateWithLifecycle()
    val hasFlashUnit by cameraController.hasFlashUnit.collectAsStateWithLifecycle()
    var activeTopPanel by remember { mutableStateOf(TopControlPanel.NONE) }

    DisposableEffect(cameraController) {
        onDispose { cameraController.release() }
    }

    LaunchedEffect(lifecycleOwner, uiState.aspectRatio) {
        runCatching {
            cameraController.bindToLifecycle(
                lifecycleOwner = lifecycleOwner,
                aspectRatio = uiState.aspectRatio,
                flashOption = uiState.flashOption
            )
        }.onSuccess {
            viewModel.onCameraReady(true)
        }.onFailure { throwable ->
            val fallback = context.getString(R.string.camera_init_failed)
            viewModel.onCameraError(
                throwable.localizedMessage?.let { "$fallback ($it)" } ?: fallback
            )
        }
    }

    LaunchedEffect(uiState.flashOption) {
        cameraController.setFlashOption(uiState.flashOption)
    }

    LaunchedEffect(uiState.statusMessage?.id) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        delay(2200L)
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
            CameraTopControls(
                aspectRatio = uiState.aspectRatio,
                flashOption = uiState.flashOption,
                hasFlashUnit = hasFlashUnit,
                compositionGuide = uiState.compositionGuide,
                guideOpacity = uiState.guideOpacity,
                dateStamp = uiState.dateStamp,
                activePanel = activeTopPanel,
                onTogglePanel = { panel ->
                    activeTopPanel = if (activeTopPanel == panel) TopControlPanel.NONE else panel
                },
                onAspectRatioSelected = { option ->
                    activeTopPanel = TopControlPanel.NONE
                    viewModel.onAspectRatioSelected(option)
                },
                onFlashClick = viewModel::onFlashCycle,
                onCompositionGuideSelected = viewModel::onCompositionGuideSelected,
                onGuideOpacityChanged = viewModel::onGuideOpacityChanged,
                onDateStampToggle = viewModel::onDateStampToggle,
                onDateStampColorSelected = viewModel::onDateStampColorSelected
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                var viewfinderSize by remember { mutableStateOf(IntSize.Zero) }
                var focusIndicator by remember { mutableStateOf<Pair<Long, Offset>?>(null) }

                LaunchedEffect(focusIndicator?.first) {
                    val activeId = focusIndicator?.first ?: return@LaunchedEffect
                    delay(850L)
                    if (focusIndicator?.first == activeId) {
                        focusIndicator = null
                    }
                }

                val animatedAspectRatio by animateFloatAsState(
                    targetValue = uiState.aspectRatio.ratioFloat,
                    animationSpec = tween(durationMillis = 180),
                    label = "viewfinderAspectRatio"
                )
                val filterRenderEffect = remember(uiState.selectedFilter, viewfinderSize) {
                    RetroFilterShaders.createComposeRenderEffect(
                        filter = uiState.selectedFilter,
                        width = viewfinderSize.width,
                        height = viewfinderSize.height
                    )
                }

                Box(
                    modifier = Modifier
                        .aspectRatio(animatedAspectRatio)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .clipToBounds()
                        .onSizeChanged { viewfinderSize = it }
                        .pointerInput(cameraController) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var pinching = false
                                var cumulativeZoom = 1f
                                do {
                                    val event = awaitPointerEvent()
                                    val activePointers = event.changes.count { it.pressed }
                                    if (activePointers >= 2) {
                                        if (!pinching) {
                                            pinching = true
                                            cumulativeZoom = 1f
                                            cameraController.beginPinchZoom()
                                        }
                                        val zoomStep = event.calculateZoom()
                                        if (zoomStep != 1f && zoomStep.isFinite()) {
                                            cumulativeZoom *= zoomStep
                                            cameraController.updatePinchZoom(cumulativeZoom)
                                        }
                                        event.changes.forEach { change ->
                                            if (change.pressed) change.consume()
                                        }
                                    } else if (pinching) {
                                        pinching = false
                                        cameraController.endPinchZoom()
                                    }
                                } while (event.changes.any { it.pressed })
                                if (pinching) {
                                    cameraController.endPinchZoom()
                                }
                            }
                        }
                        .pointerInput(cameraController) {
                            detectTapGestures { offset ->
                                activeTopPanel = TopControlPanel.NONE
                                focusIndicator = System.nanoTime() to offset
                                cameraController.focusAt(
                                    x = offset.x,
                                    y = offset.y,
                                    viewWidth = size.width.toFloat(),
                                    viewHeight = size.height.toFloat()
                                )
                            }
                        }
                ) {
                    surfaceRequest?.let { request ->
                        CameraXViewfinder(
                            surfaceRequest = request,
                            implementationMode = ImplementationMode.EMBEDDED,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    renderEffect = filterRenderEffect
                                }
                        )
                    } ?: Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Date stamp preview overlay (matches saved JPEG placement and proportions)
                    DateStampOverlay(
                        config = uiState.dateStamp,
                        containerSize = viewfinderSize,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Preview-only composition guide overlay (excluded from saved photos)
                    CompositionGuideOverlay(
                        guide = uiState.compositionGuide,
                        opacity = uiState.guideOpacity,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Tap-to-focus visual ring
                    focusIndicator?.let { (_, offset) ->
                        val ringSizePx = with(LocalDensity.current) { 56.dp.toPx() }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (offset.x - ringSizePx / 2f).roundToInt(),
                                        y = (offset.y - ringSizePx / 2f).roundToInt()
                                    )
                                }
                                .size(56.dp)
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                )
                        )
                    }

                    // Shutter flash overlay
                    val flashAlpha by animateFloatAsState(
                        targetValue = if (uiState.shutterFlashVisible) 0.85f else 0f,
                        animationSpec = tween(durationMillis = 120),
                        label = "shutterFlashAlpha"
                    )
                    if (flashAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White.copy(alpha = flashAlpha))
                        )
                    }

                    // Floating status feedback banner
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

                    // Zoom preset pills floating at bottom of viewfinder
                    val zoomBottomPadding by animateDpAsState(
                        targetValue = if (uiState.dateStamp.enabled) 42.dp else 12.dp,
                        animationSpec = tween(durationMillis = 160),
                        label = "zoomBottomPadding"
                    )
                    ZoomControls(
                        zoomState = zoomState,
                        onSelectZoomRatio = cameraController::setZoomRatio,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = zoomBottomPadding)
                    )
                }
            }

            FilterSelectorBar(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = viewModel::onFilterSelected,
                modifier = Modifier.padding(top = 8.dp)
            )

            CameraBottomDeck(
                lastSavedThumbnail = uiState.lastSavedThumbnail,
                captureCount = uiState.captureCount,
                isCapturing = uiState.isCapturing,
                isCameraReady = uiState.isCameraReady,
                onOpenGalleryPicker = onOpenGalleryPicker,
                onShutterClick = { viewModel.capturePhoto(cameraController) }
            )
        }
    }
}

@Composable
private fun CameraBottomDeck(
    lastSavedThumbnail: ImageBitmap?,
    captureCount: Int,
    isCapturing: Boolean,
    isCameraReady: Boolean,
    onOpenGalleryPicker: () -> Unit,
    onShutterClick: () -> Unit
) {
    val galleryDescription = stringResource(R.string.gallery_open_description)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 22.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Photo Picker / Gallery edit trigger with latest capture thumbnail
        Box(
            modifier = Modifier
                .size(52.dp)
                .semantics { contentDescription = galleryDescription }
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable(onClick = onOpenGalleryPicker),
            contentAlignment = Alignment.Center
        ) {
            if (lastSavedThumbnail != null) {
                Image(
                    bitmap = lastSavedThumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(GlassOverlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Center: modern tactile shutter button
        ShutterButton(
            enabled = isCameraReady && !isCapturing,
            isCapturing = isCapturing,
            onClick = onShutterClick
        )

        // Right: minimal frame counter badge
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = captureCount.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = if (captureCount > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun ShutterButton(
    enabled: Boolean,
    isCapturing: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val innerScale by animateFloatAsState(
        targetValue = when {
            isCapturing -> 0.84f
            isPressed -> 0.90f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 100),
        label = "shutterScale"
    )
    val description = stringResource(R.string.shutter_content_description)

    Box(
        modifier = Modifier
            .size(78.dp)
            .semantics { contentDescription = description }
            .clip(CircleShape)
            .border(width = 3.dp, color = Color.White, shape = CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(innerScale)
                .clip(CircleShape)
                .background(
                    if (enabled || isCapturing) Color.White else Color.White.copy(alpha = 0.35f)
                )
        )
        if (isCapturing) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
internal fun StatusPill(
    message: CameraStatusMessage
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (message.isError) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.92f)
                } else {
                    GlassOverlay
                }
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.labelMedium,
            color = if (message.isError) {
                MaterialTheme.colorScheme.onError
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CameraPermissionGate(
    showSettingsAction: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ObsidianBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.camera_permission_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.camera_permission_rationale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = stringResource(R.string.camera_permission_grant))
            }

            if (showSettingsAction) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(text = stringResource(R.string.camera_permission_settings))
                }
            }
        }
    }
}
