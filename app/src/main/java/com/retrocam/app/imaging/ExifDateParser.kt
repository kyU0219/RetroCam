package com.retrocam.app.imaging

import com.retrocam.app.model.DateStampFormat
import java.time.LocalDate

/**
 * Pure EXIF date parser for Gallery Edit mode.
 * Extracts "YYYY:MM:DD ..." EXIF timestamps into RetroCam's "yyyy/MM/dd" stamp format,
 * falling back cleanly when EXIF metadata is absent or malformed.
 */
object ExifDateParser {
    private val EXIF_DATE_REGEX = Regex("""^\s*(\d{4})[:\-/](\d{2})[:\-/](\d{2}).*""")

    fun parseToStampDate(exifDateTime: String?): String? {
        if (exifDateTime.isNullOrBlank()) return null
        val match = EXIF_DATE_REGEX.matchEntire(exifDateTime) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null

        return runCatching {
            DateStampFormat.formatDate(LocalDate.of(year, month, day))
        }.getOrNull()
    }

    fun resolveStampDate(
        exifDateTimeOriginal: String?,
        exifDateTimeDigitized: String? = null,
        exifDateTime: String? = null,
        fallbackDate: LocalDate = LocalDate.now()
    ): String {
        return parseToStampDate(exifDateTimeOriginal)
            ?: parseToStampDate(exifDateTimeDigitized)
            ?: parseToStampDate(exifDateTime)
            ?: DateStampFormat.formatDate(fallbackDate)
    }
}
