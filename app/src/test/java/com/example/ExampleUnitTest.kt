package com.example

import com.example.core.FormatUtils
import com.example.domain.model.ToolCatalog
import com.example.services.ProductivityService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun toolCatalog_containsAllToolsAndQuickActions() {
        assertTrue(ToolCatalog.allTools.size >= 35)
        assertEquals(4, ToolCatalog.quickActions.size)
        assertTrue(ToolCatalog.search("compress").isNotEmpty())
        assertTrue(ToolCatalog.search("youtube").isNotEmpty())
    }

    @Test
    fun formatUtils_extractsYouTubeIdsAndFormatsBytes() {
        assertEquals("dQw4w9WgXcQ", FormatUtils.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", FormatUtils.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=12s"))
        assertEquals("dQw4w9WgXcQ", FormatUtils.extractYouTubeVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("1.00 MB", FormatUtils.formatBytes(1024L * 1024L))
        assertEquals("00:01:05,250", FormatUtils.formatSrtTimestamp(65_250L))
    }

    @Test
    fun productivityService_evaluatesMathAndConvertsUnits() {
        assertEquals(14.0, ProductivityService.evaluateExpression("2 + 3 * 4"), 0.0001)
        assertEquals(20.0, ProductivityService.evaluateExpression("(2 + 3) * 4"), 0.0001)
        assertEquals(3.0, ProductivityService.evaluateExpression("sqrt(9)"), 0.0001)

        val tempUnits = ProductivityService.UnitCategory.TEMPERATURE.units
        val f = ProductivityService.convertUnit(
            ProductivityService.UnitCategory.TEMPERATURE,
            100.0,
            tempUnits[0], // C
            tempUnits[1]  // F
        )
        assertEquals(212.0, f, 0.0001)
    }

    @Test
    fun productivityService_generatesPasswordsAndSrt() {
        val pw = ProductivityService.generatePassword(20, true, true, true, true, true)
        assertEquals(20, pw.password.length)
        assertTrue(pw.entropyBits > 90.0)

        val srt = ProductivityService.generateSrtSubtitles(
            "Hello everyone welcome back to our minimalist productivity video today",
            wordsPerCue = 5,
            wordsPerMinute = 150
        )
        assertTrue(srt.contains("00:00:00,000 -->"))
        assertTrue(srt.contains("Hello everyone welcome back to"))
        assertNotNull(ProductivityService.formatLyricsLocal("hello world\n\nchorus line", true, true, false))
    }
}
