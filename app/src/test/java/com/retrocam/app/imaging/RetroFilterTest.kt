package com.retrocam.app.imaging

import com.retrocam.app.model.RetroFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RetroFilterTest {

    @Test
    fun retroFilterEntries_containNoneAndFiveRetroFilters() {
        assertEquals(6, RetroFilter.entries.size)
        assertEquals(
            listOf(
                RetroFilter.NONE,
                RetroFilter.GARAKEI,
                RetroFilter.FILM,
                RetroFilter.RETRO_WARM,
                RetroFilter.TOY_CAMERA,
                RetroFilter.DISPOSABLE
            ),
            RetroFilter.entries
        )
    }

    @Test
    fun shaderSourceFor_none_isNull() {
        assertNull(RetroFilterShaders.shaderSourceFor(RetroFilter.NONE))
    }

    @Test
    fun shaderSourceFor_allFiveRetroFilters_followSharedUniformContract() {
        val activeFilters = RetroFilter.entries.filter { it != RetroFilter.NONE }
        assertEquals(5, activeFilters.size)

        activeFilters.forEach { filter ->
            val source = RetroFilterShaders.shaderSourceFor(filter)
            assertNotNull("Shader missing for $filter", source)
            val src = source!!
            assertTrue("$filter missing contents uniform", src.contains("uniform shader contents;"))
            assertTrue("$filter missing resolution uniform", src.contains("uniform float2 resolution;"))
            assertTrue("$filter missing AGSL main", src.contains("half4 main(float2 fragCoord)"))
            assertTrue("$filter missing contents.eval", src.contains("contents.eval("))
            assertEquals(
                "$filter has unbalanced braces",
                src.count { it == '{' },
                src.count { it == '}' }
            )
            assertEquals(
                "$filter has unbalanced parentheses",
                src.count { it == '(' },
                src.count { it == ')' }
            )
        }
    }

    @Test
    fun garakeiShader_targets640pxLongEdgeGrid() {
        val src = RetroFilterShaders.shaderSourceFor(RetroFilter.GARAKEI)!!
        assertTrue(src.contains("640.0"))
    }

    @Test
    fun retroWarmShader_suppressesSaturationWithin10To20Percent() {
        val src = RetroFilterShaders.shaderSourceFor(RetroFilter.RETRO_WARM)!!
        assertTrue(src.contains("0.85"))
    }
}
