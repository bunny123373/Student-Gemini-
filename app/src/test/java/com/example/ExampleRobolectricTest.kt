package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.FormatUtils
import com.example.domain.model.ToolCatalog
import com.example.domain.model.ToolIds
import com.example.services.ProductivityService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Balu Tools`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Balu Tools", context.getString(R.string.app_name))
    }

    @Test
    fun `tool catalog contains all core tools and search works`() {
        assertTrue(ToolCatalog.allTools.size >= 35)
        assertEquals(4, ToolCatalog.quickActions.size)
        val results = ToolCatalog.search("compressor")
        assertTrue(results.any { it.id == ToolIds.IMAGE_COMPRESSOR })
        assertTrue(results.any { it.id == ToolIds.VIDEO_COMPRESSOR })
    }

    @Test
    fun `productivity utilities evaluate math, generate qr, build srt, and generate passwords`() {
        val mathResult = ProductivityService.evaluateExpression("(12 + 8) × 3 ÷ 5")
        assertEquals(12.0, mathResult, 0.0001)

        val qrBitmap = ProductivityService.generateQrCode("https://balutools.app", sizePx = 256)
        assertNotNull(qrBitmap)
        assertEquals(256, qrBitmap.width)

        val srt = ProductivityService.generateSrtSubtitles(
            script = "Minimalist productivity tools designed for speed and clarity",
            wordsPerCue = 4,
            wordsPerMinute = 150
        )
        assertTrue(srt.contains("00:00:00,000 -->"))

        val pwd = ProductivityService.generatePassword(
            length = 20,
            includeUpper = true,
            includeLower = true,
            includeNumbers = true,
            includeSymbols = true,
            excludeAmbiguous = true
        )
        assertEquals(20, pwd.password.length)
        assertTrue(pwd.entropyBits > 80.0)
        assertEquals("dQw4w9WgXcQ", FormatUtils.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ"))
    }
}
