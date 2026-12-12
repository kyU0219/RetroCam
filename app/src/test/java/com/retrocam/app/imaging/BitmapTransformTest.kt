package com.retrocam.app.imaging

import com.retrocam.app.model.AspectRatioOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BitmapTransformTest {

    @Test
    fun defaultAspectRatio_isPortrait3to4() {
        assertEquals(AspectRatioOption.RATIO_3_4, AspectRatioOption.DEFAULT)
        assertEquals(3, AspectRatioOption.DEFAULT.widthRatio)
        assertEquals(4, AspectRatioOption.DEFAULT.heightRatio)
    }

    @Test
    fun computeCenterCropBounds_exact3to4_returnsFullImage() {
        val bounds = BitmapTransform.computeCenterCropBounds(
            sourceWidth = 3000,
            sourceHeight = 4000,
            targetWidthRatio = 3,
            targetHeightRatio = 4
        )
        assertEquals(CropBounds(left = 0, top = 0, width = 3000, height = 4000), bounds)
    }

    @Test
    fun computeCenterCropBounds_3to4SourceToSquare_cropsVerticallyCentered() {
        val bounds = BitmapTransform.computeCenterCropBounds(
            sourceWidth = 3000,
            sourceHeight = 4000,
            targetWidthRatio = 1,
            targetHeightRatio = 1
        )
        assertEquals(CropBounds(left = 0, top = 500, width = 3000, height = 3000), bounds)
    }

    @Test
    fun computeCenterCropBounds_3to4SourceToPortrait9to16_cropsHorizontallyCentered() {
        val bounds = BitmapTransform.computeCenterCropBounds(
            sourceWidth = 3000,
            sourceHeight = 4000,
            targetWidthRatio = 9,
            targetHeightRatio = 16
        )
        assertEquals(CropBounds(left = 375, top = 0, width = 2250, height = 4000), bounds)
    }

    @Test
    fun computeCenterCropBounds_3to4SourceToLandscape4to3_cropsVerticallyCentered() {
        val bounds = BitmapTransform.computeCenterCropBounds(
            sourceWidth = 3000,
            sourceHeight = 4000,
            targetWidthRatio = 4,
            targetHeightRatio = 3
        )
        assertEquals(CropBounds(left = 0, top = 875, width = 3000, height = 2250), bounds)
    }

    @Test
    fun computeScaledSize_withinLimit_keepsOriginalDimensions() {
        val result = BitmapTransform.computeScaledSize(width = 3000, height = 4000, maxLongEdge = 4096)
        assertEquals(3000 to 4000, result)
    }

    @Test
    fun computeScaledSize_exceedingLimit_scalesProportionally() {
        val result = BitmapTransform.computeScaledSize(width = 6000, height = 8000, maxLongEdge = 4000)
        assertEquals(3000 to 4000, result)
    }

    @Test
    fun createFileName_matchesExpectedJpegPattern() {
        val fileName = MediaStoreImageSaver.createFileName(timestampMillis = 1796972400000L)
        assertTrue(
            "Unexpected filename format: $fileName",
            Regex("""^RetroCam_\d{8}_\d{6}_\d{3}\.jpg$""").matches(fileName)
        )
    }
}
