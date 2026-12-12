package com.retrocam.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompositionGuideTest {

    @Test
    fun entries_containNoneAndAllSevenGuides() {
        assertEquals(8, CompositionGuide.entries.size)
        assertEquals(
            listOf(
                CompositionGuide.NONE,
                CompositionGuide.RULE_OF_THIRDS,
                CompositionGuide.GOLDEN_RATIO,
                CompositionGuide.SINGLE_POINT,
                CompositionGuide.TWO_POINT,
                CompositionGuide.TRIANGLE,
                CompositionGuide.VANISHING_POINT,
                CompositionGuide.TWO_THIRDS
            ),
            CompositionGuide.entries
        )
    }

    @Test
    fun goldenRatioConstants_match0382And0618() {
        assertEquals(0.382f, CompositionGuide.GOLDEN_LOWER, 0.0001f)
        assertEquals(0.618f, CompositionGuide.GOLDEN_UPPER, 0.0001f)
    }

    @Test
    fun angleLabels_presentForAllActiveGuidesAndNullForNone() {
        assertNull(CompositionGuide.NONE.angleLabel)
        CompositionGuide.entries
            .filter { it != CompositionGuide.NONE }
            .forEach { guide ->
                assertNotNull("Angle label missing for $guide", guide.angleLabel)
                assertFalse("Angle label blank for $guide", guide.angleLabel!!.isBlank())
            }
        assertTrue(CompositionGuide.SINGLE_POINT.angleLabel!!.contains("ハイアングル"))
        assertTrue(CompositionGuide.RULE_OF_THIRDS.angleLabel!!.contains("アイレベル"))
    }

    @Test
    fun clampOpacity_enforcesBoundsAndHandlesNonFiniteValues() {
        assertEquals(CompositionGuide.MIN_OPACITY, CompositionGuide.clampOpacity(0.0f), 0.0001f)
        assertEquals(CompositionGuide.MAX_OPACITY, CompositionGuide.clampOpacity(1.5f), 0.0001f)
        assertEquals(0.5f, CompositionGuide.clampOpacity(0.5f), 0.0001f)
        assertEquals(CompositionGuide.DEFAULT_OPACITY, CompositionGuide.clampOpacity(Float.NaN), 0.0001f)
        assertEquals(
            CompositionGuide.DEFAULT_OPACITY,
            CompositionGuide.clampOpacity(Float.POSITIVE_INFINITY),
            0.0001f
        )
    }
}
