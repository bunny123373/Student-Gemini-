package com.example.features.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChatAttachment

private enum class ComposerPrimaryAction {
    VOICE_WAVE,
    SEND,
    STOP
}

@Composable
fun AiChatComposerBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    pendingAttachments: List<ChatAttachment>,
    isAttaching: Boolean,
    isLoading: Boolean,
    isImageGenMode: Boolean,
    onRemoveAttachment: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onToggleImageMode: () -> Unit,
    onStartVoiceInput: () -> Unit,
    onSend: () -> Unit,
    onStopGenerating: () -> Unit
) {
    var showAttachSheet by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }

    val hasContent = inputText.isNotBlank() || pendingAttachments.isNotEmpty()
    val hasPhoto = pendingAttachments.any { it.isImage }
    val primaryAction = when {
        isLoading -> ComposerPrimaryAction.STOP
        hasContent && !isAttaching -> ComposerPrimaryAction.SEND
        else -> ComposerPrimaryAction.VOICE_WAVE
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            isImageGenMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        },
        animationSpec = tween(180),
        label = "composer_border"
    )

    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bg.copy(alpha = 0f), bg.copy(alpha = 0.92f), bg)
                )
            )
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
            ) {
                // Pending photo/file attachment strip
                AnimatedVisibility(
                    visible = pendingAttachments.isNotEmpty() || isAttaching,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(pendingAttachments, key = { it.id }) { att ->
                            PendingAttachmentPreview(
                                attachment = att,
                                onRemove = { onRemoveAttachment(att.id) }
                            )
                        }
                        if (isAttaching) {
                            item(key = "attaching_loader") {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                    }
                }

                // Clean Gemini prompt input with zero extra Material inset bloat
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = when {
                                isImageGenMode && hasPhoto -> "Describe how to edit this photo"
                                isImageGenMode -> "Describe an image to create"
                                pendingAttachments.isNotEmpty() -> "Ask about your attachments"
                                else -> "Ask Balu Tools"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 6,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .testTag("chat_message_input")
                    )
                }

                Spacer(Modifier.height(4.dp))

                // Uncluttered Gemini bottom action row: [+] [Create image pill]    [Mic] [Wave / Send / Stop]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Iconic "+" circular button opening the Gemini attachment tray
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = { showAttachSheet = true },
                                enabled = !isLoading && !isAttaching,
                                modifier = Modifier.testTag("chat_attach_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Attach photos, camera, or files",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }

                        // Compact Gemini-style mode pill ("Create image" / "Edit photo")
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isImageGenMode) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            border = if (isImageGenMode) {
                                null
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = !isLoading && !isAttaching) { onToggleImageMode() }
                                .testTag("chat_image_mode_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isImageGenMode) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when {
                                        isImageGenMode && hasPhoto -> "Edit photo"
                                        isImageGenMode -> "Create image"
                                        else -> "Image"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isImageGenMode) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (isImageGenMode) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Turn off image mode",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Right cluster: Mic + Smart Morphing Action (Waveform -> Send -> Stop)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!isLoading) {
                            IconButton(
                                onClick = onStartVoiceInput,
                                enabled = !isAttaching,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("chat_mic_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Speak prompt",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = primaryAction,
                            transitionSpec = {
                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)))
                                    .togetherWith(
                                        fadeOut(tween(120)) + scaleOut(targetScale = 0.85f, animationSpec = tween(120))
                                    )
                            },
                            label = "composer_primary_btn"
                        ) { action ->
                            when (action) {
                                ComposerPrimaryAction.SEND -> {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        IconButton(
                                            onClick = onSend,
                                            modifier = Modifier.testTag("chat_send_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send message",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                ComposerPrimaryAction.STOP -> {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        IconButton(
                                            onClick = onStopGenerating,
                                            modifier = Modifier.testTag("chat_stop_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = "Stop generating",
                                                tint = MaterialTheme.colorScheme.surface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                ComposerPrimaryAction.VOICE_WAVE -> {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = !isAttaching) { onStartVoiceInput() }
                                            .testTag("chat_voice_wave_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            GeminiVoiceWaveGlyph(
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAttachSheet) {
        GeminiAttachmentSheet(
            isImageGenMode = isImageGenMode,
            onDismiss = { showAttachSheet = false },
            onTakePhoto = {
                showAttachSheet = false
                onTakePhoto()
            },
            onPickPhotos = {
                showAttachSheet = false
                onPickPhotos()
            },
            onPickFiles = {
                showAttachSheet = false
                onPickFiles()
            },
            onToggleImageMode = {
                showAttachSheet = false
                onToggleImageMode()
            }
        )
    }
}

@Composable
private fun GeminiVoiceWaveGlyph(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val barWidth = size.width * 0.14f
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val heights = listOf(0.42f, 0.88f, 0.64f, 0.36f)
        val totalSpacing = size.width - (barWidth * heights.size)
        val gap = totalSpacing / (heights.size - 1)
        heights.forEachIndexed { idx, ratio ->
            val h = size.height * ratio
            val x = idx * (barWidth + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = radius
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeminiAttachmentSheet(
    isImageGenMode: Boolean,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onToggleImageMode: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GeminiAttachTile(
                    icon = Icons.Outlined.PhotoCamera,
                    label = "Camera",
                    highlighted = false,
                    onClick = onTakePhoto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_camera_button")
                )
                GeminiAttachTile(
                    icon = Icons.Outlined.AddPhotoAlternate,
                    label = "Gallery",
                    highlighted = false,
                    onClick = onPickPhotos,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_attach_photo_button")
                )
                GeminiAttachTile(
                    icon = Icons.Outlined.AttachFile,
                    label = "Files",
                    highlighted = false,
                    onClick = onPickFiles,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_attach_file_button")
                )
                GeminiAttachTile(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Image",
                    highlighted = isImageGenMode,
                    onClick = onToggleImageMode,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_menu_image_mode")
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Attach up to 5 photos or files (PDF, text, code, or audio).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GeminiAttachTile(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
        }
    }
}
