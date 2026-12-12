package com.retrocam.app.ui.camera

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.retrocam.app.R
import com.retrocam.app.audio.ShutterSoundPlayer
import com.retrocam.app.audio.SoundPoolShutterPlayer
import com.retrocam.app.imaging.BitmapTransform
import com.retrocam.app.imaging.CaptureProcessingRequest
import com.retrocam.app.imaging.ImageProcessingPipeline
import com.retrocam.app.imaging.MediaStoreImageSaver
import com.retrocam.app.model.AspectRatioOption
import com.retrocam.app.model.CompositionGuide
import com.retrocam.app.model.DateStampColor
import com.retrocam.app.model.DateStampFormat
import com.retrocam.app.model.FlashOption
import com.retrocam.app.model.RetroFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val processingPipeline = ImageProcessingPipeline()
    private val imageSaver = MediaStoreImageSaver(application.contentResolver)
    private val shutterSoundPlayer: ShutterSoundPlayer = SoundPoolShutterPlayer(application)

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun onCameraReady(ready: Boolean) {
        _uiState.update { it.copy(isCameraReady = ready) }
    }

    fun onFilterSelected(filter: RetroFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun onAspectRatioSelected(aspectRatio: AspectRatioOption) {
        _uiState.update { it.copy(aspectRatio = aspectRatio) }
    }

    fun onFlashCycle() {
        _uiState.update { it.copy(flashOption = it.flashOption.next()) }
    }

    fun onCompositionGuideSelected(guide: CompositionGuide) {
        _uiState.update { it.copy(compositionGuide = guide) }
    }

    fun onGuideOpacityChanged(opacity: Float) {
        _uiState.update { it.copy(guideOpacity = CompositionGuide.clampOpacity(opacity)) }
    }

    fun onDateStampToggle(enabled: Boolean) {
        _uiState.update { it.copy(dateStamp = it.dateStamp.copy(enabled = enabled)) }
    }

    fun onDateStampColorSelected(color: DateStampColor) {
        _uiState.update { it.copy(dateStamp = it.dateStamp.copy(color = color)) }
    }

    fun onCameraError(message: String) {
        _uiState.update {
            it.copy(
                isCameraReady = false,
                statusMessage = CameraStatusMessage(
                    id = System.nanoTime(),
                    text = message,
                    isError = true
                )
            )
        }
    }

    fun capturePhoto(controller: CameraController) {
        val currentState = _uiState.value
        if (currentState.isCapturing || !currentState.isCameraReady) return

        viewModelScope.launch {
            shutterSoundPlayer.playForFilter(currentState.selectedFilter)

            _uiState.update {
                it.copy(
                    isCapturing = true,
                    shutterFlashVisible = true
                )
            }

            // Short visual shutter feedback
            launch {
                delay(110L)
                _uiState.update { it.copy(shutterFlashVisible = false) }
            }

            var processedBitmap: Bitmap? = null
            try {
                val frame = controller.capturePhoto()
                val bitmap = processingPipeline.processCameraCapture(
                    CaptureProcessingRequest(
                        jpegBytes = frame.jpegBytes,
                        rotationDegrees = frame.rotationDegrees,
                        aspectRatio = currentState.aspectRatio,
                        filter = currentState.selectedFilter,
                        dateStamp = currentState.dateStamp,
                        dateStampText = DateStampFormat.formatDate()
                    )
                )
                processedBitmap = bitmap

                val savedPhoto = imageSaver.saveJpeg(bitmap).getOrThrow()
                val thumbnail = createThumbnail(bitmap)

                _uiState.update {
                    it.copy(
                        isCapturing = false,
                        lastSavedPhotoUri = savedPhoto.uri,
                        lastSavedThumbnail = thumbnail.asImageBitmap(),
                        captureCount = it.captureCount + 1,
                        statusMessage = CameraStatusMessage(
                            id = System.nanoTime(),
                            text = getApplication<Application>().getString(R.string.capture_saved),
                            isError = false
                        )
                    )
                }
            } catch (t: Throwable) {
                val fallbackMsg = getApplication<Application>().getString(R.string.capture_failed)
                _uiState.update {
                    it.copy(
                        isCapturing = false,
                        shutterFlashVisible = false,
                        statusMessage = CameraStatusMessage(
                            id = System.nanoTime(),
                            text = t.localizedMessage?.let { "$fallbackMsg ($it)" } ?: fallbackMsg,
                            isError = true
                        )
                    )
                }
            } finally {
                processedBitmap?.let { bmp ->
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
        }
    }

    fun clearStatusMessage(messageId: Long) {
        _uiState.update { current ->
            if (current.statusMessage?.id == messageId) {
                current.copy(statusMessage = null)
            } else {
                current
            }
        }
    }

    private suspend fun createThumbnail(source: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val square = BitmapTransform.cropToAspectRatio(source, AspectRatioOption.RATIO_1_1)
        val scaled = BitmapTransform.limitMaxDimension(square, THUMBNAIL_SIZE_PX)
        if (square !== source && square !== scaled && !square.isRecycled) {
            square.recycle()
        }
        if (scaled === source) {
            scaled.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            scaled
        }
    }

    override fun onCleared() {
        super.onCleared()
        shutterSoundPlayer.release()
    }

    companion object {
        private const val THUMBNAIL_SIZE_PX: Int = 160
    }
}
