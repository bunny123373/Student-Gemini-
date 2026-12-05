package com.example.features.media

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.FileUtils
import com.example.services.AiServiceManager
import com.example.services.ImageAspectOption
import com.example.services.MediaProcessingService
import com.example.services.ThumbnailRenderConfig
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch

private val STUDIO_BG_SWATCHES = listOf(
    AndroidColor.parseColor("#0F172A"),
    AndroidColor.parseColor("#4F46E5"),
    AndroidColor.parseColor("#111827"),
    AndroidColor.parseColor("#0D9488"),
    AndroidColor.parseColor("#7C3AED")
)

private val ACCENT_SWATCHES = listOf(
    AndroidColor.parseColor("#4F46E5"),
    AndroidColor.parseColor("#EA580C"),
    AndroidColor.parseColor("#10B981"),
    AndroidColor.parseColor("#E11D48"),
    AndroidColor.parseColor("#F59E0B")
)

@Composable
fun ThumbnailMakerScreen(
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

    var selectedAspect by rememberSaveable { mutableStateOf(ImageAspectOption.LANDSCAPE) }
    var titleText by rememberSaveable { mutableStateOf("Build Faster in 2026") }
    var subtitleText by rememberSaveable { mutableStateOf("Minimalist workflow breakdown") }
    var badgeText by rememberSaveable { mutableStateOf("NEW GUIDE") }
    var aiBgPrompt by rememberSaveable { mutableStateOf("") }

    var bgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var bgColorInt by remember { mutableIntStateOf(STUDIO_BG_SWATCHES.first()) }
    var accentColorInt by remember { mutableIntStateOf(ACCENT_SWATCHES.first()) }
    var titleScale by remember { mutableFloatStateOf(1.0f) }
    var brightness by remember { mutableFloatStateOf(1.0f) }
    var scrimOpacity by remember { mutableFloatStateOf(0.55f) }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isGeneratingAiBg by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching { mediaService.decodeBitmapSafe(uri, 1600) }
                    .onSuccess { bgBitmap = it }
                    .onFailure { errorMsg = it.localizedMessage }
            }
        }
    }

    // Re-render live Canvas thumbnail preview whenever config changes
    LaunchedEffect(
        bgBitmap, bgColorInt, selectedAspect, titleText, subtitleText,
        badgeText, accentColorInt, titleScale, brightness, scrimOpacity
    ) {
        val config = ThumbnailRenderConfig(
            backgroundBitmap = bgBitmap,
            backgroundColor = bgColorInt,
            aspectOption = selectedAspect,
            title = titleText,
            subtitle = subtitleText,
            badgeText = badgeText,
            titleColor = AndroidColor.WHITE,
            accentColor = accentColorInt,
            titleScale = titleScale,
            brightness = brightness,
            scrimOpacity = scrimOpacity
        )
        runCatching { mediaService.renderThumbnail(config) }
            .onSuccess { previewBitmap = it.bitmap }
    }

    ToolScaffold(
        title = "Thumbnail Maker",
        subtitle = "Canvas studio with AI background integration",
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
            // Live Preview Card
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                val ratio = selectedAspect.width.toFloat() / selectedAspect.height.toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio.coerceIn(0.65f, 1.85f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(bgColorInt)),
                    contentAlignment = Alignment.Center
                ) {
                    previewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Thumbnail preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (isGeneratingAiBg) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                                Spacer(Modifier.height(8.dp))
                                Text("Generating AI background…", color = Color.White)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryActionButton(
                        text = "Save Thumbnail",
                        icon = Icons.Outlined.Download,
                        enabled = previewBitmap != null,
                        onClick = {
                            val bmp = previewBitmap ?: return@PrimaryActionButton
                            scope.launch {
                                val res = FileUtils.saveBitmapToGallery(
                                    context,
                                    bmp,
                                    "balu_thumbnail",
                                    Bitmap.CompressFormat.PNG
                                )
                                onRecordActivity("Saved ${selectedAspect.label} thumbnail: ${titleText.take(30)}")
                                snackbarHostState.showSnackbar(
                                    res.getOrElse { it.localizedMessage ?: "Save failed" }
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("thumbnail_save_button")
                    )
                    OutlinedButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@OutlinedButton
                            scope.launch {
                                val file = FileUtils.writeBitmapToCache(
                                    context,
                                    bmp,
                                    "balu_thumb_${System.currentTimeMillis()}.png"
                                )
                                FileUtils.shareFile(context, file, "image/png", "Share Thumbnail")
                            }
                        },
                        enabled = previewBitmap != null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share thumbnail", modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (errorMsg != null) {
                ErrorBannerCard(message = errorMsg!!)
            }

            // Aspect Ratio + Background Source
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ImageAspectOption.LANDSCAPE,
                        ImageAspectOption.SQUARE,
                        ImageAspectOption.PORTRAIT
                    ).forEach { aspect ->
                        FilterChip(
                            selected = selectedAspect == aspect,
                            onClick = { selectedAspect = aspect },
                            label = { Text(aspect.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Background Image or Studio Color", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Photo")
                    }
                    STUDIO_BG_SWATCHES.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (bgBitmap == null && bgColorInt == swatch) 2.5.dp else 1.dp,
                                    color = if (bgBitmap == null && bgColorInt == swatch) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = CircleShape
                                )
                                .clickable {
                                    bgBitmap = null
                                    bgColorInt = swatch
                                }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = aiBgPrompt,
                        onValueChange = { aiBgPrompt = it },
                        placeholder = { Text("AI background prompt (optional)…") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (aiBgPrompt.isBlank() || isGeneratingAiBg) return@OutlinedButton
                            scope.launch {
                                isGeneratingAiBg = true
                                errorMsg = null
                                runCatching {
                                    aiService.generateImage(
                                        prompt = "Clean YouTube thumbnail background scene without any text: $aiBgPrompt",
                                        aspectOption = selectedAspect
                                    )
                                }.onSuccess { bmp ->
                                    bgBitmap = bmp
                                }.onFailure { err ->
                                    errorMsg = err.localizedMessage ?: "AI background generation failed"
                                }
                                isGeneratingAiBg = false
                            }
                        },
                        enabled = aiBgPrompt.isNotBlank() && !isGeneratingAiBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = "Generate AI Background", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Text & Image Editing Controls
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Text Overlay", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = badgeText,
                    onValueChange = { badgeText = it },
                    label = { Text("Badge Pill (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Headline Title") },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("thumbnail_title_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = subtitleText,
                    onValueChange = { subtitleText = it },
                    label = { Text("Subtitle") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Text("Badge Accent Color", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ACCENT_SWATCHES.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (accentColorInt == swatch) 2.5.dp else 1.dp,
                                    color = if (accentColorInt == swatch) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { accentColorInt = swatch }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Title Scale", style = MaterialTheme.typography.labelLarge)
                Slider(value = titleScale, onValueChange = { titleScale = it }, valueRange = 0.7f..1.4f)

                Text("Background Brightness", style = MaterialTheme.typography.labelLarge)
                Slider(value = brightness, onValueChange = { brightness = it }, valueRange = 0.5f..1.5f)

                Text("Contrast Scrim Overlay", style = MaterialTheme.typography.labelLarge)
                Slider(value = scrimOpacity, onValueChange = { scrimOpacity = it }, valueRange = 0f..0.85f)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
