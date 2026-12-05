package com.example.features.ai

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.FileUtils
import com.example.presentation.AiChatViewModel
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.GeminiSparkleMark
import com.example.ui.components.MarkdownText
import com.example.ui.components.ToolScaffold
import com.example.ui.components.geminiAccentBrush
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private val SUGGESTED_PROMPTS = listOf(
    "Summarize key takeaways from a document",
    "Brainstorm 5 creative video hooks",
    "Help me write a polite follow-up note",
    "Create an image of a calm minimalist workspace"
)

private val FAST_REPLY_CHIPS = listOf(
    "Summarize briefly" to "Summarize your previous answer in 3 concise bullet points.",
    "Explain simpler" to "Explain that in simpler, beginner-friendly terms.",
    "Give example" to "Give me a clear, practical example of this.",
    "Make shorter" to "Rewrite that much shorter and more direct.",
    "Next steps" to "What are the best actionable next steps from here?"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiChatScreen(
    viewModel: AiChatViewModel,
    isFavorite: Boolean,
    providerLabel: String,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHost = remember { SnackbarHostState() }

    val threads by viewModel.threads.collectAsStateWithLifecycle()
    val activeThreadId by viewModel.activeThreadId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var draftText by rememberSaveable { mutableStateOf("") }
    var showThreadsSheet by remember { mutableStateOf(false) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    val listState = rememberLazyListState()

    val speechPlayer = rememberChatSpeechPlayer(
        onUnavailable = {
            scope.launch { snackbarHost.showSnackbar("Text-to-speech is not ready on this device") }
        }
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addAttachments(uris, forceImage = true)
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addAttachments(uris, forceImage = false)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCaptureUri
        pendingCaptureUri = null
        if (captured && uri != null) {
            viewModel.addAttachments(listOf(uri), forceImage = true)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                draftText = if (draftText.isBlank()) spoken else "$draftText $spoken"
            }
        }
    }

    LaunchedEffect(messages.size, uiState.streamingReply?.length, uiState.isLoading) {
        val count = messages.size + if (uiState.isLoading) 1 else 0
        if (count > 0) {
            listState.animateScrollToItem((count - 1).coerceAtLeast(0))
        }
    }

    ToolScaffold(
        title = "AI Chat",
        subtitle = providerLabel,
        isFavorite = isFavorite,
        onBack = {
            speechPlayer.stop()
            onBack()
        },
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost,
        extraActions = {
            IconButton(
                onClick = { showThreadsSheet = true },
                modifier = Modifier.testTag("chat_threads_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Forum,
                    contentDescription = "Saved conversations",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = {
                    speechPlayer.stop()
                    viewModel.startNewChat()
                    scope.launch { snackbarHost.showSnackbar("Started a new chat") }
                },
                modifier = Modifier.testTag("chat_new_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddComment,
                    contentDescription = "New chat",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        bottomBar = {
            AiChatComposerBar(
                inputText = draftText,
                onInputChange = { draftText = it },
                pendingAttachments = uiState.pendingAttachments,
                isAttaching = uiState.isAttaching,
                isLoading = uiState.isLoading,
                isImageGenMode = uiState.isImageGenMode,
                onRemoveAttachment = viewModel::removePendingAttachment,
                onTakePhoto = {
                    runCatching {
                        val (uri, _) = FileUtils.createCameraCaptureUri(context)
                        pendingCaptureUri = uri
                        cameraLauncher.launch(uri)
                    }.onFailure {
                        scope.launch { snackbarHost.showSnackbar("Camera is unavailable on this device") }
                    }
                },
                onPickPhotos = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickFiles = {
                    documentPicker.launch(arrayOf("*/*"))
                },
                onToggleImageMode = viewModel::toggleImageGenMode,
                onStartVoiceInput = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your prompt")
                    }
                    runCatching { voiceLauncher.launch(intent) }.onFailure {
                        scope.launch { snackbarHost.showSnackbar("Voice input is unavailable on this device") }
                    }
                },
                onSend = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val prompt = draftText
                    draftText = ""
                    viewModel.sendMessage(prompt)
                },
                onStopGenerating = {
                    speechPlayer.stop()
                    viewModel.stopGenerating()
                }
            )
        }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (messages.isEmpty() && !uiState.isLoading) {
                item(key = "empty_greeting") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp)
                    ) {
                        GeminiSparkleMark(size = 34.dp)
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "Hello",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 34.sp,
                                lineHeight = 40.sp,
                                fontWeight = FontWeight.SemiBold,
                                brush = geminiAccentBrush()
                            )
                        )
                        Text(
                            text = "How can I help you today?",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(26.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SUGGESTED_PROMPTS.forEach { starter ->
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable {
                                            if (starter.startsWith("Create an image")) {
                                                viewModel.setImageGenMode(true)
                                            }
                                            viewModel.sendMessage(starter)
                                        }
                                ) {
                                    Text(
                                        text = starter,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(messages, key = { _, msg -> msg.id }) { idx, message ->
                val isLastReply = !message.isUser && idx == messages.lastIndex
                GeminiChatMessageRow(
                    message = message,
                    showRegenerate = isLastReply && !uiState.isLoading,
                    isSpeaking = speechPlayer.speakingMessageId == message.id,
                    onToggleSpeak = { speechPlayer.toggle(message.id, message.content) },
                    onCopy = {
                        FileUtils.copyToClipboard(context, "AI Reply", message.content)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch { snackbarHost.showSnackbar("Copied to clipboard") }
                    },
                    onShare = { FileUtils.shareText(context, message.content) },
                    onRegenerate = {
                        speechPlayer.stop()
                        viewModel.regenerateLastResponse()
                    },
                    onSaveGeneratedImage = { path ->
                        scope.launch {
                            val bmp = decodeBitmapFromPath(path)
                            if (bmp != null) {
                                FileUtils.saveBitmapToGallery(context, bmp, "balu_chat_image")
                                    .onSuccess { snackbarHost.showSnackbar(it) }
                                    .onFailure { snackbarHost.showSnackbar("Could not save image") }
                            }
                        }
                    },
                    onShareGeneratedImage = { path ->
                        val file = File(path)
                        if (file.exists()) {
                            FileUtils.shareFile(context, file, "image/png", "Share AI image")
                        }
                    }
                )
            }

            if (!uiState.isLoading && messages.lastOrNull()?.isUser == false) {
                item(key = "fast_reply_bar") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 34.dp)
                            .testTag("chat_fast_reply_row")
                    ) {
                        items(FAST_REPLY_CHIPS, key = { it.first }) { (label, prompt) ->
                            SuggestionChip(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.sendMessage(prompt)
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("fast_reply_${label.lowercase().replace(' ', '_')}")
                            )
                        }
                    }
                }
            }

            if (uiState.isLoading) {
                item(key = "loading_response") {
                    val pulse = rememberInfiniteTransition(label = "ai_pulse")
                    val alpha by pulse.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(700),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "sparkle_alpha"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        GeminiSparkleMark(
                            size = 22.dp,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .alpha(alpha)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val partial = uiState.streamingReply
                            if (partial.isNullOrBlank()) {
                                Text(
                                    text = if (uiState.isGeneratingImage) "Creating image…" else "Thinking…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                MarkdownText(markdown = partial)
                            }
                        }
                    }
                }
            }

            if (uiState.error != null) {
                item(key = "error_card") {
                    ErrorBannerCard(
                        message = uiState.error!!,
                        onRetry = {
                            viewModel.dismissError()
                            if (messages.any { it.isUser }) {
                                viewModel.regenerateLastResponse()
                            }
                        }
                    )
                }
            }
        }
    }

    if (showThreadsSheet) {
        ChatThreadsBottomSheet(
            threads = threads,
            activeThreadId = activeThreadId,
            onDismiss = { showThreadsSheet = false },
            onSelectThread = { id ->
                speechPlayer.stop()
                viewModel.selectThread(id)
            },
            onNewChat = {
                speechPlayer.stop()
                viewModel.startNewChat()
            },
            onDeleteThread = { id ->
                speechPlayer.stop()
                viewModel.deleteThread(id)
            },
            onClearAll = {
                speechPlayer.stop()
                viewModel.clearAllChats()
            }
        )
    }
}
