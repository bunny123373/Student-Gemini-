package com.example.services

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.BuildConfig
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatAttachment
import com.example.domain.model.ChatMessage
import com.example.domain.model.HighlightedExamQuestion
import com.example.domain.model.QuestionBankItem
import com.example.domain.model.StudyAnalysisReport
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

private const val IMAGE_TIMEOUT_MS = 120_000L
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

enum class ImageAspectOption(
    val label: String,
    val sizeSpec: String,
    val width: Int,
    val height: Int
) {
    SQUARE("1:1", "1024x1024", 1024, 1024),
    LANDSCAPE("16:9", "1536x1024", 1280, 720),
    PORTRAIT("9:16", "1024x1536", 1080, 1920),
    CLASSIC("4:3", "1536x1024", 1200, 900)
}

class AiServiceManager(
    private val settingsRepository: SettingsRepository
) {
    @Volatile
    private var cachedFreeModels: List<String> = emptyList()

    private val baseHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .retryOnConnectionFailure(true)
            .connectTimeout(12L, TimeUnit.SECONDS)
            .readTimeout(45L, TimeUnit.SECONDS)
            .writeTimeout(30L, TimeUnit.SECONDS)
            .build()
    }

    companion object {
        const val XKIRO_BASE_URL = "https://api.xkiro.com/v1"
        const val XKIRO_DEFAULT_FREE_MODEL = "deepseek/deepseek-v4.1-flash:free"
        const val XKIRO_FREE_IMAGE_MODEL = "sensenova/sensenova-u1.5-lite"

        val FALLBACK_FREE_XKIRO_MODELS = listOf(
            "deepseek/deepseek-v4.1-flash:free",
            "qwen/qwen3.7-max:free"
        )

        fun hasBuiltInXkiroKey(): Boolean =
            BuildConfig.XKIRO_API_KEY.isNotBlank() &&
                BuildConfig.XKIRO_API_KEY != "XKIRO_API_KEY_DEFAULT_VALUE"
    }

    private fun buildClient(timeoutSeconds: Long): OkHttpClient =
        baseHttpClient.newBuilder()
            .connectTimeout(12L.coerceAtMost(timeoutSeconds), TimeUnit.SECONDS)
            .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .build()

    private suspend fun checkUsageLimit(settings: AppSettings) {
        if (settings.dailyAiRequestsUsed >= settings.dailyAiRequestLimit) {
            throw IllegalStateException(
                "Daily usage limit (${settings.dailyAiRequestLimit} requests) reached. Reset usage in Settings to continue."
            )
        }
    }

    private fun resolveXkiroApiKey(settings: AppSettings): String {
        val userKey = settings.xkiroApiKey.trim()
        if (userKey.isNotEmpty()) return userKey
        return if (hasBuiltInXkiroKey()) BuildConfig.XKIRO_API_KEY.trim() else ""
    }

    private fun requireApiKey(settings: AppSettings): String {
        val key = resolveXkiroApiKey(settings)
        if (key.isBlank()) {
            throw IllegalStateException(
                "xKiro API key is not configured. Add XKIRO_API_KEY in AI Studio Secrets or enter your xKiro API key in Settings."
            )
        }
        return key
    }

    /**
     * Fetches the live catalog from xKiro (`GET /v1/models`) and filters strictly
     * to free ($0) chat models so paid models are never exposed or invoked.
     */
    suspend fun fetchFreeModels(forceRefresh: Boolean = false): List<String> {
        if (!forceRefresh && cachedFreeModels.isNotEmpty()) {
            return cachedFreeModels
        }
        val settings = settingsRepository.settings.first()
        val apiKey = resolveXkiroApiKey(settings)

        val fetched = runCatching {
            withTimeout(15_000L) {
                withContext(Dispatchers.IO) {
                    val client = buildClient(15L)
                    val reqBuilder = Request.Builder()
                        .url("$XKIRO_BASE_URL/models")
                        .get()
                    if (apiKey.isNotBlank()) {
                        reqBuilder.header("Authorization", "Bearer $apiKey")
                    }
                    client.newCall(reqBuilder.build()).execute().use { resp ->
                        if (!resp.isSuccessful) return@use emptyList<String>()
                        val body = resp.body?.string().orEmpty()
                        parseFreeChatModelIds(body)
                    }
                }
            }
        }.getOrDefault(emptyList())

        val result = if (fetched.isNotEmpty()) fetched else FALLBACK_FREE_XKIRO_MODELS
        if (fetched.isNotEmpty()) {
            cachedFreeModels = fetched
        }
        return result
    }

    private fun parseFreeChatModelIds(rawJson: String): List<String> {
        if (rawJson.isBlank()) return emptyList()
        val root = JSONObject(rawJson)
        val data = root.optJSONArray("data") ?: return emptyList()
        val freeModels = LinkedHashSet<String>()

        for (i in 0 until data.length()) {
            val obj = data.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").trim()
            if (id.isBlank()) continue

            val modality = obj.optString("modality", "").lowercase()
            if (modality == "image" || modality == "audio" || modality == "embedding") continue
            val archModality = obj.optJSONObject("architecture")?.optString("modality", "").orEmpty().lowercase()
            if (archModality.startsWith("image") || archModality == "text->image") continue

            if (isFreeModelEntry(id, obj)) {
                freeModels.add(id)
            }
        }
        return freeModels.toList()
    }

    private fun isFreeModelEntry(id: String, obj: JSONObject): Boolean {
        if (id.endsWith(":free", ignoreCase = true)) return true
        if (obj.optBoolean("free", false) || obj.optBoolean("is_free", false)) return true

        val tier = obj.optString("tier", "").lowercase()
        if (tier == "free") return true

        val pricing = obj.optJSONObject("pricing") ?: return false
        val promptPrice = parsePriceValue(pricing, "prompt", "input", "input_per_1m", "prompt_per_1m")
        val completionPrice = parsePriceValue(pricing, "completion", "output", "output_per_1m", "completion_per_1m")
        return promptPrice != null && completionPrice != null && promptPrice == 0.0 && completionPrice == 0.0
    }

    private fun parsePriceValue(pricing: JSONObject, vararg keys: String): Double? {
        for (key in keys) {
            if (!pricing.has(key) || pricing.isNull(key)) continue
            val raw = pricing.opt(key)
            val parsed = when (raw) {
                is Number -> raw.toDouble()
                is String -> raw.trim().removePrefix("$").toDoubleOrNull()
                else -> null
            }
            if (parsed != null) return parsed
        }
        return null
    }

    suspend fun streamSinglePrompt(
        prompt: String,
        systemInstruction: String? = null,
        onChunk: (String) -> Unit
    ): String {
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)

        val messages = JSONArray().apply {
            if (!systemInstruction.isNullOrBlank()) {
                put(textMessage("system", systemInstruction))
            }
            put(textMessage("user", prompt))
        }
        val text = executeChatCompletion(settings, messages, onChunk = onChunk)
        settingsRepository.incrementDailyUsage()
        return text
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

        val userMessage = buildMultimodalUserMessage(prompt, attachments)
        val messages = JSONArray().apply {
            if (!systemInstruction.isNullOrBlank()) {
                put(textMessage("system", systemInstruction))
            }
            put(userMessage)
        }
        val text = executeChatCompletion(settings, messages, onChunk = onChunk)
        settingsRepository.incrementDailyUsage()
        return text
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
            appendLine()
            appendLine("Return ONLY valid raw JSON matching: {\"questions\":[{\"question\":\"...\",\"marks\":\"5 Marks\",\"difficulty\":\"Medium\",\"answer\":\"...\"}]}")
        }

        val userMessage = buildMultimodalUserMessage(promptText, attachments)
        val messages = JSONArray().apply {
            put(textMessage("system", "You return strictly valid raw JSON with no markdown fences or extra commentary."))
            put(userMessage)
        }
        val rawJson = executeChatCompletion(settings, messages)
        val root = JSONObject(extractJsonObject(rawJson))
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
            appendLine("Return ONLY raw JSON matching: {\"topicTitle\":\"...\",\"overview\":\"...\",\"keyPoints\":[\"...\"],\"keyTerms\":[\"...\"],\"potentialQuestions\":[{\"question\":\"...\",\"marks\":\"5 Marks\",\"likelihood\":\"High\",\"whyItMatters\":\"...\",\"answerOutline\":\"...\"}]}")
        }

        val userMessage = buildMultimodalUserMessage(promptText, attachments)
        val messages = JSONArray().apply {
            put(textMessage("system", "You return strictly valid raw JSON with no markdown fences or extra commentary."))
            put(userMessage)
        }
        val rawJson = executeChatCompletion(settings, messages)
        val root = JSONObject(extractJsonObject(rawJson))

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

        val messages = JSONArray().apply {
            put(textMessage("system", systemPrompt))
            history.takeLast(12).forEach { msg ->
                val historyText = buildString {
                    if (msg.attachments.isNotEmpty()) {
                        append("[Attached: ")
                        append(msg.attachments.joinToString(", ") { it.displayName })
                        append("]\n")
                    }
                    append(msg.content.ifBlank { "(Sent attachments)" })
                }
                put(textMessage(if (msg.isUser) "user" else "assistant", historyText))
            }
            put(buildMultimodalUserMessage(effectivePrompt, attachments))
        }

        val reply = executeChatCompletion(settings, messages, onChunk = onChunk)
        settingsRepository.incrementDailyUsage()
        return reply
    }

    suspend fun generateImage(
        prompt: String,
        aspectOption: ImageAspectOption = ImageAspectOption.SQUARE
    ): Bitmap {
        val settings = settingsRepository.settings.first()
        checkUsageLimit(settings)
        val apiKey = requireApiKey(settings)

        val payload = JSONObject().apply {
            put("model", XKIRO_FREE_IMAGE_MODEL)
            put("prompt", prompt)
            put("n", 1)
            put("size", aspectOption.sizeSpec)
        }

        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                val client = buildClient(45L)
                val request = Request.Builder()
                    .url("$XKIRO_BASE_URL/images/generations")
                    .header("Authorization", "Bearer $apiKey")
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                val responseJson = client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException(formatApiError("xKiro Free Image API", response.code, body, response.message))
                    }
                    JSONObject(body)
                }

                resolveImageJobToBitmap(client, apiKey, responseJson)
            }
        }

        settingsRepository.incrementDailyUsage()
        return bitmap
    }

    private suspend fun resolveFreeModelForRequest(settings: AppSettings): String {
        val candidate = settings.xkiroModel.trim()
        // Fast path: avoid a blocking pre-flight /v1/models request when we already have a verified free model.
        if (candidate.endsWith(":free", ignoreCase = true) || candidate in cachedFreeModels) {
            return candidate
        }
        val liveFree = fetchFreeModels(forceRefresh = false)
        if (candidate.isNotBlank() && candidate in liveFree) {
            return candidate
        }
        val selected = liveFree.firstOrNull() ?: XKIRO_DEFAULT_FREE_MODEL
        if (selected != settings.xkiroModel) {
            settingsRepository.setXkiroModel(selected)
        }
        return selected
    }

    private suspend fun executeChatCompletion(
        settings: AppSettings,
        messages: JSONArray,
        onChunk: ((String) -> Unit)? = null
    ): String {
        val apiKey = requireApiKey(settings)
        val timeoutSec = settings.requestTimeoutSeconds.toLong().coerceIn(15L, 90L)
        val primaryModel = resolveFreeModelForRequest(settings)

        val firstAttempt = sendChatRequest(apiKey, primaryModel, messages, timeoutSec, onChunk)
        if (firstAttempt.isSuccess) {
            return firstAttempt.getOrThrow()
        }

        val error = firstAttempt.exceptionOrNull()
        val shouldRetryWithLiveFree = error is HttpApiException && error.code in setOf(402, 403, 404, 429, 503)
        if (shouldRetryWithLiveFree) {
            val freshFreeModels = fetchFreeModels(forceRefresh = true)
            val fallbackModel = freshFreeModels.firstOrNull { it != primaryModel }
            if (fallbackModel != null) {
                val retryAttempt = sendChatRequest(apiKey, fallbackModel, messages, timeoutSec, onChunk)
                if (retryAttempt.isSuccess) {
                    settingsRepository.setXkiroModel(fallbackModel)
                    return retryAttempt.getOrThrow()
                }
            }
        }

        throw error ?: IllegalStateException("xKiro free model request failed.")
    }

    private suspend fun sendChatRequest(
        apiKey: String,
        model: String,
        messages: JSONArray,
        timeoutSec: Long,
        onChunk: ((String) -> Unit)?
    ): Result<String> = runCatching {
        val useStream = onChunk != null
        withTimeout(timeoutSec * 1000L) {
            withContext(Dispatchers.IO) {
                val payload = JSONObject().apply {
                    put("model", model)
                    put("messages", messages)
                    put("temperature", 0.7)
                    if (useStream) {
                        put("stream", true)
                    }
                }
                val client = buildClient(timeoutSec)
                val reqBuilder = Request.Builder()
                    .url("$XKIRO_BASE_URL/chat/completions")
                    .header("Authorization", "Bearer $apiKey")
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                if (useStream) {
                    reqBuilder.header("Accept", "text/event-stream")
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        val rawBody = response.body?.string().orEmpty()
                        throw HttpApiException(
                            code = response.code,
                            message = formatApiError("xKiro API ($model)", response.code, rawBody, response.message)
                        )
                    }

                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if (useStream && contentType.contains("text/event-stream")) {
                        val buffer = StringBuilder()
                        var lastEmitTime = 0L
                        val reader = response.body?.charStream()?.buffered()
                            ?: throw IllegalStateException("xKiro API returned an empty stream.")

                        reader.use { br ->
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val line = br.readLine() ?: break
                                val trimmed = line.trim()
                                if (!trimmed.startsWith("data:")) continue
                                val data = trimmed.removePrefix("data:").trim()
                                if (data.isEmpty() || data == "[DONE]") break

                                val deltaText = extractStreamDeltaText(data)
                                if (deltaText.isNotEmpty()) {
                                    buffer.append(deltaText)
                                    val now = System.currentTimeMillis()
                                    if (lastEmitTime == 0L || now - lastEmitTime >= 35L) {
                                        lastEmitTime = now
                                        onChunk?.invoke(buffer.toString())
                                    }
                                }
                            }
                        }

                        val finalText = buffer.toString()
                        if (finalText.isBlank()) {
                            throw IllegalStateException("xKiro API returned an empty response. Please try again.")
                        }
                        onChunk?.invoke(finalText)
                        return@withContext finalText
                    }

                    val rawBody = response.body?.string().orEmpty()
                    val root = JSONObject(rawBody)
                    val choices = root.optJSONArray("choices")
                    val firstMsg = choices?.optJSONObject(0)?.optJSONObject("message")
                    val content = extractMessageText(firstMsg)
                    if (content.isBlank()) {
                        throw IllegalStateException("xKiro API returned an empty response. Please try again.")
                    }
                    onChunk?.invoke(content)
                    content
                }
            }
        }
    }

    private fun extractStreamDeltaText(jsonPayload: String): String {
        val obj = runCatching { JSONObject(jsonPayload) }.getOrNull() ?: return ""
        val firstChoice = obj.optJSONArray("choices")?.optJSONObject(0) ?: return ""
        val delta = firstChoice.optJSONObject("delta")
        if (delta != null) {
            val content = delta.opt("content")
            if (content is String && content.isNotEmpty()) return content
            if (content is JSONArray) {
                return buildString {
                    for (i in 0 until content.length()) {
                        val text = content.optJSONObject(i)?.optString("text", "").orEmpty()
                        if (text.isNotEmpty()) append(text)
                    }
                }
            }
        }
        val msg = firstChoice.optJSONObject("message")
        return extractMessageText(msg)
    }

    private suspend fun resolveImageJobToBitmap(
        client: OkHttpClient,
        apiKey: String,
        initialJson: JSONObject
    ): Bitmap {
        extractBitmapFromImageData(client, initialJson)?.let { return it }

        val jobId = initialJson.optString("id", "").ifBlank {
            initialJson.optString("job_id", "")
        }
        if (jobId.isBlank()) {
            throw IllegalStateException("xKiro Image API did not return an image or job ID.")
        }

        var waitMs = 2_000L
        while (true) {
            currentCoroutineContext().ensureActive()
            delay(waitMs)
            waitMs = (waitMs * 3 / 2).coerceAtMost(8_000L)

            val pollRequest = Request.Builder()
                .url("$XKIRO_BASE_URL/images/generations/$jobId")
                .header("Authorization", "Bearer $apiKey")
                .get()
                .build()

            val jobJson = client.newCall(pollRequest).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatApiError("xKiro Image Job", response.code, body, response.message))
                }
                JSONObject(body)
            }

            val status = jobJson.optString("status", "").lowercase()
            if (status == "failed" || status == "blocked" || status == "cancelled" || status == "error") {
                val errMsg = jobJson.optJSONObject("error")?.optString("message").orEmpty()
                throw IllegalStateException(errMsg.ifBlank { "Image generation $status." })
            }
            if (status == "succeeded" || status == "completed" || jobJson.has("data")) {
                extractBitmapFromImageData(client, jobJson)?.let { return it }
                if (status == "succeeded" || status == "completed") {
                    throw IllegalStateException("Image job completed without image data.")
                }
            }
        }
    }

    private fun extractBitmapFromImageData(client: OkHttpClient, json: JSONObject): Bitmap? {
        val data = json.optJSONArray("data") ?: return null
        if (data.length() == 0) return null
        val first = data.optJSONObject(0) ?: return null

        val b64 = first.optString("b64_json", "")
        if (b64.isNotBlank()) {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }

        val url = first.optString("url", "")
        if (url.isNotBlank()) {
            val downloadReq = Request.Builder().url(url).get().build()
            client.newCall(downloadReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Failed to download generated image (HTTP ${resp.code}).")
                }
                val bytes = resp.body?.bytes() ?: return null
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
        return null
    }

    private fun textMessage(role: String, content: String): JSONObject =
        JSONObject().apply {
            put("role", role)
            put("content", content)
        }

    private suspend fun buildMultimodalUserMessage(
        promptText: String,
        attachments: List<ChatAttachment>
    ): JSONObject = withContext(Dispatchers.IO) {
        if (attachments.isEmpty()) {
            return@withContext textMessage("user", promptText)
        }

        val imageParts = mutableListOf<JSONObject>()
        val textPrefix = StringBuilder()

        attachments.forEach { att ->
            val file = File(att.localPath)
            if (!file.exists()) return@forEach
            when {
                att.isImage -> {
                    val dataUrl = encodeImageFileAsDataUrl(file)
                    if (dataUrl != null) {
                        imageParts.add(
                            JSONObject().apply {
                                put("type", "image_url")
                                put(
                                    "image_url",
                                    JSONObject().apply {
                                        put("url", dataUrl)
                                    }
                                )
                            }
                        )
                    }
                }
                isReadableTextMime(att.mimeType, att.displayName) -> {
                    val content = runCatching { file.readText(Charsets.UTF_8) }
                        .getOrDefault("")
                        .take(40_000)
                    textPrefix.appendLine("Attached file (${att.displayName}):")
                    textPrefix.appendLine(content)
                    textPrefix.appendLine()
                }
                else -> {
                    textPrefix.appendLine("[Attached file: ${att.displayName} (${att.mimeType})]")
                }
            }
        }

        val combinedText = buildString {
            if (textPrefix.isNotEmpty()) append(textPrefix)
            append(promptText)
        }

        if (imageParts.isEmpty()) {
            return@withContext textMessage("user", combinedText)
        }

        val contentArray = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("type", "text")
                    put("text", combinedText)
                }
            )
            imageParts.forEach { put(it) }
        }
        JSONObject().apply {
            put("role", "user")
            put("content", contentArray)
        }
    }

    private fun encodeImageFileAsDataUrl(file: File): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1280 || bounds.outHeight / sampleSize > 1280) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val bytes = ByteArrayOutputStream().use { baos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            baos.toByteArray()
        }
        bitmap.recycle()
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$encoded"
    }

    private fun extractMessageText(messageObj: JSONObject?): String {
        if (messageObj == null) return ""
        val raw = messageObj.opt("content") ?: return ""
        return when (raw) {
            is String -> raw
            is JSONArray -> buildString {
                for (i in 0 until raw.length()) {
                    val part = raw.optJSONObject(i)
                    val text = part?.optString("text", "").orEmpty()
                    if (text.isNotEmpty()) append(text)
                }
            }
            else -> raw.toString()
        }
    }

    private fun extractJsonObject(raw: String): String {
        val stripped = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        return if (start >= 0 && end > start) {
            stripped.substring(start, end + 1)
        } else {
            stripped
        }
    }

    private fun formatApiError(prefix: String, code: Int, body: String, fallbackMessage: String): String {
        val parsed = runCatching {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
        val detail = parsed ?: body.take(240).ifBlank { fallbackMessage }
        return "$prefix error $code: $detail"
    }

    private fun isReadableTextMime(mimeType: String, displayName: String): Boolean {
        val lowerMime = mimeType.lowercase()
        if (lowerMime.startsWith("text/") || lowerMime == "application/json" || lowerMime == "application/xml") {
            return true
        }
        val ext = displayName.substringAfterLast('.', "").lowercase()
        return ext in setOf(
            "txt", "md", "markdown", "csv", "json", "xml", "html", "htm", "srt", "log",
            "kt", "java", "py", "js", "ts", "tsx", "jsx", "c", "cpp", "h", "go", "rs", "yaml", "yml", "sh"
        )
    }

    private class HttpApiException(val code: Int, message: String) : IllegalStateException(message)
}
