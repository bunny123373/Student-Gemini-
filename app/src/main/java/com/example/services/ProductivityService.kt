package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.core.FormatUtils
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.SecureRandom
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object ProductivityService {

    // 1. QR Code Generator (ZXing)
    fun generateQrCode(
        content: String,
        sizePx: Int = 900,
        foregroundColor: Int = Color.parseColor("#111827"),
        backgroundColor: Int = Color.WHITE
    ): Bitmap {
        require(content.isNotBlank()) { "QR content cannot be empty" }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix.get(x, y)) foregroundColor else backgroundColor
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    // 2. Cryptographic Password Generator
    data class PasswordResult(
        val password: String,
        val entropyBits: Double,
        val strengthLabel: String
    )

    private val secureRandom = SecureRandom()

    fun generatePassword(
        length: Int,
        includeUpper: Boolean,
        includeLower: Boolean,
        includeNumbers: Boolean,
        includeSymbols: Boolean,
        excludeAmbiguous: Boolean
    ): PasswordResult {
        val ambiguous = setOf('0', 'O', 'o', '1', 'l', 'I', '|')
        fun filterChars(raw: String): String =
            if (excludeAmbiguous) raw.filterNot { it in ambiguous } else raw

        val pools = mutableListOf<String>()
        if (includeUpper) pools.add(filterChars("ABCDEFGHIJKLMNOPQRSTUVWXYZ"))
        if (includeLower) pools.add(filterChars("abcdefghijklmnopqrstuvwxyz"))
        if (includeNumbers) pools.add(filterChars("0123456789"))
        if (includeSymbols) pools.add(filterChars("!@#$%^&*()-_=+[]{}<>?"))

        if (pools.isEmpty()) {
            pools.add(filterChars("abcdefghijklmnopqrstuvwxyz"))
        }

        val combined = pools.joinToString("")
        val safeLen = length.coerceIn(6, 64)
        val chars = CharArray(safeLen)

        // Guarantee at least one character from each selected pool
        for (i in pools.indices) {
            if (i < safeLen) {
                val pool = pools[i]
                chars[i] = pool[secureRandom.nextInt(pool.length)]
            }
        }
        for (i in pools.size until safeLen) {
            chars[i] = combined[secureRandom.nextInt(combined.length)]
        }

        // Fisher-Yates shuffle with SecureRandom
        for (i in chars.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }

        val entropy = safeLen * log2(combined.length.toDouble().coerceAtLeast(2.0))
        val label = when {
            entropy < 45 -> "Weak"
            entropy < 65 -> "Fair"
            entropy < 90 -> "Strong"
            else -> "Very Strong"
        }
        return PasswordResult(String(chars), entropy, label)
    }

    // 3. PDF Tools (Images to PDF, Text to PDF, PDF Page Renderer)
    suspend fun createPdfFromImages(
        context: Context,
        imageUris: List<Uri>
    ): File = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) { "Select at least one image" }
        val document = PdfDocument()
        val pageWidth = 595 // A4 @ 72dpi
        val pageHeight = 842
        val margin = 28f

        try {
            imageUris.forEachIndexed { index, uri ->
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return@forEachIndexed

                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val availW = pageWidth - margin * 2
                val availH = pageHeight - margin * 2
                val scale = minOf(availW / bmp.width, availH / bmp.height)
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val left = (pageWidth - drawW) / 2f
                val top = (pageHeight - drawH) / 2f

                val destRect = android.graphics.RectF(left, top, left + drawW, top + drawH)
                canvas.drawBitmap(bmp, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
                document.finishPage(page)
                bmp.recycle()
            }

            val outDir = File(context.cacheDir, "pdf_out").apply { mkdirs() }
            val outFile = File(outDir, "images_${System.currentTimeMillis()}.pdf")
            outFile.outputStream().use { document.writeTo(it) }
            outFile
        } finally {
            document.close()
        }
    }

    suspend fun createPdfFromText(
        context: Context,
        title: String,
        body: String
    ): File = withContext(Dispatchers.IO) {
        require(body.isNotBlank() || title.isNotBlank()) { "Enter text to export as PDF" }
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 48
        val contentWidth = pageWidth - margin * 2

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 20f
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 12.5f
        }

        val fullLayout = StaticLayout.Builder
            .obtain(body, 0, body.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.25f)
            .build()

        try {
            var lineIdx = 0
            var pageNum = 1
            while (lineIdx < fullLayout.lineCount || pageNum == 1) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                var y = margin.toFloat()
                if (pageNum == 1 && title.isNotBlank()) {
                    canvas.drawText(title, margin.toFloat(), y + 18f, titlePaint)
                    y += 38f
                }

                while (lineIdx < fullLayout.lineCount) {
                    val lineTop = fullLayout.getLineTop(lineIdx)
                    val lineBottom = fullLayout.getLineBottom(lineIdx)
                    val lineHeight = (lineBottom - lineTop).toFloat()
                    if (y + lineHeight > pageHeight - margin) break

                    val lineStart = fullLayout.getLineStart(lineIdx)
                    val lineEnd = fullLayout.getLineEnd(lineIdx)
                    val lineText = body.substring(lineStart, lineEnd).trimEnd('\n')
                    canvas.drawText(lineText, margin.toFloat(), y + bodyPaint.textSize, bodyPaint)
                    y += lineHeight
                    lineIdx++
                }

                document.finishPage(page)
                if (lineIdx >= fullLayout.lineCount) break
                pageNum++
            }

            val outDir = File(context.cacheDir, "pdf_out").apply { mkdirs() }
            val safeName = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(24).ifBlank { "document" }
            val outFile = File(outDir, "${safeName}_${System.currentTimeMillis()}.pdf")
            outFile.outputStream().use { document.writeTo(it) }
            outFile
        } finally {
            document.close()
        }
    }

    data class PdfPreviewPage(
        val bitmap: Bitmap,
        val pageIndex: Int,
        val pageCount: Int
    )

    suspend fun renderPdfPage(
        context: Context,
        pdfUri: Uri,
        pageIndex: Int
    ): PdfPreviewPage = withContext(Dispatchers.IO) {
        val pfd = context.contentResolver.openFileDescriptor(pdfUri, "r")
            ?: error("Unable to open selected PDF")
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = renderer.pageCount
                require(count > 0) { "PDF has no pages" }
                val safeIndex = pageIndex.coerceIn(0, count - 1)
                renderer.openPage(safeIndex).use { page ->
                    val scale = 2
                    val bmp = Bitmap.createBitmap(
                        page.width * scale,
                        page.height * scale,
                        Bitmap.Config.ARGB_8888
                    )
                    Canvas(bmp).drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    PdfPreviewPage(bmp, safeIndex, count)
                }
            }
        }
    }

    // 4. Lyrics Formatter & SRT Subtitle Generator
    fun formatLyricsLocal(
        raw: String,
        capitalizeLines: Boolean,
        autoSectionHeaders: Boolean,
        addLineNumbers: Boolean
    ): String {
        val cleanedParagraphs = raw.replace("\r\n", "\n")
            .split(Regex("\n\\s*\n+"))
            .map { block ->
                block.lines()
                    .map { it.trim().replace(Regex("\\s+"), " ") }
                    .filter { it.isNotEmpty() }
            }
            .filter { it.isNotEmpty() }

        if (cleanedParagraphs.isEmpty()) return ""

        val out = StringBuilder()
        var globalLine = 1
        cleanedParagraphs.forEachIndexed { idx, lines ->
            val hasHeader = lines.first().startsWith("[") && lines.first().endsWith("]")
            if (autoSectionHeaders && !hasHeader) {
                val label = when {
                    idx == 0 -> "[Verse 1]"
                    idx == 1 -> "[Chorus]"
                    idx % 2 == 0 -> "[Verse ${(idx / 2) + 1}]"
                    else -> "[Chorus]"
                }
                out.appendLine(label)
            }
            lines.forEach { line ->
                val formatted = if (capitalizeLines && !line.startsWith("[")) {
                    line.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                } else {
                    line
                }
                if (addLineNumbers && !formatted.startsWith("[")) {
                    out.appendLine("${globalLine.toString().padStart(2, '0')}. $formatted")
                    globalLine++
                } else {
                    out.appendLine(formatted)
                }
            }
            if (idx < cleanedParagraphs.lastIndex) out.appendLine()
        }
        return out.toString().trimEnd()
    }

    fun generateSrtSubtitles(
        script: String,
        wordsPerCue: Int = 8,
        wordsPerMinute: Int = 145,
        startOffsetMs: Long = 0L
    ): String {
        val words = script.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return ""

        val safeWpc = wordsPerCue.coerceIn(3, 18)
        val msPerWord = (60_000.0 / wordsPerMinute.coerceIn(80, 240))
        val sb = StringBuilder()
        var currentMs = startOffsetMs.coerceAtLeast(0L)
        var cueIndex = 1

        var i = 0
        while (i < words.size) {
            val end = minOf(i + safeWpc, words.size)
            val chunk = words.subList(i, end).joinToString(" ")
            val durationMs = (chunk.split(" ").size * msPerWord).toLong().coerceAtLeast(1200L)
            val nextMs = currentMs + durationMs

            sb.appendLine(cueIndex)
            sb.appendLine("${FormatUtils.formatSrtTimestamp(currentMs)} --> ${FormatUtils.formatSrtTimestamp(nextMs)}")
            sb.appendLine(chunk)
            sb.appendLine()

            currentMs = nextMs + 120L
            cueIndex++
            i = end
        }
        return sb.toString().trimEnd()
    }

    // 5. Recursive-Descent Mathematical Expression Evaluator (Standard + Scientific)
    fun evaluateExpression(rawExpression: String): Double {
        val expr = rawExpression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", PI.toString())
            .replace(" ", "")
        require(expr.isNotEmpty()) { "Empty expression" }

        return object {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < expr.length) expr[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < expr.length) throw IllegalArgumentException("Unexpected character: ${expr[pos]}")
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    when {
                        eat('+'.code) -> x += parseTerm()
                        eat('-'.code) -> x -= parseTerm()
                        else -> return x
                    }
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    when {
                        eat('*'.code) -> x *= parseFactor()
                        eat('/'.code) -> {
                            val divisor = parseFactor()
                            if (divisor == 0.0) throw ArithmeticException("Division by zero")
                            x /= divisor
                        }
                        eat('%'.code) -> x %= parseFactor()
                        else -> return x
                    }
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()

                var x: Double
                val startPos = pos
                when {
                    eat('('.code) -> {
                        x = parseExpression()
                        if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
                    }
                    ch in '0'.code..'9'.code || ch == '.'.code -> {
                        while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                        x = expr.substring(startPos, pos).toDouble()
                    }
                    ch in 'a'.code..'z'.code -> {
                        while (ch in 'a'.code..'z'.code) nextChar()
                        val func = expr.substring(startPos, pos)
                        x = parseFactor()
                        x = when (func) {
                            "sqrt" -> sqrt(x)
                            "sin" -> sin(Math.toRadians(x))
                            "cos" -> cos(Math.toRadians(x))
                            "tan" -> tan(Math.toRadians(x))
                            "log" -> log10(x)
                            "ln" -> ln(x)
                            else -> throw IllegalArgumentException("Unknown function: $func")
                        }
                    }
                    else -> throw IllegalArgumentException("Invalid expression")
                }

                if (eat('^'.code)) x = x.pow(parseFactor())
                return x
            }
        }.parse()
    }

    // 6. Unit Converter (7 Categories)
    data class UnitSpec(val id: String, val label: String, val symbol: String, val toBaseFactor: Double)

    enum class UnitCategory(val title: String, val units: List<UnitSpec>) {
        LENGTH(
            "Length",
            listOf(
                UnitSpec("m", "Meter", "m", 1.0),
                UnitSpec("km", "Kilometer", "km", 1000.0),
                UnitSpec("cm", "Centimeter", "cm", 0.01),
                UnitSpec("mm", "Millimeter", "mm", 0.001),
                UnitSpec("mi", "Mile", "mi", 1609.344),
                UnitSpec("ft", "Foot", "ft", 0.3048),
                UnitSpec("in", "Inch", "in", 0.0254)
            )
        ),
        WEIGHT(
            "Weight",
            listOf(
                UnitSpec("kg", "Kilogram", "kg", 1.0),
                UnitSpec("g", "Gram", "g", 0.001),
                UnitSpec("mg", "Milligram", "mg", 0.000001),
                UnitSpec("lb", "Pound", "lb", 0.45359237),
                UnitSpec("oz", "Ounce", "oz", 0.02834952)
            )
        ),
        TEMPERATURE(
            "Temperature",
            listOf(
                UnitSpec("c", "Celsius", "°C", 1.0),
                UnitSpec("f", "Fahrenheit", "°F", 1.0),
                UnitSpec("k", "Kelvin", "K", 1.0)
            )
        ),
        AREA(
            "Area",
            listOf(
                UnitSpec("sqm", "Square Meter", "m²", 1.0),
                UnitSpec("sqkm", "Square Kilometer", "km²", 1_000_000.0),
                UnitSpec("sqft", "Square Foot", "ft²", 0.09290304),
                UnitSpec("acre", "Acre", "ac", 4046.8564224),
                UnitSpec("ha", "Hectare", "ha", 10_000.0)
            )
        ),
        VOLUME(
            "Volume",
            listOf(
                UnitSpec("l", "Liter", "L", 1.0),
                UnitSpec("ml", "Milliliter", "mL", 0.001),
                UnitSpec("gal", "US Gallon", "gal", 3.785411784),
                UnitSpec("cup", "US Cup", "cup", 0.2365882365),
                UnitSpec("floz", "Fluid Ounce", "fl oz", 0.0295735296)
            )
        ),
        SPEED(
            "Speed",
            listOf(
                UnitSpec("kmh", "Kilometers/hour", "km/h", 1.0 / 3.6),
                UnitSpec("mps", "Meters/second", "m/s", 1.0),
                UnitSpec("mph", "Miles/hour", "mph", 0.44704),
                UnitSpec("kt", "Knots", "kn", 0.514444)
            )
        ),
        DATA(
            "Data",
            listOf(
                UnitSpec("b", "Byte", "B", 1.0),
                UnitSpec("kb", "Kilobyte", "KB", 1024.0),
                UnitSpec("mb", "Megabyte", "MB", 1024.0 * 1024.0),
                UnitSpec("gb", "Gigabyte", "GB", 1024.0 * 1024.0 * 1024.0),
                UnitSpec("tb", "Terabyte", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0)
            )
        )
    }

    fun convertUnit(category: UnitCategory, value: Double, from: UnitSpec, to: UnitSpec): Double {
        if (from.id == to.id) return value
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (from.id) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            return when (to.id) {
                "c" -> celsius
                "f" -> (celsius * 9.0 / 5.0) + 32.0
                "k" -> celsius + 273.15
                else -> celsius
            }
        }
        val base = value * from.toBaseFactor
        return base / to.toBaseFactor
    }
}
