package com.example.presentation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppContainer
import com.example.core.FileUtils
import com.example.domain.model.ChatAttachment
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatThread
import com.example.domain.model.ToolIds
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.ToolStateRepository
import com.example.services.AiServiceManager
import com.example.services.ImageAspectOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AiViewModels"

sealed interface AiTextUiState {
    data object Idle : AiTextUiState
    data object Loading : AiTextUiState
    data class Streaming(val text: String) : AiTextUiState
    data class Success(val text: String) : AiTextUiState
    data class Error(val message: String) : AiTextUiState
}

sealed interface AiImageUiState {
    data object Idle : AiImageUiState
    data object Loading : AiImageUiState
    data class Success(val bitmap: Bitmap) : AiImageUiState
    data class Error(val message: String) : AiImageUiState
}

data class AiChatUiState(
    val isLoading: Boolean = false,
    val isGeneratingImage: Boolean = false,
    val isImageGenMode: Boolean = false,
    val isAttaching: Boolean = false,
    val pendingAttachments: List<ChatAttachment> = emptyList(),
    val streamingReply: String? = null,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiChatViewModel(
    private val appContext: Context,
    private val aiService: AiServiceManager,
    private val chatRepository: ChatRepository,
    private val toolStateRepository: ToolStateRepository
) : ViewModel() {

    val threads: StateFlow<List<ChatThread>> = chatRepository.threads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeThreadId = MutableStateFlow<Long?>(null)
    val activeThreadId: StateFlow<Long?> = _activeThreadId.asStateFlow()

    val messages: StateFlow<List<ChatMessage>> = _activeThreadId
        .flatMapLatest { threadId ->
            if (threadId == null) flowOf(emptyList())
            else chatRepository.messagesForThread(threadId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(AiChatUiState())
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            val latest = chatRepository.threads.first().firstOrNull()
            if (latest != null && _activeThreadId.value == null) {
                _activeThreadId.value = latest.id
            }
        }
    }

    fun selectThread(threadId: Long) {
        activeJob?.cancel()
        _activeThreadId.value = threadId
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            isGeneratingImage = false,
            streamingReply = null,
            error = null
        )
    }

    fun startNewChat() {
        activeJob?.cancel()
        _activeThreadId.value = null
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            isGeneratingImage = false,
            isImageGenMode = false,
            streamingReply = null,
            error = null
        )
    }

    fun deleteThread(threadId: Long) {
        viewModelScope.launch {
            if (_activeThreadId.value == threadId) {
                activeJob?.cancel()
                _activeThreadId.value = null
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isGeneratingImage = false,
                    streamingReply = null,
                    error = null
                )
            }
            chatRepository.deleteThread(threadId)
        }
    }

    fun toggleImageGenMode() {
        _uiState.value = _uiState.value.copy(
            isImageGenMode = !_uiState.value.isImageGenMode,
            error = null
        )
    }

    fun setImageGenMode(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isImageGenMode = enabled, error = null)
    }

    fun addAttachments(uris: List<Uri>, forceImage: Boolean = false) {
        if (uris.isEmpty()) return
        val existing = _uiState.value.pendingAttachments
        val remainingSlots = (5 - existing.size).coerceAtLeast(0)
        if (remainingSlots == 0) {
            _uiState.value = _uiState.value.copy(error = "You can attach up to 5 items per message.")
            return
        }
        val toImport = uris.take(remainingSlots)
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAttaching = true, error = null)
            val imported = mutableListOf<ChatAttachment>()
            var firstError: String? = null
            for (uri in toImport) {
                FileUtils.copyUriToChatAttachment(appContext, uri, forceImage)
                    .onSuccess { imported.add(it) }
                    .onFailure { err ->
                        Log.e(TAG, "Failed to attach uri=$uri", err)
                        if (firstError == null) {
                            firstError = err.localizedMessage ?: "Unable to attach selected file."
                        }
                    }
            }
            val updated = _uiState.value.pendingAttachments + imported
            _uiState.value = _uiState.value.copy(
                isAttaching = false,
                pendingAttachments = updated,
                error = firstError
            )
        }
    }

    fun removePendingAttachment(attachmentId: String) {
        val current = _uiState.value.pendingAttachments
        val target = current.firstOrNull { it.id == attachmentId }
        if (target != null) {
            FileUtils.deleteAttachmentFile(target.localPath)
        }
        _uiState.value = _uiState.value.copy(
            pendingAttachments = current.filterNot { it.id == attachmentId }
        )
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        val attachments = _uiState.value.pendingAttachments
        if ((trimmed.isEmpty() && attachments.isEmpty()) || _uiState.value.isLoading) return

        val explicitSlashImage = trimmed.startsWith("/image ", ignoreCase = true)
        val shouldGenerateImage = _uiState.value.isImageGenMode || explicitSlashImage
        val effectivePrompt = if (explicitSlashImage) {
            trimmed.removePrefix("/image ").removePrefix("/IMAGE ").trim()
        } else {
            trimmed
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            val priorHistory = messages.value
            val threadTitle = (effectivePrompt.ifBlank {
                attachments.firstOrNull()?.displayName ?: "New chat"
            }).take(42)

            val threadId = _activeThreadId.value ?: chatRepository.createThread(threadTitle).also {
                _activeThreadId.value = it
            }

            if (priorHistory.isEmpty()) {
                chatRepository.updateThread(threadId, title = threadTitle)
            }

            chatRepository.insertMessage(
                threadId = threadId,
                isUser = true,
                content = trimmed,
                attachments = attachments
            )
            _uiState.value = AiChatUiState(
                isLoading = true,
                isGeneratingImage = shouldGenerateImage,
                isImageGenMode = false,
                pendingAttachments = emptyList(),
                streamingReply = null,
                error = null
            )

            try {
                if (shouldGenerateImage) {
                    val promptForImage = effectivePrompt.ifBlank { "Create a clean minimalist illustration" }
                    val sourcePhoto = attachments.firstOrNull { it.isImage }
                    val resultBitmap = if (sourcePhoto != null) {
                        val decoded = withContext(Dispatchers.IO) {
                            BitmapFactory.decodeFile(sourcePhoto.localPath)
                        }
                        if (decoded != null) {
                            aiService.editImage(inputBitmap = decoded, instruction = promptForImage)
                        } else {
                            aiService.generateImage(prompt = promptForImage, aspectOption = ImageAspectOption.SQUARE)
                        }
                    } else {
                        aiService.generateImage(prompt = promptForImage, aspectOption = ImageAspectOption.SQUARE)
                    }
                    val savedPath = FileUtils.saveChatGeneratedBitmap(appContext, resultBitmap)
                    val caption = if (sourcePhoto != null) {
                        "Here is your edited image."
                    } else {
                        "Here is the image I created for \"$promptForImage\"."
                    }
                    chatRepository.insertMessage(
                        threadId = threadId,
                        isUser = false,
                        content = caption,
                        generatedImagePath = savedPath
                    )
                    toolStateRepository.recordHistory(
                        toolId = ToolIds.AI_CHAT,
                        toolName = "AI Chat",
                        summary = "Image: ${promptForImage.take(56)}"
                    )
                } else {
                    val reply = aiService.streamChatTurn(
                        history = priorHistory,
                        userMessage = trimmed,
                        attachments = attachments,
                        onChunk = { accumulated ->
                            _uiState.value = _uiState.value.copy(
                                isLoading = true,
                                streamingReply = accumulated,
                                error = null
                            )
                        }
                    )
                    chatRepository.insertMessage(
                        threadId = threadId,
                        isUser = false,
                        content = reply
                    )
                    val historySummary = trimmed.ifBlank {
                        attachments.joinToString(", ") { it.displayName }
                    }
                    toolStateRepository.recordHistory(
                        toolId = ToolIds.AI_CHAT,
                        toolName = "AI Chat",
                        summary = historySummary.take(64)
                    )
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isGeneratingImage = false,
                    streamingReply = null,
                    error = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat request timed out", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isGeneratingImage = false,
                    streamingReply = null,
                    error = "Request timed out. Check your connection or retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat request failed", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isGeneratingImage = false,
                    streamingReply = null,
                    error = e.localizedMessage ?: "Unable to get a response right now."
                )
            }
        }
    }

    fun regenerateLastResponse() {
        val threadId = _activeThreadId.value ?: return
        val current = messages.value
        if (current.isEmpty() || _uiState.value.isLoading) return

        val lastUserIndex = current.indexOfLast { it.isUser }
        if (lastUserIndex < 0) return
        val lastUserMsg = current[lastUserIndex]
        val trailingAiMessages = current.drop(lastUserIndex + 1).filterNot { it.isUser }
        val wasImageReply = trailingAiMessages.any { !it.generatedImagePath.isNullOrBlank() } ||
            lastUserMsg.content.startsWith("/image ", ignoreCase = true)
        val priorHistory = current.take(lastUserIndex)

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            trailingAiMessages.forEach { chatRepository.deleteMessage(it.id) }
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isGeneratingImage = wasImageReply,
                streamingReply = null,
                error = null
            )
            try {
                if (wasImageReply) {
                    val promptForImage = lastUserMsg.content
                        .removePrefix("/image ").removePrefix("/IMAGE ").trim()
                        .ifBlank { "Create a clean minimalist illustration" }
                    val sourcePhoto = lastUserMsg.attachments.firstOrNull { it.isImage }
                    val bitmap = if (sourcePhoto != null) {
                        val decoded = withContext(Dispatchers.IO) {
                            BitmapFactory.decodeFile(sourcePhoto.localPath)
                        }
                        if (decoded != null) {
                            aiService.editImage(decoded, promptForImage)
                        } else {
                            aiService.generateImage(promptForImage)
                        }
                    } else {
                        aiService.generateImage(promptForImage)
                    }
                    val savedPath = FileUtils.saveChatGeneratedBitmap(appContext, bitmap)
                    chatRepository.insertMessage(
                        threadId = threadId,
                        isUser = false,
                        content = "Here is a regenerated image for \"$promptForImage\".",
                        generatedImagePath = savedPath
                    )
                } else {
                    val reply = aiService.streamChatTurn(
                        history = priorHistory,
                        userMessage = lastUserMsg.content,
                        attachments = lastUserMsg.attachments,
                        onChunk = { accumulated ->
                            _uiState.value = _uiState.value.copy(
                                isLoading = true,
                                streamingReply = accumulated,
                                error = null
                            )
                        }
                    )
                    chatRepository.insertMessage(
                        threadId = threadId,
                        isUser = false,
                        content = reply
                    )
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isGeneratingImage = false,
                    streamingReply = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Regenerate timed out", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isGeneratingImage = false,
                    streamingReply = null,
                    error = "Regeneration timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Regenerate failed", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isGeneratingImage = false,
                    streamingReply = null,
                    error = e.localizedMessage ?: "Failed to regenerate response."
                )
            }
        }
    }

    fun stopGenerating() {
        val partial = _uiState.value.streamingReply?.trim()
        val threadId = _activeThreadId.value
        activeJob?.cancel()
        activeJob = null
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            isGeneratingImage = false,
            streamingReply = null
        )
        if (!partial.isNullOrBlank() && threadId != null) {
            viewModelScope.launch {
                chatRepository.insertMessage(
                    threadId = threadId,
                    isUser = false,
                    content = partial
                )
            }
        }
    }

    fun clearChat() {
        val currentId = _activeThreadId.value
        activeJob?.cancel()
        viewModelScope.launch {
            if (currentId != null) {
                chatRepository.deleteThread(currentId)
            }
            _activeThreadId.value = null
            _uiState.value = AiChatUiState()
        }
    }

    fun clearAllChats() {
        activeJob?.cancel()
        viewModelScope.launch {
            chatRepository.clearAllChats()
            FileUtils.clearChatAttachments(appContext)
            _activeThreadId.value = null
            _uiState.value = AiChatUiState()
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AiChatViewModel(
                    appContext = container.applicationContext,
                    aiService = container.aiServiceManager,
                    chatRepository = container.chatRepository,
                    toolStateRepository = container.toolStateRepository
                )
            }
        }
    }
}

class AiTextToolViewModel(
    private val aiService: AiServiceManager,
    private val toolStateRepository: ToolStateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AiTextUiState>(AiTextUiState.Idle)
    val uiState: StateFlow<AiTextUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastToolId: String = ""
    private var lastToolName: String = ""
    private var lastPrompt: String = ""
    private var lastSystemPrompt: String? = null
    private var lastSummary: String = ""

    fun generate(
        toolId: String,
        toolName: String,
        prompt: String,
        systemInstruction: String?,
        historySummary: String
    ) {
        if (prompt.isBlank()) {
            _uiState.value = AiTextUiState.Error("Please enter some input first.")
            return
        }
        lastToolId = toolId
        lastToolName = toolName
        lastPrompt = prompt
        lastSystemPrompt = systemInstruction
        lastSummary = historySummary

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = AiTextUiState.Loading
            try {
                val fullText = aiService.streamSinglePrompt(
                    prompt = prompt,
                    systemInstruction = systemInstruction,
                    onChunk = { accumulated ->
                        _uiState.value = AiTextUiState.Streaming(accumulated)
                    }
                )
                _uiState.value = AiTextUiState.Success(fullText)
                toolStateRepository.recordHistory(
                    toolId = toolId,
                    toolName = toolName,
                    summary = historySummary.take(64)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI tool $toolId timed out", e)
                _uiState.value = AiTextUiState.Error("Generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI tool $toolId failed", e)
                _uiState.value = AiTextUiState.Error(
                    e.localizedMessage ?: "Generation failed. Please check your connection or AI settings."
                )
            }
        }
    }

    fun retry() {
        if (lastPrompt.isNotBlank()) {
            generate(lastToolId, lastToolName, lastPrompt, lastSystemPrompt, lastSummary)
        }
    }

    fun reset() {
        activeJob?.cancel()
        _uiState.value = AiTextUiState.Idle
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AiTextToolViewModel(
                    aiService = container.aiServiceManager,
                    toolStateRepository = container.toolStateRepository
                )
            }
        }
    }
}

class AiImageViewModel(
    private val aiService: AiServiceManager,
    private val toolStateRepository: ToolStateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AiImageUiState>(AiImageUiState.Idle)
    val uiState: StateFlow<AiImageUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun generateImage(prompt: String, aspect: ImageAspectOption) {
        if (prompt.isBlank()) {
            _uiState.value = AiImageUiState.Error("Describe the image you want to generate.")
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = AiImageUiState.Loading
            try {
                val bitmap = aiService.generateImage(prompt = prompt, aspectOption = aspect)
                _uiState.value = AiImageUiState.Success(bitmap)
                toolStateRepository.recordHistory(
                    toolId = ToolIds.AI_IMAGE_GEN,
                    toolName = "AI Image Generator",
                    summary = prompt.take(64)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _uiState.value = AiImageUiState.Error("Image generation timed out after 60 seconds. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _uiState.value = AiImageUiState.Error(
                    e.localizedMessage ?: "Unable to generate image."
                )
            }
        }
    }

    fun reset() {
        activeJob?.cancel()
        _uiState.value = AiImageUiState.Idle
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AiImageViewModel(
                    aiService = container.aiServiceManager,
                    toolStateRepository = container.toolStateRepository
                )
            }
        }
    }
}
