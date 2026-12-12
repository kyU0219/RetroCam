package com.retrocam.app.ui.gallery

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.retrocam.app.R
import com.retrocam.app.imaging.GalleryPhotoLoader
import com.retrocam.app.imaging.ImageProcessingPipeline
import com.retrocam.app.imaging.MediaStoreImageSaver
import com.retrocam.app.model.DateStampColor
import com.retrocam.app.model.DateStampConfig
import com.retrocam.app.model.DateStampFormat
import com.retrocam.app.model.GalleryAspectOption
import com.retrocam.app.model.RetroFilter
import com.retrocam.app.ui.camera.CameraStatusMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GalleryEditUiState(
    val sourceUri: Uri? = null,
    val previewBitmap: ImageBitmap? = null,
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0,
    val selectedFilter: RetroFilter = RetroFilter.DEFAULT,
    val aspectOption: GalleryAspectOption = GalleryAspectOption.DEFAULT,
    val dateStamp: DateStampConfig = DateStampConfig(),
    val resolvedDateText: String = DateStampFormat.formatDate(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val statusMessage: CameraStatusMessage? = null
) {
    val previewAspectRatio: Float
        get() = aspectOption.resolveRatioFloat(sourceWidth, sourceHeight)
}

class GalleryEditViewModel(application: Application) : AndroidViewModel(application) {
    private val photoLoader = GalleryPhotoLoader(application.contentResolver)
    private val processingPipeline = ImageProcessingPipeline()
    private val imageSaver = MediaStoreImageSaver(application.contentResolver)

    private val _uiState = MutableStateFlow(GalleryEditUiState())
    val uiState: StateFlow<GalleryEditUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun loadPhoto(
        uri: Uri,
        initialFilter: RetroFilter = _uiState.value.selectedFilter,
        initialDateStamp: DateStampConfig = _uiState.value.dateStamp
    ) {
        if (_uiState.value.sourceUri == uri && _uiState.value.previewBitmap != null) {
            return
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    sourceUri = uri,
                    previewBitmap = null,
                    selectedFilter = initialFilter,
                    aspectOption = GalleryAspectOption.DEFAULT,
                    dateStamp = initialDateStamp,
                    isLoading = true,
                    statusMessage = null
                )
            }
            runCatching {
                photoLoader.loadForPreview(uri)
            }.onSuccess { loaded ->
                _uiState.update {
                    it.copy(
                        previewBitmap = loaded.previewBitmap.asImageBitmap(),
                        sourceWidth = loaded.sourceWidth,
                        sourceHeight = loaded.sourceHeight,
                        resolvedDateText = loaded.resolvedDateText,
                        isLoading = false
                    )
                }
            }.onFailure { throwable ->
                val fallback = getApplication<Application>().getString(R.string.gallery_load_failed)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = CameraStatusMessage(
                            id = System.nanoTime(),
                            text = throwable.localizedMessage?.let { "$fallback ($it)" } ?: fallback,
                            isError = true
                        )
                    )
                }
            }
        }
    }

    fun onFilterSelected(filter: RetroFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun onAspectOptionSelected(option: GalleryAspectOption) {
        _uiState.update { it.copy(aspectOption = option) }
    }

    fun onDateStampToggle(enabled: Boolean) {
        _uiState.update { it.copy(dateStamp = it.dateStamp.copy(enabled = enabled)) }
    }

    fun onDateStampColorSelected(color: DateStampColor) {
        _uiState.update { it.copy(dateStamp = it.dateStamp.copy(color = color)) }
    }

    fun saveEditedPhoto() {
        val state = _uiState.value
        val uri = state.sourceUri ?: return
        if (state.isSaving || state.isLoading || state.previewBitmap == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            var processedBitmap: Bitmap? = null
            try {
                val fullResSource = photoLoader.loadForExport(uri)
                val processed = processingPipeline.processGalleryBitmap(
                    source = fullResSource,
                    cropAspectRatio = state.aspectOption.cameraAspectRatio,
                    filter = state.selectedFilter,
                    dateStamp = state.dateStamp,
                    dateStampText = state.resolvedDateText
                )
                processedBitmap = processed

                imageSaver.saveJpeg(processed).getOrThrow()

                _uiState.update {
                    it.copy(isSaving = false)
                }
            } catch (t: Throwable) {
                val fallback = getApplication<Application>().getString(R.string.gallery_save_failed)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = CameraStatusMessage(
                            id = System.nanoTime(),
                            text = t.localizedMessage?.let { "$fallback ($it)" } ?: fallback,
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
}
