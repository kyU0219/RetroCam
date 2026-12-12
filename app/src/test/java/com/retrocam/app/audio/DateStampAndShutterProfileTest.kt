package com.retrocam.app.audio

import com.retrocam.app.imaging.SevenSegmentDateGeometry
import com.retrocam.app.model.DateStampColor
import com.retrocam.app.model.DateStampFormat
import com.retrocam.app.model.RetroFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class DateStampAndShutterProfileTest {

    @Test
    fun dateStampFormat_formatsYyyySlashMmSlashDd() {
        val formatted = DateStampFormat.formatDate(LocalDate.of(2026, 12, 11))
        assertEquals("2026/12/11", formatted)
    }

    @Test
    fun dateStampFormat_formatsZeroPaddedMonthAndDay() {
        val formatted = DateStampFormat.formatDate(LocalDate.of(2026, 1, 5))
        assertEquals("2026/01/05", formatted)
    }

    @Test
    fun dateStampFormat_formatsTimestampInSpecifiedZone() {
        val epochMillis = LocalDate.of(2026, 12, 11)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        assertEquals("2026/12/11", DateStampFormat.formatTimestamp(epochMillis, ZoneOffset.UTC))
    }

    @Test
    fun dateStampColors_containOrangeWhiteYellow() {
        assertEquals(
            listOf(DateStampColor.ORANGE, DateStampColor.WHITE, DateStampColor.YELLOW),
            DateStampColor.entries
        )
        assertEquals(
            listOf("オレンジ", "白", "黄"),
            DateStampColor.entries.map { it.displayName }
        )
    }

    @Test
    fun shutterSoundProfile_mapsEveryFilterPerSpecification() {
        assertEquals(ShutterSoundProfile.FILM, ShutterSoundProfile.fromFilter(RetroFilter.FILM))
        assertEquals(ShutterSoundProfile.FILM, ShutterSoundProfile.fromFilter(RetroFilter.DISPOSABLE))
        assertEquals(ShutterSoundProfile.GARAKEI, ShutterSoundProfile.fromFilter(RetroFilter.GARAKEI))
        assertEquals(ShutterSoundProfile.STANDARD, ShutterSoundProfile.fromFilter(RetroFilter.NONE))
        assertEquals(ShutterSoundProfile.STANDARD, ShutterSoundProfile.fromFilter(RetroFilter.RETRO_WARM))
        assertEquals(ShutterSoundProfile.STANDARD, ShutterSoundProfile.fromFilter(RetroFilter.TOY_CAMERA))
    }

    @Test
    fun shutterSoundProfiles_haveDistinctRawResources() {
        val distinctIds = ShutterSoundProfile.entries.map { it.rawResId }.toSet()
        assertEquals(ShutterSoundProfile.entries.size, distinctIds.size)
    }

    @Test
    fun sevenSegmentGeometry_buildsExpectedSegmentCountsForAllDigitsAndSlash() {
        // Expected active segments per digit: 0->6, 1->2, 2->5, 3->5, 4->4, 5->5, 6->6, 7->3, 8->7, 9->6
        val expectedCounts = mapOf(
            '0' to 6, '1' to 2, '2' to 5, '3' to 5, '4' to 4,
            '5' to 5, '6' to 6, '7' to 3, '8' to 7, '9' to 6, '/' to 1
        )
        expectedCounts.forEach { (ch, count) ->
            val polygons = SevenSegmentDateGeometry.buildPolygons(
                text = ch.toString(),
                left = 0f,
                top = 0f,
                digitHeight = 40f
            )
            assertEquals("Unexpected polygon count for '$ch'", count, polygons.size)
        }
    }

    @Test
    fun sevenSegmentGeometry_fullDateFitsMeasuredBounds() {
        val text = "2026/12/11"
        val digitHeight = 48f
        val width = SevenSegmentDateGeometry.measureWidth(text, digitHeight)
        assertTrue(width > digitHeight * 4f)

        val polygons = SevenSegmentDateGeometry.buildPolygons(
            text = text,
            left = 10f,
            top = 20f,
            digitHeight = digitHeight
        )
        // 2(5)+0(6)+2(5)+6(6)+/(1)+1(2)+2(5)+/(1)+1(2)+1(2) = 35 polygons
        assertEquals(35, polygons.size)
        polygons.flatMap { it.points }.forEach { pt ->
            assertTrue("x out of bounds: ${pt.x}", pt.x >= 9.9f && pt.x <= 10f + width + 0.1f)
            assertTrue("y out of bounds: ${pt.y}", pt.y >= 19.9f && pt.y <= 20f + digitHeight + 0.1f)
        }
    }
}
