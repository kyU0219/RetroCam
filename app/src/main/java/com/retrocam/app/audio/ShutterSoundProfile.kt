package com.retrocam.app.audio

import androidx.annotation.RawRes
import com.retrocam.app.R
import com.retrocam.app.model.RetroFilter

/**
 * Shutter sound profiles mapped from active RetroFilter.
 * To replace placeholder audio with custom recordings, swap the corresponding
 * `res/raw/shutter_*.wav` (or .ogg/.mp3 with the same base name) files.
 */
enum class ShutterSoundProfile(
    val displayName: String,
    @param:RawRes val rawResId: Int
) {
    STANDARD(
        displayName = "標準",
        rawResId = R.raw.shutter_standard
    ),
    FILM(
        displayName = "フィルムカメラ風",
        rawResId = R.raw.shutter_film
    ),
    GARAKEI(
        displayName = "ガラケー風",
        rawResId = R.raw.shutter_garakei
    );

    companion object {
        fun fromFilter(filter: RetroFilter): ShutterSoundProfile = when (filter) {
            RetroFilter.FILM,
            RetroFilter.DISPOSABLE -> FILM
            RetroFilter.GARAKEI -> GARAKEI
            RetroFilter.NONE,
            RetroFilter.RETRO_WARM,
            RetroFilter.TOY_CAMERA -> STANDARD
        }
    }
}
