package com.retrocam.app.model

import androidx.compose.ui.graphics.Color
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class DateStampColor(
    val displayName: String,
    val composeColor: Color,
    val argbColor: Int,
    val argbGlowColor: Int
) {
    ORANGE(
        displayName = "オレンジ",
        composeColor = Color(0xFFFF6D00),
        argbColor = 0xFFFF6D00.toInt(),
        argbGlowColor = 0xB89A2E00.toInt()
    ),
    WHITE(
        displayName = "白",
        composeColor = Color(0xFFF7F7F7),
        argbColor = 0xFFF7F7F7.toInt(),
        argbGlowColor = 0xA6000000.toInt()
    ),
    YELLOW(
        displayName = "黄",
        composeColor = Color(0xFFFFD600),
        argbColor = 0xFFFFD600.toInt(),
        argbGlowColor = 0xB88A5A00.toInt()
    );

    companion object {
        val DEFAULT: DateStampColor = ORANGE
    }
}

data class DateStampConfig(
    val enabled: Boolean = false,
    val color: DateStampColor = DateStampColor.DEFAULT
)

object DateStampFormat {
    private val FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")

    /**
     * Shared proportions used by both live preview overlay and saved JPEG burn-in
     * so 7-segment placement and visual size match identically.
     */
    const val DIGIT_HEIGHT_RATIO: Float = 0.032f
    const val RIGHT_MARGIN_RATIO: Float = 0.048f
    const val BOTTOM_MARGIN_RATIO: Float = 0.042f

    fun formatDate(date: LocalDate = LocalDate.now()): String = date.format(FORMATTER)

    fun formatTimestamp(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val date = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()
        return formatDate(date)
    }
}
