package com.example.data.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "AiTutorService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

data class GeneratedStudyNote(
    val title: String,
    val englishExplanation: String,
    val teluguExplanation: String,
    val shortAnswer: String,
    val longAnswer: String
)

/**
 * Firebase AI Logic service powering the optional bilingual English & Telugu AI Tutor
 * and On-Demand Study Note Generator using gemini-4-hydrogen (ThinkingLevel.LOW)
 * with automatic split-timeout failover to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 */
class AiTutorService {

    private val tutorSystemInstruction = content {
        text(
            "You are an expert Andhra University (AU) & Indian Undergraduate Degree Tutor. " +
                "Always provide accurate, university exam-oriented explanations. When Telugu is requested or bilingual mode is active, " +
                "write clear natural Telugu script alongside structured English exam points. Never use raw LaTeX dollar signs; use clean readable symbols."
        )
    }

    private fun createTutorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tutorSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTutorModel by lazy {
        createTutorModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackTutorModel by lazy {
        createTutorModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val noteSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Clear chapter or topic title"),
            "englishExplanation" to Schema.string(description = "Structured university-level English concept explanation"),
            "teluguExplanation" to Schema.string(description = "Clear natural Telugu script explanation of the same topic"),
            "shortAnswer" to Schema.string(description = "Crisp 5-mark university short answer"),
            "longAnswer" to Schema.string(description = "Detailed 10-mark university essay answer with headings")
        )
    )

    private fun noteConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = noteSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryNoteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = tutorSystemInstruction,
            generationConfig = noteConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackNoteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = tutorSystemInstruction,
            generationConfig = noteConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streams a bilingual English/Telugu tutor answer in real time.
     */
    suspend fun streamTutorExplanation(
        university: String,
        courseName: String,
        regulation: String,
        semester: Int,
        subjectName: String,
        studentPrompt: String,
        languagePreference: String,
        onPartialUpdate: (String) -> Unit
    ): String {
        val fullPrompt = buildString {
            appendLine("University: $university")
            appendLine("Course: $courseName | Regulation: R$regulation | Semester $semester")
            appendLine("Subject: $subjectName")
            appendLine("Preferred Language Output: $languagePreference")
            appendLine()
            appendLine("Student Question: $studentPrompt")
            appendLine()
            appendLine("Provide an exam-focused explanation with key points, a quick example, and exam writing tips.")
        }

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialUpdate(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    /**
     * Generates a structured bilingual chapter note (English + Telugu + 5M Short + 10M Long answer).
     */
    suspend fun generateStructuredBilingualNote(
        university: String,
        courseName: String,
        regulation: String,
        semester: Int,
        subjectName: String,
        topicPrompt: String
    ): GeneratedStudyNote {
        val prompt = buildString {
            appendLine("Generate comprehensive university exam study notes in JSON format for:")
            appendLine("University: $university | Course: $courseName | Regulation: R$regulation | Semester $semester")
            appendLine("Subject: $subjectName")
            appendLine("Topic: $topicPrompt")
            appendLine("Ensure englishExplanation is clear and academic, teluguExplanation is in clean natural Telugu script, shortAnswer is a 5-mark exam answer, and longAnswer is a structured 10-mark answer.")
        }

        val rawJson = runWithFallback(primaryNoteModel, fallbackNoteModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty note response. Please try again.")
        }

        val obj = JSONObject(rawJson)
        return GeneratedStudyNote(
            title = obj.optString("title", topicPrompt).ifBlank { topicPrompt },
            englishExplanation = obj.optString("englishExplanation", ""),
            teluguExplanation = obj.optString("teluguExplanation", ""),
            shortAnswer = obj.optString("shortAnswer", ""),
            longAnswer = obj.optString("longAnswer", "")
        )
    }
}
