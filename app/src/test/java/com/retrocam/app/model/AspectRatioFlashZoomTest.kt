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
    fun cameraZoomState_fixedLensDeviceIsNotZoomSupported() {
        val state = CameraZoomState(currentRatio = 1f, minRatio = 1f, maxRatio = 1f)
        assertFalse(state.isZoomSupported)
    }

    @Test
    fun zoomLogic_applyPinchScale_preservesContinuousFractionsAndClamps() {
        assertEquals(1.53f, ZoomLogic.applyPinchScale(1.0f, 1.53f, 0.6f, 8.0f), 0.0001f)
        assertEquals(4.0f, ZoomLogic.applyPinchScale(2.5f, 2.0f, 1.0f, 4.0f), 0.001f)
        assertEquals(0.6f, ZoomLogic.applyPinchScale(1.0f, 0.4f, 0.6f, 8.0f), 0.001f)
        assertEquals(2.0f, ZoomLogic.applyPinchScale(2.0f, Float.NaN, 1.0f, 4.0f), 0.001f)
    }

    @Test
    fun zoomLogic_sliderLogMapping_roundTripsContinuously() {
        val min = 0.6f
        val max = 8.0f
        listOf(0.6f, 1.0f, 1.5f, 2.7f, 5.2f, 8.0f).forEach { ratio ->
            val frac = ZoomLogic.ratioToSliderFraction(ratio, min, max)
            val restored = ZoomLogic.sliderFractionToRatio(frac, min, max)
            assertEquals("Round-trip failed for $ratio", ratio, restored, 0.001f)
        }
    }

    @Test
    fun zoomLogic_formatZoomLabel_alwaysShowsOneDecimalPlace() {
        assertEquals("0.6x", ZoomLogic.formatZoomLabel(0.6f))
        assertEquals("1.0x", ZoomLogic.formatZoomLabel(1.0f))
        assertEquals("1.5x", ZoomLogic.formatZoomLabel(1.52f))
        assertEquals("2.0x", ZoomLogic.formatZoomLabel(2.01f))
        assertEquals("3.4x", ZoomLogic.formatZoomLabel(3.38f))
    }
}
