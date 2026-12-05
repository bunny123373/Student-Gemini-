package com.example.services

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.remote.OpenAiChatRequest
import com.example.data.remote.OpenAiClientFactory
import com.example.data.remote.OpenAiMessage
import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatAttachment
import com.example.domain.model.ChatMessage
import com.example.domain.model.HighlightedExamQuestion
import com.example.domain.model.QuestionBankItem
import com.example.domain.model.StudyAnalysisReport
import com.example.domain.repository.SettingsRepository
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

private const val TAG = "AiServiceManager"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class ImageAspectOption(val label: String, val ratio: AspectRatio, val width: Int, val height: Int) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1, 1080, 1080),
    LANDSCAPE("16:9", AspectRatio.LANDSCAPE_16x9, 1280, 720),
    PORTRAIT("9:16", AspectRatio.PORTRAIT_9x16, 1080, 1920),
    CLASSIC("4:3", AspectRatio.LANDSCAPE_4x3, 1200, 900)
}

class AiServiceManager(
    private val settingsRepository: SettingsRepository
) {
    companion object {
        val SUPPORTED_GEMINI_MODELS = listOf(
            "gemini-4-hydrogen",
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash"
        )
        const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
    }

    private fun thinkingLevelForModel(modelName: String): ThinkingLevel = when (modelName) {
        "gemini-3.5-flash-lite" -> ThinkingLevel.MINIMAL
        else -> ThinkingLevel.LOW
    }

    private fun ensureFirebaseInitialized() {
        if (runCatching { FirebaseApp.getInstance() }.isFailure) {
            throw IllegalStateException(
                "Firebase is not initialized in this APK (app/google-services.json was missing when built). " +
                    "Download the APK from AI Studio, add GOOGLE_SERVICES_JSON to GitHub Actions secrets and rebuild, " +
                    "or switch to Custom OpenAI-Compatible API in Settings."
            )
        }
    }

    private fun createGeminiModel(
        modelName: String,
        systemPrompt: String? = null
    ): GenerativeModel {
        ensureFirebaseInitialized()
        val level = thinkingLevelForModel(modelName)
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt?.takeIf { it.isNotBlank() }?.let {
                content { text(it) }
            }
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun checkUsageLimit(settings: AppSettings) {
        if (settings.dailyAiRequestsUsed >= settings.dailyAiRequestLimit) {
            throw IllegalStateException(
                "Daily usage limit (${settings.dailyAiRequestLimit} requests) reached. Reset usage in Settings to continue."
            )
        }
    }

    private suspend fun <T> runGeminiWithFailover(
        preferredModel: String,
        systemPrompt: String? = null,
        block: suspend (GenerativeModel) -> T
    ): T {
        val safePrimaryName = if (preferredModel in SUPPORTED_GEMINI_MODELS) {
            preferredModel
        } else {
            "gemini-4-hydrogen"
        }
        val primary by lazy { createGeminiModel(safePrimaryName, systemPrompt) }
        val fallback by lazy { createGeminiModel("gemini-3.5-flash-lite", systemPrompt) }

        if (safePrimaryName == "gemini-3.5-flash-lite") {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $safePrimaryName timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model $safePrimaryName transient failure; falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamSinglePrompt(
        prompt: String,
        systemInstruction: String? = null,
        onChunk: (String) -> Unit
    ): String {
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)

        val result = when (settings.aiProvider) {
            AiProvider.GEMINI_BUILTIN -> {
                runGeminiWithFailover(
                    preferredModel = settings.geminiModel,
                    systemPrompt = systemInstruction
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            onChunk(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
            }
            AiProvider.CUSTOM_OPENAI -> {
                val messages = buildList {
                    if (!systemInstruction.isNullOrBlank()) {
                        add(OpenAiMessage("system", systemInstruction))
                    }
                    add(OpenAiMessage("user", prompt))
                }
                val text = executeCustomOpenAiRequest(settings, messages)
                onChunk(text)
                text
            }
        }

        if (result.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }
        settingsRepository.incrementDailyUsage()
        return result
    }

    suspend fun streamMultimodalPrompt(
        prompt: String,
        systemInstruction: String? = null,
        attachments: List<ChatAttachment> = emptyList(),
        onChunk: (String) -> Unit
    ): String {
        if (attachments.isEmpty()) {
            return streamSinglePrompt(
                prompt = prompt,
                systemInstruction = systemInstruction,
                onChunk = onChunk
            )
        }
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)

        val result = when (settings.aiProvider) {
            AiProvider.GEMINI_BUILTIN -> {
                val userContent = buildMultimodalUserContent(prompt, attachments)
                runGeminiWithFailover(
                    preferredModel = settings.geminiModel,
                    systemPrompt = systemInstruction
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(userContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            onChunk(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
            }
            AiProvider.CUSTOM_OPENAI -> {
                val augmented = buildTextOnlyAttachmentPrompt(prompt, attachments)
                val messages = buildList {
                    if (!systemInstruction.isNullOrBlank()) {
                        add(OpenAiMessage("system", systemInstruction))
                    }
                    add(OpenAiMessage("user", augmented))
                }
                val text = executeCustomOpenAiRequest(settings, messages)
                onChunk(text)
                text
            }
        }

        if (result.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }
        settingsRepository.incrementDailyUsage()
        return result
    }

    suspend fun generateStructuredQuestionBank(
        departmentCode: String,
        departmentFullName: String,
        subject: String,
        sourceText: String,
        attachments: List<ChatAttachment> = emptyList(),
        count: Int = 5
    ): List<QuestionBankItem> {
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)

        val safeSubject = subject.trim().ifBlank { departmentFullName }
        val promptText = buildString {
            appendLine("Create $count realistic university exam questions with concise structured answers for $departmentFullName.")
            appendLine("Subject / Unit focus: $safeSubject")
            if (sourceText.isNotBlank()) {
                appendLine("Study material / syllabus notes:")
                appendLine(sourceText)
            } else if (attachments.isNotEmpty()) {
                appendLine("Extract and create high-value exam questions directly from the attached study material or question paper.")
            } else {
                appendLine("Cover the most frequently tested university exam concepts for this subject.")
            }
            appendLine("Mix 2 Marks, 5 Marks, and 10 Marks questions. Provide clear Markdown answers.")
        }

        val rawJson = when (settings.aiProvider) {
            AiProvider.GEMINI_BUILTIN -> {
                val questionSchema = Schema.obj(
                    properties = mapOf(
                        "questions" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "question" to Schema.string(description = "University exam question text"),
                                    "marks" to Schema.enumeration(
                                        values = listOf("2 Marks", "5 Marks", "10 Marks", "15 Marks", "Numerical"),
                                        description = "University exam marks weightage"
                                    ),
                                    "difficulty" to Schema.enumeration(
                                        values = listOf("Easy", "Medium", "Hard"),
                                        description = "Difficulty level"
                                    ),
                                    "answer" to Schema.string(description = "Structured exam-ready Markdown answer")
                                )
                            ),
                            description = "List of generated exam questions and model answers"
                        )
                    )
                )

                fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel {
                    ensureFirebaseInitialized()
                    return Firebase.ai.generativeModel(
                        modelName = modelName,
                        generationConfig = generationConfig {
                            responseMimeType = "application/json"
                            responseSchema = questionSchema
                            maxOutputTokens = 8192
                            thinkingConfig = thinkingConfig {
                                thinkingLevel = level
                            }
                        }
                    )
                }

                val safePrimaryName = if (settings.geminiModel in SUPPORTED_GEMINI_MODELS) {
                    settings.geminiModel
                } else {
                    "gemini-4-hydrogen"
                }
                val primaryModel by lazy {
                    createStructuredModel(safePrimaryName, thinkingLevelForModel(safePrimaryName))
                }
                val fallbackModel by lazy {
                    createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
                }
                val userContent = buildMultimodalUserContent(promptText, attachments)

                suspend fun streamFrom(model: GenerativeModel): String {
                    val buf = StringBuilder()
                    model.generateContentStream(userContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buf.append(delta)
                    }
                    return buf.toString()
                }

                if (safePrimaryName == "gemini-3.5-flash-lite") {
                    withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
                } else {
                    try {
                        withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primaryModel) }
                    } catch (e: TimeoutCancellationException) {
                        currentCoroutineContext().ensureActive()
                        Log.w(TAG, "Structured question bank primary timed out; falling back", e)
                        withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (!isTransientFailure(e)) throw e
                        Log.w(TAG, "Structured question bank primary transient failure; falling back", e)
                        withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
                    }
                }
            }
            AiProvider.CUSTOM_OPENAI -> {
                val jsonPrompt = buildTextOnlyAttachmentPrompt(
                    "$promptText\nReturn ONLY valid raw JSON matching: {\"questions\":[{\"question\":\"...\",\"marks\":\"5 Marks\",\"difficulty\":\"Medium\",\"answer\":\"...\"}]}",
                    attachments
                )
                executeCustomOpenAiRequest(
                    settings,
                    listOf(
                        OpenAiMessage("system", "You return strictly valid raw JSON with no markdown fences."),
                        OpenAiMessage("user", jsonPrompt)
                    )
                )
            }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Model returned an empty question bank response.")
        }

        val root = org.json.JSONObject(rawJson)
        val arr = root.getJSONArray("questions")
        val now = System.currentTimeMillis()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val q = obj.optString("question", "").trim()
                if (q.isNotEmpty()) {
                    add(
                        QuestionBankItem(
                            department = departmentCode,
                            subject = subject.trim().ifBlank { departmentCode },
                            question = q,
                            marksLabel = obj.optString("marks", "5 Marks").ifBlank { "5 Marks" },
                            difficulty = obj.optString("difficulty", "Medium").ifBlank { "Medium" },
                            answerMarkdown = obj.optString("answer", "").trim(),
                            isMastered = false,
                            createdAt = now + i
                        )
                    )
                }
            }
        }
        if (items.isEmpty()) {
            throw IllegalStateException("No questions could be extracted. Try adding more study content.")
        }
        settingsRepository.incrementDailyUsage()
        return items
    }

    suspend fun analyzeStudyNotesStructured(
        departmentFullName: String,
        subject: String,
        focusLabel: String,
        notesText: String,
        attachments: List<ChatAttachment> = emptyList()
    ): StudyAnalysisReport {
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)

        val safeSubject = subject.trim().ifBlank { departmentFullName }
        val promptText = buildString {
            appendLine("Analyze the provided study notes, textbook photos, or documents for a university student in $departmentFullName.")
            appendLine("Subject / Unit: $safeSubject")
            appendLine("Analysis Focus: $focusLabel")
            appendLine()
            if (notesText.isNotBlank()) {
                appendLine("Student Notes:")
                appendLine(notesText)
            } else {
                appendLine("Read all text, diagrams, formulas, and topics visible in the attached camera photos or documents carefully.")
            }
            appendLine()
            appendLine("Return a crisp topicTitle, a 2-sentence overview, 5 to 7 concise keyPoints summarizing the core ideas, 4 to 8 keyTerms (definitions/formulas/buzzwords), and 4 to 6 potentialQuestions that are highly likely to appear in university exams with marks, likelihood (High or Medium), whyItMatters, and a concise answerOutline.")
        }

        val rawJson = when (settings.aiProvider) {
            AiProvider.GEMINI_BUILTIN -> {
                val analysisSchema = Schema.obj(
                    properties = mapOf(
                        "topicTitle" to Schema.string(description = "Concise title of the study topic"),
                        "overview" to Schema.string(description = "2-sentence executive summary of the material"),
                        "keyPoints" to Schema.array(
                            items = Schema.string(description = "Concise high-yield revision takeaway"),
                            description = "5 to 7 key summary points"
                        ),
                        "keyTerms" to Schema.array(
                            items = Schema.string(description = "Important keyword, concept, law, or formula"),
                            description = "4 to 8 key terms or formulas"
                        ),
                        "potentialQuestions" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "question" to Schema.string(description = "Likely university exam question"),
                                    "marks" to Schema.enumeration(
                                        values = listOf("2 Marks", "5 Marks", "10 Marks", "15 Marks", "Numerical"),
                                        description = "Expected exam marks pattern"
                                    ),
                                    "likelihood" to Schema.enumeration(
                                        values = listOf("High", "Medium"),
                                        description = "Exam probability level"
                                    ),
                                    "whyItMatters" to Schema.string(description = "Short 1-sentence reason examiners test this"),
                                    "answerOutline" to Schema.string(description = "Structured key points or formula needed to score full marks")
                                )
                            ),
                            description = "4 to 6 highlighted potential exam questions"
                        )
                    )
                )

                fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel {
                    ensureFirebaseInitialized()
                    return Firebase.ai.generativeModel(
                        modelName = modelName,
                        generationConfig = generationConfig {
                            responseMimeType = "application/json"
                            responseSchema = analysisSchema
                            maxOutputTokens = 8192
                            thinkingConfig = thinkingConfig {
                                thinkingLevel = level
                            }
                        }
                    )
                }

                val safePrimaryName = if (settings.geminiModel in SUPPORTED_GEMINI_MODELS) {
                    settings.geminiModel
                } else {
                    "gemini-4-hydrogen"
                }
                val primaryModel by lazy {
                    createModel(safePrimaryName, thinkingLevelForModel(safePrimaryName))
                }
                val fallbackModel by lazy {
                    createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
                }
                val userContent = buildMultimodalUserContent(promptText, attachments)

                suspend fun streamFrom(model: GenerativeModel): String {
                    val buf = StringBuilder()
                    model.generateContentStream(userContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buf.append(delta)
                    }
                    return buf.toString()
                }

                if (safePrimaryName == "gemini-3.5-flash-lite") {
                    withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
                } else {
                    try {
                        withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primaryModel) }
                    } catch (e: TimeoutCancellationException) {
                        currentCoroutineContext().ensureActive()
                        Log.w(TAG, "Study analyzer primary timed out; falling back", e)
                        withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (!isTransientFailure(e)) throw e
                        Log.w(TAG, "Study analyzer primary transient failure; falling back", e)
                        withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
                    }
                }
            }
            AiProvider.CUSTOM_OPENAI -> {
                val jsonPrompt = buildTextOnlyAttachmentPrompt(
                    "$promptText\nReturn ONLY raw JSON matching: {\"topicTitle\":\"...\",\"overview\":\"...\",\"keyPoints\":[\"...\"],\"keyTerms\":[\"...\"],\"potentialQuestions\":[{\"question\":\"...\",\"marks\":\"5 Marks\",\"likelihood\":\"High\",\"whyItMatters\":\"...\",\"answerOutline\":\"...\"}]}",
                    attachments
                )
                executeCustomOpenAiRequest(
                    settings,
                    listOf(
                        OpenAiMessage("system", "You return strictly valid raw JSON with no markdown fences."),
                        OpenAiMessage("user", jsonPrompt)
                    )
                )
            }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty study analysis. Please retry.")
        }

        val cleaned = rawJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val root = org.json.JSONObject(cleaned)

        val keyPointsArr = root.optJSONArray("keyPoints")
        val keyPoints = buildList {
            if (keyPointsArr != null) {
                for (i in 0 until keyPointsArr.length()) {
                    val text = keyPointsArr.optString(i, "").trim()
                    if (text.isNotEmpty()) add(text)
                }
            }
        }

        val keyTermsArr = root.optJSONArray("keyTerms")
        val keyTerms = buildList {
            if (keyTermsArr != null) {
                for (i in 0 until keyTermsArr.length()) {
                    val text = keyTermsArr.optString(i, "").trim()
                    if (text.isNotEmpty()) add(text)
                }
            }
        }

        val qArr = root.optJSONArray("potentialQuestions")
        val questions = buildList {
            if (qArr != null) {
                for (i in 0 until qArr.length()) {
                    val obj = qArr.optJSONObject(i) ?: continue
                    val q = obj.optString("question", "").trim()
                    if (q.isNotEmpty()) {
                        add(
                            HighlightedExamQuestion(
                                question = q,
                                marksLabel = obj.optString("marks", "5 Marks").ifBlank { "5 Marks" },
                                likelihood = obj.optString("likelihood", "High").ifBlank { "High" },
                                whyItMatters = obj.optString("whyItMatters", "").trim(),
                                answerOutline = obj.optString("answerOutline", "").trim()
                            )
                        )
                    }
                }
            }
        }

        if (keyPoints.isEmpty() && questions.isEmpty()) {
            throw IllegalStateException("Could not extract study insights. Please add clearer notes or photo.")
        }

        settingsRepository.incrementDailyUsage()
        return StudyAnalysisReport(
            topicTitle = root.optString("topicTitle", safeSubject).ifBlank { safeSubject },
            overview = root.optString("overview", "").trim(),
            keyPoints = keyPoints,
            keyTerms = keyTerms,
            potentialQuestions = questions
        )
    }

    suspend fun streamChatTurn(
        history: List<ChatMessage>,
        userMessage: String,
        attachments: List<ChatAttachment> = emptyList(),
        onChunk: (String) -> Unit
    ): String {
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)

        val systemPrompt = "You are Balu Tools AI, a concise, accurate, and helpful minimalist productivity assistant. Format responses cleanly with Markdown when useful."
        val effectivePrompt = userMessage.ifBlank {
            if (attachments.size == 1) {
                "Analyze this attached ${if (attachments.first().isImage) "photo" else "file"} (${attachments.first().displayName}) and summarize the key details."
            } else {
                "Analyze these ${attachments.size} attached items and summarize the key details."
            }
        }

        val reply = when (settings.aiProvider) {
            AiProvider.GEMINI_BUILTIN -> {
                val geminiHistory = history.takeLast(20).map { msg ->
                    val historyText = buildString {
                        if (msg.attachments.isNotEmpty()) {
                            append("[Attached: ")
                            append(msg.attachments.joinToString(", ") { it.displayName })
                            append("]\n")
                        }
                        append(msg.content.ifBlank { "(Sent attachments)" })
                    }
                    content(role = if (msg.isUser) "user" else "model") {
                        text(historyText)
                    }
                }
                val userContent = buildMultimodalUserContent(effectivePrompt, attachments)
                runGeminiWithFailover(
                    preferredModel = settings.geminiModel,
                    systemPrompt = systemPrompt
                ) { model ->
                    val chat = model.startChat(history = geminiHistory)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(userContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            onChunk(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
            }
            AiProvider.CUSTOM_OPENAI -> {
                val augmentedPrompt = buildTextOnlyAttachmentPrompt(effectivePrompt, attachments)
                val openAiMessages = buildList {
                    add(OpenAiMessage("system", systemPrompt))
                    history.takeLast(20).forEach { msg ->
                        add(OpenAiMessage(if (msg.isUser) "user" else "assistant", msg.content))
                    }
                    add(OpenAiMessage("user", augmentedPrompt))
                }
                val text = executeCustomOpenAiRequest(settings, openAiMessages)
                onChunk(text)
                text
            }
        }

        if (reply.isBlank()) {
            throw IllegalStateException("Model returned an empty reply. Please retry.")
        }
        settingsRepository.incrementDailyUsage()
        return reply
    }

    private suspend fun buildMultimodalUserContent(
        promptText: String,
        attachments: List<ChatAttachment>
    ) = withContext(Dispatchers.IO) {
        val loadedParts = attachments.mapNotNull { att ->
            val file = File(att.localPath)
            if (!file.exists()) return@mapNotNull null
            att to file
        }
        content(role = "user") {
            loadedParts.forEach { (att, file) ->
                when {
                    att.isImage -> {
                        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                        if (bitmap != null) {
                            image(bitmap)
                        } else {
                            inlineData(file.readBytes(), att.mimeType)
                        }
                    }
                    isReadableTextMime(att.mimeType, att.displayName) -> {
                        val fileText = runCatching { file.readText(Charsets.UTF_8) }
                            .getOrDefault("")
                            .take(100_000)
                        text("Attached file (${att.displayName}):\n```\n$fileText\n```")
                    }
                    else -> {
                        inlineData(file.readBytes(), att.mimeType.ifBlank { "application/octet-stream" })
                    }
                }
            }
            text(promptText)
        }
    }

    private suspend fun buildTextOnlyAttachmentPrompt(
        promptText: String,
        attachments: List<ChatAttachment>
    ): String = withContext(Dispatchers.IO) {
        if (attachments.isEmpty()) return@withContext promptText
        buildString {
            attachments.forEach { att ->
                val file = File(att.localPath)
                if (file.exists() && isReadableTextMime(att.mimeType, att.displayName)) {
                    val content = runCatching { file.readText(Charsets.UTF_8) }
                        .getOrDefault("")
                        .take(40_000)
                    appendLine("Attached file (${att.displayName}):")
                    appendLine(content)
                    appendLine()
                } else {
                    appendLine("[Attached binary file: ${att.displayName} (${att.mimeType}) — switch to Gemini Built-in in Settings for native image/PDF/audio vision]")
                }
            }
            append(promptText)
        }
    }

    private fun isReadableTextMime(mimeType: String, displayName: String): Boolean {
        val lowerMime = mimeType.lowercase()
        if (lowerMime.startsWith("text/") || lowerMime == "application/json" || lowerMime == "application/xml") {
            return true
        }
        val ext = displayName.substringAfterLast('.', "").lowercase()
        return ext in setOf("txt", "md", "markdown", "csv", "json", "xml", "html", "htm", "srt", "log", "kt", "java", "py", "js", "ts", "tsx", "jsx", "c", "cpp", "h", "go", "rs", "yaml", "yml", "sh")
    }

    suspend fun generateImage(
        prompt: String,
        aspectOption: ImageAspectOption = ImageAspectOption.SQUARE
    ): Bitmap {
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)

        val model by lazy {
            ensureFirebaseInitialized()
            Firebase.ai.generativeModel(
                modelName = IMAGE_MODEL_NAME,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.IMAGE)
                    imageConfig = ImageConfig.builder()
                        .setAspectRatio(aspectOption.ratio)
                        .setImageSize(ImageSize.SIZE_1K)
                        .build()
                }
            )
        }

        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(prompt)
            response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
        } ?: throw IllegalStateException(
            "No image was returned by the model. Try a clearer descriptive prompt or verify Firebase Blaze billing for image generation."
        )

        settingsRepository.incrementDailyUsage()
        return bitmap
    }

    suspend fun editImage(
        inputBitmap: Bitmap,
        instruction: String
    ): Bitmap {
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)

        val model by lazy {
            ensureFirebaseInitialized()
            Firebase.ai.generativeModel(
                modelName = IMAGE_MODEL_NAME,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.IMAGE)
                }
            )
        }

        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                content {
                    image(inputBitmap)
                    text(instruction)
                }
            )
            response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
        } ?: throw IllegalStateException("AI image editing did not return an image.")

        settingsRepository.incrementDailyUsage()
        return bitmap
    }

    private suspend fun executeCustomOpenAiRequest(
        settings: AppSettings,
        messages: List<OpenAiMessage>
    ): String {
        if (settings.customApiKey.isBlank()) {
            throw IllegalStateException(
                "Custom API key is not configured. Add your API key in Settings or switch to Gemini (Built-in)."
            )
        }
        val baseUrl = settings.customBaseUrl.ifBlank { "https://api.openai.com/v1/" }
        if (!baseUrl.startsWith("https://") && !baseUrl.startsWith("http://")) {
            throw IllegalArgumentException("Custom API Base URL must start with https:// or http://")
        }
        val timeoutMs = settings.requestTimeoutSeconds * 1000L
        return withTimeout(timeoutMs) {
            val service = OpenAiClientFactory.create(baseUrl, settings.requestTimeoutSeconds.toLong())
            val response = service.createChatCompletion(
                authorization = "Bearer ${settings.customApiKey}",
                request = OpenAiChatRequest(
                    model = settings.customModel.ifBlank { "gpt-4o-mini" },
                    messages = messages
                )
            )
            if (!response.isSuccessful) {
                val errBody = response.errorBody()?.string()?.take(240).orEmpty()
                throw IllegalStateException("API error ${response.code()}: ${errBody.ifBlank { response.message() }}")
            }
            response.body()?.choices?.firstOrNull()?.message?.content
                ?: throw IllegalStateException("Custom provider returned an empty response.")
        }
    }
}
