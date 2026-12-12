package com.retrocam.app.ui.camera

import android.content.Context
import android.util.Rational
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import com.retrocam.app.model.AspectRatioOption
import com.retrocam.app.model.CameraZoomState
import com.retrocam.app.model.FlashOption
import com.retrocam.app.model.ZoomLogic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CapturedFrame(
    val jpegBytes: ByteArray,
    val rotationDegrees: Int
)

class CameraController(
    private val appContext: Context
) {
    private val captureExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val _zoomState = MutableStateFlow(CameraZoomState())
    val zoomState: StateFlow<CameraZoomState> = _zoomState.asStateFlow()

    private val _hasFlashUnit = MutableStateFlow(false)
    val hasFlashUnit: StateFlow<Boolean> = _hasFlashUnit.asStateFlow()

    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private var boundCamera: Camera? = null
    private var observedZoomLiveData: LiveData<ZoomState>? = null
    private var observedZoomObserver: Observer<ZoomState>? = null
    private var desiredZoomRatio: Float = 1f
    private var isPinching: Boolean = false
    private var pinchBaseRatio: Float = 1f

    suspend fun bindToLifecycle(
        lifecycleOwner: LifecycleOwner,
        aspectRatio: AspectRatioOption,
        flashOption: FlashOption
    ) {
        val provider = cameraProvider ?: ProcessCameraProvider.awaitInstance(appContext).also {
            cameraProvider = it
        }

        clearZoomObserver()

        val preview = Preview.Builder()
            .setTargetRotation(Surface.ROTATION_0)
            .build()
            .apply {
                setSurfaceProvider { request ->
                    _surfaceRequest.value = request
                }
            }

        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(Surface.ROTATION_0)
            .setFlashMode(flashOption.cameraXFlashMode)
            .build()

        val viewPort = ViewPort.Builder(
            Rational(aspectRatio.widthRatio, aspectRatio.heightRatio),
            Surface.ROTATION_0
        )
            .setScaleType(ViewPort.FILL_CENTER)
            .build()

        val useCaseGroup = UseCaseGroup.Builder()
            .addUseCase(preview)
            .addUseCase(capture)
            .setViewPort(viewPort)
            .build()

        provider.unbindAll()
        val camera = provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            useCaseGroup
        )
        boundCamera = camera
        imageCapture = capture
        _hasFlashUnit.value = camera.cameraInfo.hasFlashUnit()

        val zoomLiveData = camera.cameraInfo.zoomState
        val observer = Observer<ZoomState> { state ->
            if (!isPinching) {
                desiredZoomRatio = state.zoomRatio
                _zoomState.value = CameraZoomState(
                    currentRatio = state.zoomRatio,
                    minRatio = state.minZoomRatio,
                    maxRatio = state.maxZoomRatio
                )
            } else {
                _zoomState.value = _zoomState.value.copy(
                    minRatio = state.minZoomRatio,
                    maxRatio = state.maxZoomRatio
                )
            }
        }
        zoomLiveData.observe(lifecycleOwner, observer)
        observedZoomLiveData = zoomLiveData
        observedZoomObserver = observer

        // Restore previously selected zoom ratio after rebind (e.g., aspect ratio change)
        zoomLiveData.value?.let { currentZoom ->
            val clamped = ZoomLogic.clampRatio(
                target = desiredZoomRatio,
                minRatio = currentZoom.minZoomRatio,
                maxRatio = currentZoom.maxZoomRatio
            )
            if (clamped != currentZoom.zoomRatio) {
                camera.cameraControl.setZoomRatio(clamped)
            }
        }
    }

    fun setFlashOption(flashOption: FlashOption) {
        imageCapture?.flashMode = flashOption.cameraXFlashMode
    }

    fun setZoomRatio(targetRatio: Float) {
        val camera = boundCamera ?: return
        val current = _zoomState.value
        val clamped = ZoomLogic.clampRatio(targetRatio, current.minRatio, current.maxRatio)
        desiredZoomRatio = clamped
        _zoomState.value = current.copy(currentRatio = clamped)
        camera.cameraControl.setZoomRatio(clamped)
    }

    fun beginPinchZoom() {
        isPinching = true
        pinchBaseRatio = desiredZoomRatio
    }

    fun updatePinchZoom(cumulativeScale: Float) {
        val camera = boundCamera ?: return
        val current = _zoomState.value
        val next = ZoomLogic.applyPinchScale(
            baseRatio = pinchBaseRatio,
            scaleFactor = cumulativeScale,
            minRatio = current.minRatio,
            maxRatio = current.maxRatio
        )
        desiredZoomRatio = next
        _zoomState.value = current.copy(currentRatio = next)
        camera.cameraControl.setZoomRatio(next)
    }

    fun endPinchZoom() {
        isPinching = false
    }

    fun focusAt(x: Float, y: Float, viewWidth: Float, viewHeight: Float) {
        val camera = boundCamera ?: return
        if (viewWidth <= 0f || viewHeight <= 0f) return
        val factory = SurfaceOrientedMeteringPointFactory(viewWidth, viewHeight)
        val meteringPoint = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(meteringPoint)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        camera.cameraControl.startFocusAndMetering(action)
    }

    suspend fun capturePhoto(): CapturedFrame {
        val capture = imageCapture ?: error("Camera is not ready for capture")
        return suspendCancellableCoroutine { continuation ->
            capture.takePicture(
                captureExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        try {
                            val buffer = image.planes[0].buffer
                            buffer.rewind()
                            val bytes = ByteArray(buffer.remaining())
                            buffer.get(bytes)
                            val rotation = image.imageInfo.rotationDegrees
                            if (continuation.isActive) {
                                continuation.resume(
                                    CapturedFrame(
                                        jpegBytes = bytes,
                                        rotationDegrees = rotation
                                    )
                                )
                            }
                        } catch (t: Throwable) {
                            if (continuation.isActive) {
                                continuation.resumeWithException(t)
                            }
                        } finally {
                            image.close()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(exception)
                        }
                    }
                }
            )
        }
    }

    private fun clearZoomObserver() {
        val liveData = observedZoomLiveData
        val observer = observedZoomObserver
        if (liveData != null && observer != null) {
            liveData.removeObserver(observer)
        }
        observedZoomLiveData = null
        observedZoomObserver = null
    }

    fun release() {
        clearZoomObserver()
        cameraProvider?.unbindAll()
        boundCamera = null
        imageCapture = null
        _surfaceRequest.value = null
        captureExecutor.shutdown()
    }
}
