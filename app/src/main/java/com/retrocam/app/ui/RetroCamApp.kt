package com.retrocam.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.retrocam.app.ui.camera.CameraScreen
import com.retrocam.app.ui.camera.CameraViewModel
import com.retrocam.app.ui.gallery.GalleryEditScreen

@Composable
fun RetroCamApp(
    cameraViewModel: CameraViewModel = viewModel()
) {
    val cameraUiState by cameraViewModel.uiState.collectAsStateWithLifecycle()
    var editingUriString by rememberSaveable { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri: Uri? ->
        if (selectedUri != null) {
            editingUriString = selectedUri.toString()
        }
    }

    val openPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val editingUri = editingUriString?.let(Uri::parse)
    if (editingUri != null) {
        GalleryEditScreen(
            photoUri = editingUri,
            initialFilter = cameraUiState.selectedFilter,
            initialDateStamp = cameraUiState.dateStamp,
            onPickAnotherPhoto = openPhotoPicker,
            onBack = { editingUriString = null }
        )
    } else {
        CameraScreen(
            viewModel = cameraViewModel,
            onOpenGalleryPicker = openPhotoPicker
        )
    }
}
