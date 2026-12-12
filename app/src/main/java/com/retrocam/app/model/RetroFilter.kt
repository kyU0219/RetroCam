package com.retrocam.app.model

import androidx.compose.ui.graphics.Color

enum class RetroFilter(
    val displayName: String,
    val shortName: String,
    val accentColor: Color
) {
    NONE(
        displayName = "なし",
        shortName = "なし",
        accentColor = Color(0xFFB0B0BC)
    ),
    GARAKEI(
        displayName = "ガラケー風",
        shortName = "ガラケー",
        accentColor = Color(0xFF7AD9A8)
    ),
    FILM(
        displayName = "フィルム風",
        shortName = "フィルム",
        accentColor = Color(0xFFD8C29D)
    ),
    RETRO_WARM(
        displayName = "レトロ暖色",
        shortName = "レトロ暖色",
        accentColor = Color(0xFFFF8A3D)
    ),
    TOY_CAMERA(
        displayName = "トイカメラ風",
        shortName = "トイカメラ",
        accentColor = Color(0xFFB97EFF)
    ),
    DISPOSABLE(
        displayName = "写ルンです風",
        shortName = "写ルンです",
        accentColor = Color(0xFF45C4D6)
    );

    companion object {
        val DEFAULT: RetroFilter = NONE
    }
}
