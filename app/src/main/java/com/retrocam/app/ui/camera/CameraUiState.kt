package com.retrocam.app.ui.camera

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import com.retrocam.app.model.AspectRatioOption
import com.retrocam.app.model.CompositionGuide
import com.retrocam.app.model.DateStampConfig
import com.retrocam.app.model.FlashOption
import com.retrocam.app.model.RetroFilter

data class CameraStatusMessage(
    val id: Long,
    val text: String,
    val isError: Boolean = false
)

data class CameraUiState(
    val aspectRatio: AspectRatioOption = AspectRatioOption.DEFAULT,
    val flashOption: FlashOption = FlashOption.DEFAULT,
    val selectedFilter: RetroFilter = RetroFilter.DEFAULT,
    val compositionGuide: CompositionGuide = CompositionGuide.DEFAULT,
    val guideOpacity: Float = CompositionGuide.DEFAULT_OPACITY,
    val dateStamp: DateStampConfig = DateStampConfig(),
    val isCameraReady: Boolean = false,
    val isCapturing: Boolean = false,
    val shutterFlashVisible: Boolean = false,
    val lastSavedPhotoUri: Uri? = null,
    val lastSavedThumbnail: ImageBitmap? = null,
    val captureCount: Int = 0,
    val statusMessage: CameraStatusMessage? = null
)
