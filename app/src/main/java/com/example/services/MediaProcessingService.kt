package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class ProcessedImageResult(
    val bitmap: Bitmap,
    val file: File,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val format: Bitmap.CompressFormat
)

data class ThumbnailRenderConfig(
    val backgroundBitmap: Bitmap?,
    val backgroundColor: Int,
    val aspectOption: ImageAspectOption,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val titleColor: Int,
    val accentColor: Int,
    val titleScale: Float,
    val brightness: Float,
    val scrimOpacity: Float
)

data class MediaTransformResult(
    val outputFile: File,
    val sizeBytes: Long,
    val mimeType: String
)

class MediaProcessingService(private val context: Context) {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    suspend fun decodeBitmapSafe(uri: Uri, maxDimension: Int = 2048): Bitmap = withContext(Dispatchers.IO) {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOptions)
        } ?: error("Unable to read selected image")

        var sampleSize = 1
        while (boundsOptions.outWidth / sampleSize > maxDimension ||
            boundsOptions.outHeight / sampleSize > maxDimension
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: error("Failed to decode image")
    }

    suspend fun compressImage(
        uri: Uri,
        quality: Int
    ): ProcessedImageResult = withContext(Dispatchers.IO) {
        val bitmap = decodeBitmapSafe(uri, 2400)
        val outDir = File(context.cacheDir, "media_out").apply { mkdirs() }
        val file = File(outDir, "compressed_${System.currentTimeMillis()}.jpg")
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(10, 100), baos)
        val bytes = baos.toByteArray()
        file.writeBytes(bytes)
        val decodedPreview = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: bitmap
        ProcessedImageResult(
            bitmap = decodedPreview,
            file = file,
            sizeBytes = file.length(),
            width = decodedPreview.width,
            height = decodedPreview.height,
            mimeType = "image/jpeg",
            format = Bitmap.CompressFormat.JPEG
        )
    }

    suspend fun resizeImage(
        uri: Uri,
        targetWidth: Int,
        targetHeight: Int,
        quality: Int = 90
    ): ProcessedImageResult = withContext(Dispatchers.IO) {
        val source = decodeBitmapSafe(uri, 3000)
        val safeW = targetWidth.coerceIn(16, 4096)
        val safeH = targetHeight.coerceIn(16, 4096)
        val resized = Bitmap.createScaledBitmap(source, safeW, safeH, true)
        val outDir = File(context.cacheDir, "media_out").apply { mkdirs() }
        val file = File(outDir, "resized_${safeW}x${safeH}_${System.currentTimeMillis()}.png")
        file.outputStream().use { resized.compress(Bitmap.CompressFormat.PNG, quality, it) }
        ProcessedImageResult(
            bitmap = resized,
            file = file,
            sizeBytes = file.length(),
            width = resized.width,
            height = resized.height,
            mimeType = "image/png",
            format = Bitmap.CompressFormat.PNG
        )
    }

    @Suppress("DEPRECATION")
    suspend fun convertImage(
        uri: Uri,
        targetFormat: String,
        quality: Int = 90
    ): ProcessedImageResult = withContext(Dispatchers.IO) {
        val source = decodeBitmapSafe(uri, 2400)
        val (compressFormat, ext, mime) = when (targetFormat.uppercase()) {
            "PNG" -> Triple(Bitmap.CompressFormat.PNG, "png", "image/png")
            "WEBP" -> Triple(Bitmap.CompressFormat.WEBP, "webp", "image/webp")
            else -> Triple(Bitmap.CompressFormat.JPEG, "jpg", "image/jpeg")
        }
        val outDir = File(context.cacheDir, "media_out").apply { mkdirs() }
        val file = File(outDir, "converted_${System.currentTimeMillis()}.$ext")
        file.outputStream().use { out ->
            source.compress(compressFormat, quality.coerceIn(20, 100), out)
        }
        val preview = BitmapFactory.decodeFile(file.absolutePath) ?: source
        ProcessedImageResult(
            bitmap = preview,
            file = file,
            sizeBytes = file.length(),
            width = preview.width,
            height = preview.height,
            mimeType = mime,
            format = compressFormat
        )
    }

    /**
     * On-device instant cutout: samples border pixels to model background color and performs
     * flood-fill edge-aware alpha removal with smooth feathering, then applies optional backdrop.
     */
    suspend fun removeBackgroundLocal(
        source: Bitmap,
        tolerance: Int,
        backdropColor: Int? // null = transparent PNG
    ): ProcessedImageResult = withContext(Dispatchers.IO) {
        val maxDim = 1024
        val scale = min(1f, maxDim.toFloat() / max(source.width, source.height).toFloat())
        val working = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt().coerceAtLeast(1),
                (source.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val w = working.width
        val h = working.height
        val pixels = IntArray(w * h)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        // Sample corners & border midpoints for reference background color
        val sampleCoords = listOf(
            0 to 0, (w - 1) to 0, 0 to (h - 1), (w - 1) to (h - 1),
            (w / 2) to 0, (w / 2) to (h - 1), 0 to (h / 2), (w - 1) to (h / 2)
        )
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        sampleCoords.forEach { (x, y) ->
            val p = pixels[y * w + x]
            rSum += Color.red(p)
            gSum += Color.green(p)
            bSum += Color.blue(p)
        }
        val bgR = (rSum / sampleCoords.size).toInt()
        val bgG = (gSum / sampleCoords.size).toInt()
        val bgB = (bSum / sampleCoords.size).toInt()

        val threshold = tolerance.coerceIn(10, 140).toDouble()
        val featherBand = 24.0
        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun colorDist(pixel: Int): Double {
            val dr = (Color.red(pixel) - bgR).toDouble()
            val dg = (Color.green(pixel) - bgG).toDouble()
            val db = (Color.blue(pixel) - bgB).toDouble()
            return sqrt(dr * dr + dg * dg + db * db)
        }

        fun enqueueIfBg(x: Int, y: Int) {
            val idx = y * w + x
            if (visited[idx]) return
            val d = colorDist(pixels[idx])
            if (d <= threshold + featherBand) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueueIfBg(x, 0)
            enqueueIfBg(x, h - 1)
        }
        for (y in 0 until h) {
            enqueueIfBg(0, y)
            enqueueIfBg(w - 1, y)
        }

        while (head < tail) {
            val idx = queue[head++]
            val px = idx % w
            val py = idx / w
            val d = colorDist(pixels[idx])
            if (d <= threshold) {
                pixels[idx] = Color.TRANSPARENT
                if (px > 0) enqueueIfBg(px - 1, py)
                if (px + 1 < w) enqueueIfBg(px + 1, py)
                if (py > 0) enqueueIfBg(px, py - 1)
                if (py + 1 < h) enqueueIfBg(px, py + 1)
            } else {
                val alphaFactor = ((d - threshold) / featherBand).coerceIn(0.0, 1.0)
                val oldAlpha = Color.alpha(pixels[idx])
                val newAlpha = (oldAlpha * alphaFactor).toInt().coerceIn(0, 255)
                pixels[idx] = Color.argb(
                    newAlpha,
                    Color.red(pixels[idx]),
                    Color.green(pixels[idx]),
                    Color.blue(pixels[idx])
                )
            }
        }

        val cutout = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        cutout.setPixels(pixels, 0, w, 0, 0, w, h)

        val finalBitmap = if (backdropColor != null) {
            val composed = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(composed)
            canvas.drawColor(backdropColor)
            canvas.drawBitmap(cutout, 0f, 0f, null)
            composed
        } else {
            cutout
        }

        val outDir = File(context.cacheDir, "media_out").apply { mkdirs() }
        val file = File(outDir, "cutout_${System.currentTimeMillis()}.png")
        file.outputStream().use { finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

        ProcessedImageResult(
            bitmap = finalBitmap,
            file = file,
            sizeBytes = file.length(),
            width = finalBitmap.width,
            height = finalBitmap.height,
            mimeType = "image/png",
            format = Bitmap.CompressFormat.PNG
        )
    }

    suspend fun renderThumbnail(config: ThumbnailRenderConfig): ProcessedImageResult =
        withContext(Dispatchers.IO) {
            val w = config.aspectOption.width
            val h = config.aspectOption.height
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // 1. Background
            val bg = config.backgroundBitmap
            if (bg != null) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                val brightnessShift = (config.brightness - 1f) * 120f
                val cm = ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, brightnessShift,
                        0f, 1f, 0f, 0f, brightnessShift,
                        0f, 0f, 1f, 0f, brightnessShift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                paint.colorFilter = ColorMatrixColorFilter(cm)

                // Center-crop draw
                val srcRatio = bg.width.toFloat() / bg.height.toFloat()
                val dstRatio = w.toFloat() / h.toFloat()
                val srcRect = if (srcRatio > dstRatio) {
                    val cropW = (bg.height * dstRatio).toInt()
                    val left = (bg.width - cropW) / 2
                    Rect(left, 0, left + cropW, bg.height)
                } else {
                    val cropH = (bg.width / dstRatio).toInt()
                    val top = (bg.height - cropH) / 2
                    Rect(0, top, bg.width, top + cropH)
                }
                canvas.drawBitmap(bg, srcRect, Rect(0, 0, w, h), paint)
            } else {
                canvas.drawColor(config.backgroundColor)
            }

            // 2. Scrim for high-contrast readability
            if (config.scrimOpacity > 0.01f) {
                val scrimAlpha = (config.scrimOpacity.coerceIn(0f, 0.9f) * 255).toInt()
                val scrimPaint = Paint().apply {
                    shader = LinearGradient(
                        0f, h * 0.2f, 0f, h.toFloat(),
                        Color.argb((scrimAlpha * 0.25f).toInt(), 15, 23, 42),
                        Color.argb(scrimAlpha, 15, 23, 42),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrimPaint)
            }

            val pad = (w * 0.07f)
            val contentWidth = (w - pad * 2).toInt().coerceAtLeast(100)
            var currentY = h * 0.56f

            // 3. Optional Badge Pill
            if (config.badgeText.isNotBlank()) {
                val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = w * 0.028f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val textWidth = badgePaint.measureText(config.badgeText.uppercase())
                val pillH = w * 0.056f
                val pillW = textWidth + w * 0.05f
                val pillTop = currentY - pillH - (h * 0.03f)
                val pillRect = RectF(pad, pillTop, pad + pillW, pillTop + pillH)
                val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = config.accentColor
                }
                canvas.drawRoundRect(pillRect, pillH * 0.35f, pillH * 0.35f, pillBgPaint)
                val baseline = pillRect.centerY() - (badgePaint.descent() + badgePaint.ascent()) / 2f
                canvas.drawText(config.badgeText.uppercase(), pad + w * 0.025f, baseline, badgePaint)
            }

            // 4. Title Text
            if (config.title.isNotBlank()) {
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = config.titleColor
                    textSize = (w * 0.072f * config.titleScale.coerceIn(0.6f, 1.6f))
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    setShadowLayer(12f, 0f, 4f, Color.argb(140, 0, 0, 0))
                }
                val layout = StaticLayout.Builder
                    .obtain(config.title, 0, config.title.length, titlePaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.05f)
                    .setMaxLines(3)
                    .build()

                canvas.save()
                canvas.translate(pad, currentY)
                layout.draw(canvas)
                canvas.restore()
                currentY += layout.height + (h * 0.025f)
            }

            // 5. Subtitle Text
            if (config.subtitle.isNotBlank()) {
                val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(230, 241, 245, 249)
                    textSize = w * 0.032f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                val subLayout = StaticLayout.Builder
                    .obtain(config.subtitle, 0, config.subtitle.length, subPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setMaxLines(2)
                    .build()

                canvas.save()
                canvas.translate(pad, currentY)
                subLayout.draw(canvas)
                canvas.restore()
            }

            val outDir = File(context.cacheDir, "media_out").apply { mkdirs() }
            val file = File(outDir, "thumbnail_${System.currentTimeMillis()}.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

            ProcessedImageResult(
                bitmap = bitmap,
                file = file,
                sizeBytes = file.length(),
                width = w,
                height = h,
                mimeType = "image/png",
                format = Bitmap.CompressFormat.PNG
            )
        }

    suspend fun getMediaDurationMs(uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun compressVideo(
        uri: Uri,
        targetHeight: Int
    ): MediaTransformResult = runMedia3Transform(
        fileName = "compressed_${targetHeight}p_${System.currentTimeMillis()}.mp4",
        mimeType = "video/mp4",
        buildItem = {
            val mediaItem = MediaItem.fromUri(uri)
            val videoEffects: List<Effect> = listOf(Presentation.createForHeight(targetHeight))
            EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
        },
        configureTransformer = { builder ->
            builder.setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
        }
    )

    @OptIn(UnstableApi::class)
    suspend fun trimVideo(
        uri: Uri,
        startMs: Long,
        endMs: Long
    ): MediaTransformResult = runMedia3Transform(
        fileName = "trimmed_video_${System.currentTimeMillis()}.mp4",
        mimeType = "video/mp4",
        buildItem = {
            val clipped = MediaItem.Builder()
                .setUri(uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startMs.coerceAtLeast(0L))
                        .setEndPositionMs(endMs.coerceAtLeast(startMs + 500L))
                        .build()
                )
                .build()
            EditedMediaItem.Builder(clipped).build()
        }
    )

    @OptIn(UnstableApi::class)
    suspend fun trimAudio(
        uri: Uri,
        startMs: Long,
        endMs: Long
    ): MediaTransformResult = runMedia3Transform(
        fileName = "trimmed_audio_${System.currentTimeMillis()}.m4a",
        mimeType = "audio/mp4",
        buildItem = {
            val clipped = MediaItem.Builder()
                .setUri(uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startMs.coerceAtLeast(0L))
                        .setEndPositionMs(endMs.coerceAtLeast(startMs + 500L))
                        .build()
                )
                .build()
            EditedMediaItem.Builder(clipped)
                .setRemoveVideo(true)
                .build()
        },
        configureTransformer = { it.setAudioMimeType(MimeTypes.AUDIO_AAC) }
    )

    @OptIn(UnstableApi::class)
    suspend fun extractOrConvertAudio(
        uri: Uri,
        prefix: String
    ): MediaTransformResult = runMedia3Transform(
        fileName = "${prefix}_${System.currentTimeMillis()}.m4a",
        mimeType = "audio/mp4",
        buildItem = {
            EditedMediaItem.Builder(MediaItem.fromUri(uri))
                .setRemoveVideo(true)
                .build()
        },
        configureTransformer = { it.setAudioMimeType(MimeTypes.AUDIO_AAC) }
    )

    @OptIn(UnstableApi::class)
    private suspend fun runMedia3Transform(
        fileName: String,
        mimeType: String,
        buildItem: () -> EditedMediaItem,
        configureTransformer: (Transformer.Builder) -> Transformer.Builder = { it }
    ): MediaTransformResult {
        val outDir = File(context.cacheDir, "media_out").apply { mkdirs() }
        val outputFile = File(outDir, fileName)
        if (outputFile.exists()) outputFile.delete()

        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val transformer = configureTransformer(Transformer.Builder(context))
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (cont.isActive) {
                                cont.resume(
                                    MediaTransformResult(
                                        outputFile = outputFile,
                                        sizeBytes = outputFile.length(),
                                        mimeType = mimeType
                                    )
                                )
                            }
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (cont.isActive) {
                                cont.resumeWithException(
                                    IllegalStateException(
                                        exportException.localizedMessage ?: "Media processing failed on this file."
                                    )
                                )
                            }
                        }
                    })
                    .build()

                cont.invokeOnCancellation {
                    runCatching { transformer.cancel() }
                }

                try {
                    transformer.start(buildItem(), outputFile.absolutePath)
                } catch (e: Exception) {
                    if (cont.isActive) cont.resumeWithException(e)
                }
            }
        }
    }

    suspend fun downloadImageFromUrl(url: String): Bitmap = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: Thumbnail resolution unavailable")
            }
            val bytes = response.body?.bytes() ?: throw IllegalStateException("Empty image body")
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Unable to decode downloaded thumbnail")
        }
    }
}
