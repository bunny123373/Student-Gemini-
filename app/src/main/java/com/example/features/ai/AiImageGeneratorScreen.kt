package com.example.features.ai

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.FileUtils
import com.example.presentation.AiImageUiState
import com.example.presentation.AiImageViewModel
import com.example.services.ImageAspectOption
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch

private val IMAGE_STYLE_PRESETS = listOf(
    "Minimalist Studio",
    "Photorealistic",
    "Clean 3D Render",
    "Flat Vector Art",
    "Editorial Film"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiImageGeneratorScreen(
    viewModel: AiImageViewModel,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var prompt by rememberSaveable { mutableStateOf("") }
    var selectedAspect by rememberSaveable { mutableStateOf(ImageAspectOption.SQUARE) }
    var selectedStyle by rememberSaveable { mutableStateOf(IMAGE_STYLE_PRESETS.first()) }

    fun triggerGenerate() {
        val fullPrompt = "${prompt.trim()}, $selectedStyle style, high resolution, clean composition"
        viewModel.generateImage(fullPrompt, selectedAspect)
    }

    ToolScaffold(
        title = "AI Image Generator",
        subtitle = "xKiro Free • sensenova-u1.5-lite",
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
                Text("Describe your image", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("e.g., Minimalist architectural desk with morning sunlight and ceramic coffee cup") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_gen_prompt_input")
                )

                Spacer(Modifier.height(14.dp))
                Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImageAspectOption.entries.forEach { aspect ->
                        FilterChip(
                            selected = selectedAspect == aspect,
                            onClick = { selectedAspect = aspect },
                            label = { Text(aspect.label) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Visual Style", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IMAGE_STYLE_PRESETS.forEach { style ->
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { selectedStyle = style },
                            label = { Text(style) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                PrimaryActionButton(
                    text = if (uiState is AiImageUiState.Loading) "Generating…" else "Generate Image",
                    icon = Icons.Outlined.AutoAwesome,
                    enabled = prompt.isNotBlank() && uiState !is AiImageUiState.Loading,
                    onClick = { triggerGenerate() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_gen_submit_button")
                )
            }

            when (val state = uiState) {
                is AiImageUiState.Idle -> Unit
                is AiImageUiState.Loading -> {
                    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(strokeWidth = 2.5.dp)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Synthesizing high-res image…",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "This usually takes 15–45 seconds",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is AiImageUiState.Success -> {
                    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        val ratio = selectedAspect.width.toFloat() / selectedAspect.height.toFloat()
                        Image(
                            bitmap = state.bitmap.asImageBitmap(),
                            contentDescription = "Generated AI image",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio.coerceIn(0.6f, 1.8f))
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PrimaryActionButton(
                                text = "Save",
                                icon = Icons.Outlined.Download,
                                onClick = {
                                    scope.launch {
                                        val res = FileUtils.saveBitmapToGallery(
                                            context = context,
                                            bitmap = state.bitmap,
                                            fileNamePrefix = "balu_ai_img",
                                            format = Bitmap.CompressFormat.PNG
                                        )
                                        snackbarHostState.showSnackbar(
                                            res.getOrElse { it.localizedMessage ?: "Failed to save" }
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val file = FileUtils.writeBitmapToCache(
                                            context,
                                            state.bitmap,
                                            "balu_ai_${System.currentTimeMillis()}.png"
                                        )
                                        FileUtils.shareFile(context, file, "image/png", "Share AI Image")
                                    }
                                },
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
                is AiImageUiState.Error -> {
                    ErrorBannerCard(
                        message = state.message,
                        onRetry = { triggerGenerate() }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
