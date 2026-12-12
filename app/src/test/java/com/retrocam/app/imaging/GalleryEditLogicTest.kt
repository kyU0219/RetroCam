package com.retrocam.app.imaging

import com.retrocam.app.model.AspectRatioOption
import com.retrocam.app.model.GalleryAspectOption
import com.retrocam.app.ui.gallery.GalleryEditUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class GalleryEditLogicTest {

    @Test
    fun exifDateParser_parsesStandardExifDateTime() {
        assertEquals("2025/08/14", ExifDateParser.parseToStampDate("2025:08:14 15:23:10"))
        assertEquals("2026/12/11", ExifDateParser.parseToStampDate("2026-12-11T09:30:00"))
    }

    @Test
    fun exifDateParser_rejectsInvalidOrBlankDates() {
        assertNull(ExifDateParser.parseToStampDate(null))
        assertNull(ExifDateParser.parseToStampDate("   "))
        assertNull(ExifDateParser.parseToStampDate("not-a-date"))
        assertNull(ExifDateParser.parseToStampDate("2025:02:30 12:00:00"))
    }

    @Test
    fun exifDateParser_resolveStampDate_usesPriorityAndFallback() {
        val fallback = LocalDate.of(2026, 12, 12)
        assertEquals(
            "2024/05/01",
            ExifDateParser.resolveStampDate(
                exifDateTimeOriginal = "2024:05:01 10:00:00",
                exifDateTimeDigitized = "2024:05:02 10:00:00",
                exifDateTime = "2024:05:03 10:00:00",
                fallbackDate = fallback
            )
        )
        assertEquals(
            "2024/05/02",
            ExifDateParser.resolveStampDate(
                exifDateTimeOriginal = null,
                exifDateTimeDigitized = "2024:05:02 10:00:00",
                exifDateTime = "2024:05:03 10:00:00",
                fallbackDate = fallback
            )
        )
        assertEquals(
            "2026/12/12",
            ExifDateParser.resolveStampDate(
                exifDateTimeOriginal = null,
                exifDateTimeDigitized = null,
                exifDateTime = null,
                fallbackDate = fallback
            )
        )
    }

    @Test
    fun galleryAspectOption_resolvesOriginalAndFixedRatios() {
        assertEquals(
            1.5f,
            GalleryAspectOption.ORIGINAL.resolveRatioFloat(sourceWidth = 3000, sourceHeight = 2000),
            0.0001f
        )
        assertEquals(
            AspectRatioOption.DEFAULT.ratioFloat,
            GalleryAspectOption.ORIGINAL.resolveRatioFloat(sourceWidth = 0, sourceHeight = 0),
            0.0001f
        )
        assertEquals(
            0.75f,
            GalleryAspectOption.RATIO_3_4.resolveRatioFloat(sourceWidth = 3000, sourceHeight = 2000),
            0.0001f
        )
        assertEquals(
            1.0f,
            GalleryAspectOption.RATIO_1_1.resolveRatioFloat(sourceWidth = 3000, sourceHeight = 2000),
            0.0001f
        )
        assertEquals(
            9f / 16f,
            GalleryAspectOption.RATIO_9_16.resolveRatioFloat(sourceWidth = 3000, sourceHeight = 2000),
            0.0001f
        )
        assertEquals(
            4f / 3f,
            GalleryAspectOption.RATIO_4_3.resolveRatioFloat(sourceWidth = 2000, sourceHeight = 3000),
            0.0001f
        )
    }

    @Test
    fun galleryEditUiState_previewAspectRatioReflectsSelection() {
        val originalState = GalleryEditUiState(
            sourceWidth = 1600,
            sourceHeight = 1200,
            aspectOption = GalleryAspectOption.ORIGINAL
        )
        assertEquals(4f / 3f, originalState.previewAspectRatio, 0.0001f)

        val squareState = originalState.copy(aspectOption = GalleryAspectOption.RATIO_1_1)
        assertEquals(1.0f, squareState.previewAspectRatio, 0.0001f)
    }
}
