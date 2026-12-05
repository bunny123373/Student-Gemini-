package com.example.features.media

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FileUtils
import com.example.core.FormatUtils
import com.example.domain.model.ToolIds
import com.example.services.MediaProcessingService
import com.example.services.ProcessedImageResult
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ImageToolScreen(
    toolId: String,
    defaultQuality: Int,
    mediaService: MediaProcessingService,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val screenTitle = when (toolId) {
        ToolIds.IMAGE_RESIZER -> "Image Resizer"
        ToolIds.IMAGE_CONVERTER -> "Image Converter"
        else -> "Image Compressor"
    }

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var originalSizeBytes by remember { mutableStateOf(0L) }
    var quality by remember(defaultQuality) { mutableFloatStateOf(defaultQuality.toFloat()) }
    var widthInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var lockAspect by remember { mutableStateOf(true) }
    var targetFormat by remember { mutableStateOf("WEBP") }

    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<ProcessedImageResult?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            result = null
            errorMessage = null
        }
    }

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        runCatching {
            originalSizeBytes = FileUtils.getUriFileSize(context, uri)
            val decoded = mediaService.decodeBitmapSafe(uri, 1600)
            originalBitmap = decoded
            widthInput = decoded.width.toString()
            heightInput = decoded.height.toString()
        }.onFailure {
            errorMessage = it.localizedMessage ?: "Could not load selected image"
        }
    }

    ToolScaffold(
        title = screenTitle,
        subtitle = "Zero-permission Photo Picker • Local processing",
        isFavorite = isFavorite,
        onBack = onBack,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHostState
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("select_image_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (originalBitmap == null) "Select Image" else "Change Image")
                }

                originalBitmap?.let { bmp ->
                    Spacer(Modifier.height(14.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Original image preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Original: ${bmp.width} × ${bmp.height}px",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatBytes(originalSizeBytes),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (selectedUri != null && originalBitmap != null) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    when (toolId) {
                        ToolIds.IMAGE_COMPRESSOR -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Compression Quality", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${quality.roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = quality,
                                onValueChange = { quality = it },
                                valueRange = 10f..100f
                            )
                            Text(
                                text = "Lower values reduce file size significantly while preserving layout clarity.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        ToolIds.IMAGE_RESIZER -> {
                            val src = originalBitmap!!
                            val aspectRatio = src.width.toFloat() / src.height.toFloat().coerceAtLeast(1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Lock Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                                Switch(checked = lockAspect, onCheckedChange = { lockAspect = it })
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = widthInput,
                                    onValueChange = { v ->
                                        val digits = v.filter { it.isDigit() }
                                        widthInput = digits
                                        if (lockAspect && digits.isNotEmpty()) {
                                            val w = digits.toIntOrNull() ?: return@OutlinedTextField
                                            heightInput = (w / aspectRatio).roundToInt().coerceAtLeast(1).toString()
                                        }
                                    },
                                    label = { Text("Width (px)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = heightInput,
                                    onValueChange = { v ->
                                        val digits = v.filter { it.isDigit() }
                                        heightInput = digits
                                        if (lockAspect && digits.isNotEmpty()) {
                                            val h = digits.toIntOrNull() ?: return@OutlinedTextField
                                            widthInput = (h * aspectRatio).roundToInt().coerceAtLeast(1).toString()
                                        }
                                    },
                                    label = { Text("Height (px)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "50%" to ((src.width / 2) to (src.height / 2)),
                                    "1080p" to (1920 to 1080),
                                    "Square" to (1080 to 1080)
                                ).forEach { (label, dims) ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            widthInput = dims.first.coerceAtLeast(16).toString()
                                            heightInput = dims.second.coerceAtLeast(16).toString()
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        else -> { // IMAGE_CONVERTER
                            Text("Target Format", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("JPEG", "PNG", "WEBP").forEach { fmt ->
                                    FilterChip(
                                        selected = targetFormat == fmt,
                                        onClick = { targetFormat = fmt },
                                        label = { Text(fmt) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (targetFormat != "PNG") {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Export Quality", style = MaterialTheme.typography.titleSmall)
                                    Text("${quality.roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = quality, onValueChange = { quality = it }, valueRange = 20f..100f)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    PrimaryActionButton(
                        text = when {
                            isProcessing -> "Processing…"
                            toolId == ToolIds.IMAGE_RESIZER -> "Resize Image"
                            toolId == ToolIds.IMAGE_CONVERTER -> "Convert to $targetFormat"
                            else -> "Compress Image"
                        },
                        icon = Icons.Outlined.Compress,
                        enabled = !isProcessing,
                        onClick = {
                            val uri = selectedUri ?: return@PrimaryActionButton
                            scope.launch {
                                isProcessing = true
                                errorMessage = null
                                runCatching {
                                    when (toolId) {
                                        ToolIds.IMAGE_RESIZER -> {
                                            val w = widthInput.toIntOrNull() ?: originalBitmap!!.width
                                            val h = heightInput.toIntOrNull() ?: originalBitmap!!.height
                                            mediaService.resizeImage(uri, w, h, quality.roundToInt())
                                        }
                                        ToolIds.IMAGE_CONVERTER -> {
                                            mediaService.convertImage(uri, targetFormat, quality.roundToInt())
                                        }
                                        else -> {
                                            mediaService.compressImage(uri, quality.roundToInt())
                                        }
                                    }
                                }.onSuccess { res ->
                                    result = res
                                    onRecordActivity(
                                        "$screenTitle: ${FormatUtils.formatBytes(res.sizeBytes)} (${res.width}×${res.height})"
                                    )
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Processing failed"
                                }
                                isProcessing = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("process_image_button")
                    )
                }
            }

            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp)
                }
            }

            if (errorMessage != null) {
                ErrorBannerCard(message = errorMessage!!)
            }

            result?.let { out ->
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Processed Output", style = MaterialTheme.typography.titleMedium)
                        if (originalSizeBytes > 0 && out.sizeBytes < originalSizeBytes) {
                            val savedPct = (((originalSizeBytes - out.sizeBytes) * 100.0) / originalSizeBytes).roundToInt()
                            Text(
                                text = "−$savedPct% smaller",
                                style = MaterialTheme.typography.labelLarge,
                                color = SuccessGreen
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = out.bitmap.asImageBitmap(),
                        contentDescription = "Processed image preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Before", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatBytes(originalSizeBytes), style = MaterialTheme.typography.titleSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("After (${out.width}×${out.height})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                FormatUtils.formatBytes(out.sizeBytes),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryActionButton(
                            text = "Save",
                            icon = Icons.Outlined.Download,
                            onClick = {
                                scope.launch {
                                    val saved = FileUtils.saveBitmapToGallery(
                                        context = context,
                                        bitmap = out.bitmap,
                                        fileNamePrefix = "balu_${toolId}",
                                        format = out.format,
                                        quality = quality.roundToInt()
                                    )
                                    snackbarHostState.showSnackbar(
                                        saved.getOrElse { it.localizedMessage ?: "Failed to save" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { FileUtils.shareFile(context, out.file, out.mimeType, "Share Image") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
