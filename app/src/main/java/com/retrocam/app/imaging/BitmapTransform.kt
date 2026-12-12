package com.retrocam.app.imaging

import android.graphics.Bitmap
import android.graphics.Matrix
import com.retrocam.app.model.AspectRatioOption
import kotlin.math.max
import kotlin.math.roundToInt

data class CropBounds(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

object BitmapTransform {
    const val DEFAULT_MAX_LONG_EDGE: Int = 4096

    fun computeCenterCropBounds(
        sourceWidth: Int,
        sourceHeight: Int,
        targetWidthRatio: Int,
        targetHeightRatio: Int
    ): CropBounds {
        require(sourceWidth > 0 && sourceHeight > 0) {
            "Source dimensions must be positive: ${sourceWidth}x${sourceHeight}"
        }
        require(targetWidthRatio > 0 && targetHeightRatio > 0) {
            "Target ratio must be positive: $targetWidthRatio:$targetHeightRatio"
        }

        val sourceAspect = sourceWidth.toDouble() / sourceHeight.toDouble()
        val targetAspect = targetWidthRatio.toDouble() / targetHeightRatio.toDouble()

        val cropWidth: Int
        val cropHeight: Int
        if (sourceAspect > targetAspect) {
            cropHeight = sourceHeight
            cropWidth = (sourceHeight * targetAspect).roundToInt().coerceIn(1, sourceWidth)
        } else {
            cropWidth = sourceWidth
            cropHeight = (sourceWidth / targetAspect).roundToInt().coerceIn(1, sourceHeight)
        }

        val left = ((sourceWidth - cropWidth) / 2).coerceAtLeast(0)
        val top = ((sourceHeight - cropHeight) / 2).coerceAtLeast(0)

        return CropBounds(
            left = left,
            top = top,
            width = cropWidth,
            height = cropHeight
        )
    }

    fun computeScaledSize(
        width: Int,
        height: Int,
        maxLongEdge: Int = DEFAULT_MAX_LONG_EDGE
    ): Pair<Int, Int> {
        require(width > 0 && height > 0) { "Dimensions must be positive: ${width}x${height}" }
        require(maxLongEdge > 0) { "maxLongEdge must be positive: $maxLongEdge" }

        val longEdge = max(width, height)
        if (longEdge <= maxLongEdge) {
            return width to height
        }

        val scale = maxLongEdge.toDouble() / longEdge.toDouble()
        val targetW = (width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (height * scale).roundToInt().coerceAtLeast(1)
        return targetW to targetH
    }

    fun rotateBitmap(source: Bitmap, rotationDegrees: Int): Bitmap {
        val normalized = ((rotationDegrees % 360) + 360) % 360
        if (normalized == 0) return source

        val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    fun cropToAspectRatio(source: Bitmap, aspectRatio: AspectRatioOption): Bitmap {
        val bounds = computeCenterCropBounds(
            sourceWidth = source.width,
            sourceHeight = source.height,
            targetWidthRatio = aspectRatio.widthRatio,
            targetHeightRatio = aspectRatio.heightRatio
        )
        if (
            bounds.left == 0 &&
            bounds.top == 0 &&
            bounds.width == source.width &&
            bounds.height == source.height
        ) {
            return source
        }
        return Bitmap.createBitmap(source, bounds.left, bounds.top, bounds.width, bounds.height)
    }

    fun limitMaxDimension(
        source: Bitmap,
        maxLongEdge: Int = DEFAULT_MAX_LONG_EDGE
    ): Bitmap {
        val (targetW, targetH) = computeScaledSize(source.width, source.height, maxLongEdge)
        if (targetW == source.width && targetH == source.height) {
            return source
        }
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
