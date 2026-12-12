package com.retrocam.app.imaging

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.retrocam.app.model.AspectRatioOption
import com.retrocam.app.model.RetroFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CaptureProcessingRequest(
    val jpegBytes: ByteArray,
    val rotationDegrees: Int,
    val aspectRatio: AspectRatioOption,
    val filter: RetroFilter = RetroFilter.NONE
)

class ImageProcessingPipeline(
    private val filterEngine: AgslBitmapFilterEngine = AgslBitmapFilterEngine()
) {
    suspend fun processCameraCapture(request: CaptureProcessingRequest): Bitmap {
        val prepared = withContext(Dispatchers.Default) {
            val decodeOptions = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(
                request.jpegBytes,
                0,
                request.jpegBytes.size,
                decodeOptions
            ) ?: error("Failed to decode captured JPEG image")

            var current = decoded
            try {
                val rotated = BitmapTransform.rotateBitmap(current, request.rotationDegrees)
                if (rotated !== current) {
                    current.recycle()
                    current = rotated
                }

                val cropped = BitmapTransform.cropToAspectRatio(current, request.aspectRatio)
                if (cropped !== current) {
                    current.recycle()
                    current = cropped
                }

                val resized = BitmapTransform.limitMaxDimension(current)
                if (resized !== current) {
                    current.recycle()
                    current = resized
                }

                current
            } catch (t: Throwable) {
                if (!current.isRecycled) {
                    current.recycle()
                }
                throw t
            }
        }

        return applyPostCropEffects(prepared, request.filter)
    }

    suspend fun applyPostCropEffects(
        source: Bitmap,
        filter: RetroFilter
    ): Bitmap {
        var current = source
        try {
            val filtered = filterEngine.applyFilter(current, filter)
            if (filtered !== current) {
                current.recycle()
                current = filtered
            }
            return current
        } catch (t: Throwable) {
            if (!current.isRecycled) {
                current.recycle()
            }
            throw t
        }
    }
}
