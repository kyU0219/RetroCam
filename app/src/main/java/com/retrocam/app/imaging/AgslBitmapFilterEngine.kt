package com.retrocam.app.imaging

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorSpace
import android.graphics.HardwareRenderer
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.Image
import android.media.ImageReader
import com.retrocam.app.model.RetroFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Executes the exact same AGSL RuntimeShader used in live preview against a Bitmap
 * via offscreen HardwareRenderer + ImageReader, guaranteeing visual parity between
 * live preview and saved JPEGs.
 */
class AgslBitmapFilterEngine {
    private val renderMutex = Mutex()

    suspend fun applyFilter(
        input: Bitmap,
        filter: RetroFilter
    ): Bitmap {
        if (filter == RetroFilter.NONE) return input

        return renderMutex.withLock {
            withContext(Dispatchers.Default) {
                renderOffscreen(input, filter)
            }
        }
    }

    private fun renderOffscreen(input: Bitmap, filter: RetroFilter): Bitmap {
        val width = input.width
        val height = input.height
        val shader = RetroFilterShaders.createRuntimeShader(filter, width, height)
            ?: return input

        val preparedInput = if (input.config == Bitmap.Config.HARDWARE) {
            input.copy(Bitmap.Config.ARGB_8888, false)
                ?: error("Failed to copy hardware bitmap for AGSL processing")
        } else {
            input
        }

        val imageReader = ImageReader.newInstance(
            width,
            height,
            PixelFormat.RGBA_8888,
            1,
            HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT
        )
        val hardwareRenderer = HardwareRenderer()
        val renderNode = RenderNode("RetroCamFilterNode")

        var image: Image? = null
        var hardwareBuffer: HardwareBuffer? = null
        var hwBitmap: Bitmap? = null

        return try {
            hardwareRenderer.setSurface(imageReader.surface)
            renderNode.setPosition(0, 0, width, height)
            hardwareRenderer.setContentRoot(renderNode)

            val inputBitmapShader = BitmapShader(
                preparedInput,
                Shader.TileMode.CLAMP,
                Shader.TileMode.CLAMP
            )
            shader.setInputShader(RetroFilterShaders.UNIFORM_CONTENTS, inputBitmapShader)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.shader = shader
            }

            val canvas = renderNode.beginRecording()
            try {
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            } finally {
                renderNode.endRecording()
            }

            hardwareRenderer.createRenderRequest()
                .setWaitForPresent(true)
                .syncAndDraw()

            image = imageReader.acquireNextImage()
                ?: error("ImageReader returned no image after AGSL render")
            hardwareBuffer = image.hardwareBuffer
                ?: error("Rendered image has no HardwareBuffer")

            val targetColorSpace = preparedInput.colorSpace ?: ColorSpace.get(ColorSpace.Named.SRGB)
            hwBitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, targetColorSpace)
                ?: error("Failed to wrap rendered HardwareBuffer as Bitmap")

            hwBitmap.copy(Bitmap.Config.ARGB_8888, true)
                ?: error("Failed to convert filtered hardware bitmap to ARGB_8888")
        } finally {
            hwBitmap?.let { if (!it.isRecycled) it.recycle() }
            hardwareBuffer?.close()
            image?.close()
            renderNode.discardDisplayList()
            hardwareRenderer.destroy()
            imageReader.close()
            if (preparedInput !== input && !preparedInput.isRecycled) {
                preparedInput.recycle()
            }
        }
    }
}
