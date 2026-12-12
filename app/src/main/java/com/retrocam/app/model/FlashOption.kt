package com.retrocam.app.model

import androidx.camera.core.ImageCapture

enum class FlashOption(
    val displayName: String,
    val cameraXFlashMode: Int
) {
    OFF(
        displayName = "オフ",
        cameraXFlashMode = ImageCapture.FLASH_MODE_OFF
    ),
    ON(
        displayName = "オン",
        cameraXFlashMode = ImageCapture.FLASH_MODE_ON
    ),
    AUTO(
        displayName = "自動",
        cameraXFlashMode = ImageCapture.FLASH_MODE_AUTO
    );

    fun next(): FlashOption = when (this) {
        OFF -> AUTO
        AUTO -> ON
        ON -> OFF
    }

    companion object {
        val DEFAULT: FlashOption = OFF
    }
}
