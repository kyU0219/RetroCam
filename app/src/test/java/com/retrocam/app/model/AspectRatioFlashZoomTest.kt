package com.retrocam.app.model

import androidx.camera.core.ImageCapture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AspectRatioFlashZoomTest {

    @Test
    fun flashOption_cyclesOffAutoOnOff() {
        assertEquals(FlashOption.AUTO, FlashOption.OFF.next())
        assertEquals(FlashOption.ON, FlashOption.AUTO.next())
        assertEquals(FlashOption.OFF, FlashOption.ON.next())
    }

    @Test
    fun flashOption_mapsToExpectedCameraXModes() {
        assertEquals(ImageCapture.FLASH_MODE_OFF, FlashOption.OFF.cameraXFlashMode)
        assertEquals(ImageCapture.FLASH_MODE_ON, FlashOption.ON.cameraXFlashMode)
        assertEquals(ImageCapture.FLASH_MODE_AUTO, FlashOption.AUTO.cameraXFlashMode)
    }

    @Test
    fun aspectRatioOptions_matchSpecificationOrderAndOrientation() {
        assertEquals(
            listOf("3:4", "1:1", "9:16", "4:3"),
            AspectRatioOption.entries.map { it.label }
        )
        assertTrue(AspectRatioOption.RATIO_3_4.ratioFloat < 1f)
        assertEquals(1f, AspectRatioOption.RATIO_1_1.ratioFloat, 0.0001f)
        assertTrue(AspectRatioOption.RATIO_9_16.ratioFloat < AspectRatioOption.RATIO_3_4.ratioFloat)
        assertTrue(AspectRatioOption.RATIO_4_3.ratioFloat > 1f)
    }

    @Test
    fun zoomLogic_buildPresetRatios_ultrawideDevice() {
        val presets = ZoomLogic.buildPresetRatios(minRatio = 0.6f, maxRatio = 8.0f)
        assertEquals(listOf(0.6f, 1f, 2f, 3f), presets)
    }

    @Test
    fun zoomLogic_buildPresetRatios_standardDevice() {
        val presets = ZoomLogic.buildPresetRatios(minRatio = 1.0f, maxRatio = 4.0f)
        assertEquals(listOf(1f, 2f, 3f), presets)
    }

    @Test
    fun zoomLogic_buildPresetRatios_fixedLensDevice() {
        val state = CameraZoomState(currentRatio = 1f, minRatio = 1f, maxRatio = 1f)
        assertFalse(state.isZoomSupported)
        assertEquals(listOf(1f), ZoomLogic.buildPresetRatios(1f, 1f))
    }

    @Test
    fun zoomLogic_applyPinchScale_clampsWithinRange() {
        assertEquals(4.0f, ZoomLogic.applyPinchScale(2.5f, 2.0f, 1.0f, 4.0f), 0.001f)
        assertEquals(0.6f, ZoomLogic.applyPinchScale(1.0f, 0.4f, 0.6f, 8.0f), 0.001f)
        assertEquals(2.0f, ZoomLogic.applyPinchScale(2.0f, Float.NaN, 1.0f, 4.0f), 0.001f)
    }

    @Test
    fun zoomLogic_formatZoomLabel_formatsCleanly() {
        assertEquals("0.6x", ZoomLogic.formatZoomLabel(0.6f))
        assertEquals("1x", ZoomLogic.formatZoomLabel(1.0f))
        assertEquals("1.5x", ZoomLogic.formatZoomLabel(1.52f))
        assertEquals("2x", ZoomLogic.formatZoomLabel(2.01f))
        assertEquals("3x", ZoomLogic.formatZoomLabel(3.0f))
    }

    @Test
    fun zoomLogic_findClosestPresetIndex_selectsNearest() {
        val presets = listOf(0.6f, 1f, 2f, 3f)
        assertEquals(0, ZoomLogic.findClosestPresetIndex(0.7f, presets))
        assertEquals(1, ZoomLogic.findClosestPresetIndex(1.2f, presets))
        assertEquals(2, ZoomLogic.findClosestPresetIndex(2.3f, presets))
        assertEquals(3, ZoomLogic.findClosestPresetIndex(5.0f, presets))
    }
}
