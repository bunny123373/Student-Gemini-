package com.example.features.media

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.FileUtils
import com.example.services.AiServiceManager
import com.example.services.MediaProcessingService
import com.example.services.ProcessedImageResult
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class CutoutBackdrop(val label: String, val colorInt: Int?) {
    TRANSPARENT("Transparent", null),
    WHITE("White", AndroidColor.WHITE),
    INDIGO("Indigo", AndroidColor.parseColor("#4F46E5")),
    SLATE("Dark Slate", AndroidColor.parseColor("#0F172A"))
}

@Composable
fun BackgroundRemoverScreen(
    mediaService: MediaProcessingService,
    aiService: AiServiceManager,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var tolerance by remember { mutableFloatStateOf(48f) }
    var selectedBackdrop by remember { mutableStateOf(CutoutBackdrop.TRANSPARENT) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<ProcessedImageResult?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            result = null
            errorMsg = null
        }
    }

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        runCatching {
            sourceBitmap = mediaService.decodeBitmapSafe(uri, 1280)
        }.onFailure {
            errorMsg = it.localizedMessage ?: "Failed to decode selected image"
        }
    }

    ToolScaffold(
        title = "Background Remover",
        subtitle = "Instant local cutout or AI studio isolation",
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
                        .testTag("bg_remover_pick_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (sourceBitmap == null) "Select Photo" else "Change Photo")
                }

                sourceBitmap?.let { bmp ->
                    Spacer(Modifier.height(14.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Original photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }

            if (sourceBitmap != null) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Backdrop", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CutoutBackdrop.entries.forEach { bg ->
                            FilterChip(
                                selected = selectedBackdrop == bg,
                                onClick = { selectedBackdrop = bg },
                                label = { Text(bg.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Edge Tolerance (Local Cutout)", style = MaterialTheme.typography.titleSmall)
                        Text("${tolerance.roundToInt()}", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = tolerance,
                        onValueChange = { tolerance = it },
                        valueRange = 12f..120f
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryActionButton(
                            text = "Instant Cutout",
                            icon = Icons.Outlined.LayersClear,
                            enabled = !isProcessing,
                            onClick = {
                                val src = sourceBitmap ?: return@PrimaryActionButton
                                scope.launch {
                                    isProcessing = true
                                    statusText = "Removing background locally…"
                                    errorMsg = null
                                    runCatching {
                                        mediaService.removeBackgroundLocal(
                                            source = src,
                                            tolerance = tolerance.roundToInt(),
                                            backdropColor = selectedBackdrop.colorInt
                                        )
                                    }.onSuccess {
                                        result = it
                                        onRecordActivity("Removed background (${selectedBackdrop.label})")
                                    }.onFailure {
                                        errorMsg = it.localizedMessage ?: "Background removal failed"
                                    }
                                    isProcessing = false
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bg_remover_local_button")
                        )

                        OutlinedButton(
                            onClick = {
                                val src = sourceBitmap ?: return@OutlinedButton
                                scope.launch {
                                    isProcessing = true
                                    statusText = "AI isolating subject (15–45s)…"
                                    errorMsg = null
                                    runCatching {
                                        val bgInstruction = when (selectedBackdrop) {
                                            CutoutBackdrop.INDIGO -> "a clean solid #4F46E5 indigo studio background"
                                            CutoutBackdrop.SLATE -> "a clean solid #0F172A dark charcoal studio background"
                                            else -> "a pure solid #FFFFFF white seamless background with zero shadows"
                                        }
                                        val aiBitmap = aiService.editImage(
                                            inputBitmap = src,
                                            instruction = "Precisely cut out the main foreground subject keeping crisp edges, and replace the entire background with $bgInstruction. Do not alter the subject."
                                        )
                                        if (selectedBackdrop == CutoutBackdrop.TRANSPARENT) {
                                            mediaService.removeBackgroundLocal(aiBitmap, 30, null)
                                        } else {
                                            val file = FileUtils.writeBitmapToCache(
                                                context,
                                                aiBitmap,
                                                "ai_cutout_${System.currentTimeMillis()}.png"
                                            )
                                            ProcessedImageResult(
                                                bitmap = aiBitmap,
                                                file = file,
                                                sizeBytes = file.length(),
                                                width = aiBitmap.width,
                                                height = aiBitmap.height,
                                                mimeType = "image/png",
                                                format = Bitmap.CompressFormat.PNG
                                            )
                                        }
                                    }.onSuccess {
                                        result = it
                                        onRecordActivity("AI cutout (${selectedBackdrop.label})")
                                    }.onFailure {
                                        errorMsg = it.localizedMessage ?: "AI studio cutout failed"
                                    }
                                    isProcessing = false
                                }
                            },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("bg_remover_ai_button")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Cutout")
                        }
                    }
                }
            }

            if (isProcessing) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(statusText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (errorMsg != null) {
                ErrorBannerCard(message = errorMsg!!)
            }

            result?.let { out ->
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Result Preview", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        // Subtle checkerboard to verify alpha transparency
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cell = 14.dp.toPx()
                            val cols = (size.width / cell).toInt() + 1
                            val rows = (size.height / cell).toInt() + 1
                            for (r in 0..rows) {
                                for (c in 0..cols) {
                                    val isEven = (r + c) % 2 == 0
                                    drawRect(
                                        color = if (isEven) Color(0xFFE2E8F0) else Color(0xFFF8FAFC),
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell, cell)
                                    )
                                }
                            }
                        }
                        Image(
                            bitmap = out.bitmap.asImageBitmap(),
                            contentDescription = "Background removed preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryActionButton(
                            text = "Save PNG",
                            icon = Icons.Outlined.Download,
                            onClick = {
                                scope.launch {
                                    val saved = FileUtils.saveBitmapToGallery(
                                        context,
                                        out.bitmap,
                                        "balu_cutout",
                                        Bitmap.CompressFormat.PNG
                                    )
                                    snackbarHostState.showSnackbar(
                                        saved.getOrElse { it.localizedMessage ?: "Failed to save" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { FileUtils.shareFile(context, out.file, "image/png", "Share Cutout") },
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
