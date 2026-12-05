package com.example.data.firebase

import android.util.Log
import com.example.domain.model.MockQuestion
import com.example.domain.model.MockTestDoc
import com.example.domain.model.QuestionPaperDoc
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import org.json.JSONArray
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

data class GeneratedStarQuestion(
    val unitNumber: Int,
    val starRating: Int,
    val marks: Int,
    val question: String,
    val answerEnglish: String,
    val answerTelugu: String,
    val examTip: String
)

data class SolvedPaperQa(
    val section: String, // "A" (5M) or "B" (10M)
    val marks: Int,
    val question: String,
    val answerEnglish: String,
    val answerTelugu: String
)

data class DoubtChatMessage(
    val isUser: Boolean,
    val text: String
)

/**
 * Live Firebase AI Logic service powering ALL zero-mock SIA Exam Ready AI workflows:
 * - Multi-turn contextual Ask AI Doubt Solver (streaming)
 * - Live Star Qs (3-5 star LMR) structured JSON generator
 * - Live AI-Solved Previous Question Papers (structured JSON)
 * - Live AI-Generated PYQ Mock Exams (structured JSON)
 * - On-demand Bilingual Chapter Notes generator
 *
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with split-timeout failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 */
class AiTutorService {

    private val tutorSystemInstruction = content {
        text(
            "You are an expert Andhra University (AU) & Indian Undergraduate Degree Exam Mentor (SIA Exam Ready style). " +
                "Always provide accurate, structured, university exam-oriented answers tailored to the exact university, regulation, and semester. " +
                "When Telugu or bilingual output is requested, write crisp, natural Telugu script alongside clear English exam points. " +
                "Never use raw LaTeX dollar signs; use clean readable Unicode symbols."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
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
        createTextModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackTutorModel by lazy {
        createTextModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    // --- Structured JSON Schema 1: Bilingual Chapter Note ---

    private val noteSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Clear chapter or topic title"),
            "englishExplanation" to Schema.string(description = "Structured university-level English concept explanation"),
            "teluguExplanation" to Schema.string(description = "Clear natural Telugu script explanation of the same topic"),
            "shortAnswer" to Schema.string(description = "Crisp 5-mark university short answer"),
            "longAnswer" to Schema.string(description = "Detailed 10-mark university essay answer with headings")
        )
    )

    private fun structuredConfig(schema: Schema, maxTokens: Int, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryNoteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = tutorSystemInstruction,
            generationConfig = structuredConfig(noteSchema, 4096, ThinkingLevel.LOW)
        )
    }

    private val fallbackNoteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = tutorSystemInstruction,
            generationConfig = structuredConfig(noteSchema, 4096, ThinkingLevel.MINIMAL)
        )
    }

    // --- Structured JSON Schema 2: Live Star Qs (LMR) Pack ---

    private val starQsSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "unitNumber" to Schema.integer(description = "Syllabus unit number from 1 to 5"),
                        "starRating" to Schema.integer(description = "Exam probability rating: 5 for must-study, 4 for high-yield, 3 for important"),
                        "marks" to Schema.integer(description = "University exam mark weight: 5 or 10"),
                        "question" to Schema.string(description = "Exact university exam style question"),
                        "answerEnglish" to Schema.string(description = "High-scoring structured English exam answer with clear headings/bullets"),
                        "answerTelugu" to Schema.string(description = "Clear natural Telugu script explanation of the exam answer"),
                        "examTip" to Schema.string(description = "Concise last-minute revision tip or diagram/formula reminder")
                    )
                ),
                description = "List of high-probability university exam Star Questions"
            )
        )
    )

    private val primaryStarQsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = tutorSystemInstruction,
            generationConfig = structuredConfig(starQsSchema, 8192, ThinkingLevel.LOW)
        )
    }

    private val fallbackStarQsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = tutorSystemInstruction,
            generationConfig = structuredConfig(starQsSchema, 8192, ThinkingLevel.MINIMAL)
        )
    }

    // --- Structured JSON Schema 3: Live AI-Solved Question Paper ---

    private val solvedPaperSchema = Schema.obj(
        properties = mapOf(
            "solutions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "section" to Schema.string(description = "A for 5-mark short questions or B for 10-mark long essays"),
                        "marks" to Schema.integer(description = "5 or 10"),
                        "question" to Schema.string(description = "The exact question from the paper"),
                        "answerEnglish" to Schema.string(description = "Complete university exam-ready English solution"),
                        "answerTelugu" to Schema.string(description = "Clear natural Telugu summary/explanation of the solution")
                    )
                ),
                description = "Complete solved answers for the question paper"
            )
        )
    )

    private val primarySolvedPaperModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = tutorSystemInstruction,
            generationConfig = structuredConfig(solvedPaperSchema, 8192, ThinkingLevel.LOW)
        )
    }

    private val fallbackSolvedPaperModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = tutorSystemInstruction,
            generationConfig = structuredConfig(solvedPaperSchema, 8192, ThinkingLevel.MINIMAL)
        )
    }

    // --- Structured JSON Schema 4: Live AI PYQ Mock Exam ---

    private val liveMockExamSchema = Schema.obj(
        properties = mapOf(
            "examTitle" to Schema.string(description = "Descriptive title for this live exam"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string(description = "Clear university exam MCQ question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 distinct answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0, 1, 2, or 3) of the correct option"),
                        "explanationEnglish" to Schema.string(description = "Clear English explanation of why the correct option is right"),
                        "explanationTelugu" to Schema.string(description = "Clear Telugu script explanation of the answer"),
                        "previousYearTag" to Schema.string(description = "Exam trend or syllabus unit tag, e.g., Unit 2 • AU Pattern")
                    )
                ),
                description = "Array of multiple-choice exam questions"
            )
        )
    )

    private val primaryMockExamModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = tutorSystemInstruction,
            generationConfig = structuredConfig(liveMockExamSchema, 8192, ThinkingLevel.LOW)
        )
    }

    private val fallbackMockExamModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = tutorSystemInstruction,
            generationConfig = structuredConfig(liveMockExamSchema, 8192, ThinkingLevel.MINIMAL)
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

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        val raw = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }
        if (raw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please retry.")
        }
        return raw
    }

    /**
     * Streams a single-turn bilingual English/Telugu tutor answer in real time.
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
     * Multi-turn streaming "Ask AI" Doubt Solver anchored to any specific Star Q, Paper question, or Note.
     */
    suspend fun streamContextualDoubtReply(
        university: String,
        courseName: String,
        regulation: String,
        semester: Int,
        subjectName: String,
        anchorQuestion: String,
        history: List<DoubtChatMessage>,
        userMessage: String,
        languagePreference: String,
        onPartialUpdate: (String) -> Unit
    ): String {
        val seedHistory: List<Content> = buildList {
            add(
                content("user") {
                    text(
                        "Academic Context — University: $university | Course: $courseName | Regulation: R$regulation | " +
                            "Semester $semester | Subject: $subjectName.\nFocus Question/Topic: $anchorQuestion\n" +
                            "Preferred Language: $languagePreference."
                    )
                }
            )
            add(
                content("model") {
                    text("Understood. I am ready to answer your doubts about this exact R$regulation $subjectName topic in $languagePreference.")
                }
            )
            history.forEach { msg ->
                add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val chat = model.startChat(history = seedHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream("$userMessage\n(Respond in: $languagePreference)").collect { chunk ->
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

        val rawJson = streamJsonWithFallback(primaryNoteModel, fallbackNoteModel, prompt)
        val obj = JSONObject(rawJson)
        return GeneratedStudyNote(
            title = obj.optString("title", topicPrompt).ifBlank { topicPrompt },
            englishExplanation = obj.optString("englishExplanation", ""),
            teluguExplanation = obj.optString("teluguExplanation", ""),
            shortAnswer = obj.optString("shortAnswer", ""),
            longAnswer = obj.optString("longAnswer", "")
        )
    }

    /**
     * Generates a live SIA-style Star Qs (Last Minute Revision) pack for a subject and optional unit.
     */
    suspend fun generateLiveStarQuestions(
        university: String,
        courseName: String,
        regulation: String,
        semester: Int,
        subjectName: String,
        unitTitles: List<String>,
        focusUnitNumber: Int? = null
    ): List<GeneratedStarQuestion> {
        val prompt = buildString {
            appendLine("Generate 4 high-probability SIA Exam Ready 'Star Qs' (Last Minute Revision) university exam questions in strict JSON for:")
            appendLine("University: $university | Course: $courseName | Regulation: R$regulation | Semester $semester")
            appendLine("Subject: $subjectName")
            if (focusUnitNumber != null) {
                val unitTitle = unitTitles.getOrNull(focusUnitNumber - 1).orEmpty()
                appendLine("Focus exclusively on Unit $focusUnitNumber ($unitTitle).")
            } else if (unitTitles.isNotEmpty()) {
                appendLine("Syllabus Units: ${unitTitles.mapIndexed { i, u -> "Unit ${i + 1}: $u" }.joinToString("; ")}")
            }
            appendLine("Include a balanced mix of 5-star (must-study), 4-star (high-yield), and 3-star questions across 5-mark and 10-mark university formats.")
            appendLine("For every question provide a clear exam-ready answerEnglish, natural Telugu script answerTelugu, and a practical examTip.")
        }

        val rawJson = streamJsonWithFallback(primaryStarQsModel, fallbackStarQsModel, prompt)
        val root = JSONObject(rawJson)
        val array = root.optJSONArray("questions") ?: JSONArray()
        val parsed = mutableListOf<GeneratedStarQuestion>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val q = item.optString("question").trim()
            val en = item.optString("answerEnglish").trim()
            if (q.length < 3 || en.isBlank()) continue
            val rawMarks = item.optInt("marks", 10)
            parsed += GeneratedStarQuestion(
                unitNumber = item.optInt("unitNumber", focusUnitNumber ?: ((i % 5) + 1)).coerceIn(1, 5),
                starRating = item.optInt("starRating", 5).coerceIn(3, 5),
                marks = if (rawMarks <= 6) 5 else 10,
                question = q.take(500),
                answerEnglish = en.take(12000),
                answerTelugu = item.optString("answerTelugu").trim().take(12000),
                examTip = item.optString("examTip").trim().take(1000)
            )
        }
        if (parsed.isEmpty()) {
            throw IllegalStateException("No Star Questions were returned by AI. Please try again.")
        }
        return parsed
    }

    /**
     * Live AI solver for a real previous semester question paper (Section A 5M + Section B 10M).
     */
    suspend fun solveQuestionPaperWithAi(
        university: String,
        paper: QuestionPaperDoc
    ): List<SolvedPaperQa> {
        val partA = paper.partAShortQuestions.take(4)
        val partB = paper.partBLongQuestions.take(3)
        val prompt = buildString {
            appendLine("Solve this authentic university semester question paper in strict JSON with clear English university-exam answers and natural Telugu explanations:")
            appendLine("University: $university | Course: ${paper.courseName} | Regulation: R${paper.regulation} | Semester ${paper.semester}")
            appendLine("Subject: ${paper.subjectName} | Exam: ${paper.sessionLabel} ${paper.examYear} | Code: ${paper.paperCode}")
            appendLine()
            appendLine("SECTION A (5 Marks each — concise structured short answers):")
            partA.forEachIndexed { idx, q -> appendLine("A${idx + 1}. $q") }
            appendLine()
            appendLine("SECTION B (10 Marks each — thorough headings, key concepts, examples/formulas):")
            partB.forEachIndexed { idx, q -> appendLine("B${idx + 1}. $q") }
            appendLine()
            appendLine("Return one entry in 'solutions' for each question listed above with section='A' (marks=5) or section='B' (marks=10).")
        }

        val rawJson = streamJsonWithFallback(primarySolvedPaperModel, fallbackSolvedPaperModel, prompt)
        val root = JSONObject(rawJson)
        val array = root.optJSONArray("solutions") ?: JSONArray()
        val parsed = mutableListOf<SolvedPaperQa>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val q = item.optString("question").trim()
            val en = item.optString("answerEnglish").trim()
            if (q.isBlank() || en.isBlank()) continue
            val sec = item.optString("section", "A").trim().uppercase().take(1).let { if (it == "B") "B" else "A" }
            val marks = if (sec == "B") 10 else 5
            parsed += SolvedPaperQa(
                section = sec,
                marks = marks,
                question = q,
                answerEnglish = en,
                answerTelugu = item.optString("answerTelugu").trim()
            )
        }
        if (parsed.isEmpty()) {
            throw IllegalStateException("AI could not generate solved paper answers. Please retry.")
        }
        return parsed
    }

    /**
     * Live AI PYQ Mock Exam generator creating fresh, regulation-aligned MCQ tests on demand.
     */
    suspend fun generateLiveMockExam(
        university: String,
        courseId: String,
        courseName: String,
        regulation: String,
        semester: Int,
        subjectId: String,
        subjectName: String,
        unitTitles: List<String>,
        questionCount: Int,
        difficultyLabel: String
    ): MockTestDoc {
        val safeCount = questionCount.coerceIn(5, 10)
        val prompt = buildString {
            appendLine("Generate a fresh, non-repeating $safeCount-question university exam MCQ test in strict JSON for:")
            appendLine("University: $university | Course: $courseName | Regulation: R$regulation | Semester $semester")
            appendLine("Subject: $subjectName | Difficulty: $difficultyLabel")
            if (unitTitles.isNotEmpty()) {
                appendLine("Syllabus Units: ${unitTitles.mapIndexed { i, u -> "Unit ${i + 1}: $u" }.joinToString("; ")}")
            }
            appendLine("Each question must have EXACTLY 4 distinct options, a valid correctIndex (0..3), an accurate explanationEnglish, and a natural Telugu explanationTelugu.")
        }

        val rawJson = streamJsonWithFallback(primaryMockExamModel, fallbackMockExamModel, prompt)
        val root = JSONObject(rawJson)
        val title = root.optString("examTitle").trim().ifBlank { "$subjectName — Live AI Exam (R$regulation)" }
        val array = root.optJSONArray("questions") ?: JSONArray()
        val questions = mutableListOf<MockQuestion>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val qPrompt = item.optString("prompt").trim()
            val optArr = item.optJSONArray("options") ?: continue
            val opts = (0 until optArr.length()).mapNotNull { idx ->
                optArr.optString(idx)?.trim()?.takeIf { it.isNotBlank() }
            }.take(4)
            if (qPrompt.isBlank() || opts.size < 4) continue
            val correctIdx = item.optInt("correctIndex", 0).coerceIn(0, 3)
            questions += MockQuestion(
                id = "live_q_${System.currentTimeMillis()}_$i",
                prompt = qPrompt,
                options = opts,
                correctIndex = correctIdx,
                explanationEnglish = item.optString("explanationEnglish").trim().ifBlank { "Correct answer: ${opts[correctIdx]}" },
                explanationTelugu = item.optString("explanationTelugu").trim(),
                previousYearTag = item.optString("previousYearTag").trim().ifBlank { "Live AI • R$regulation" }
            )
        }
        if (questions.isEmpty()) {
            throw IllegalStateException("AI returned an invalid exam set. Please try generating again.")
        }
        return MockTestDoc(
            id = "live_ai_${subjectId}_${System.currentTimeMillis()}",
            title = title,
            subjectId = subjectId,
            subjectName = subjectName,
            courseId = courseId,
            regulation = regulation,
            semester = semester,
            durationMinutes = (questions.size * 2).coerceIn(10, 25),
            sourceTag = "Live Gemini AI • $difficultyLabel • R$regulation",
            questions = questions
        )
    }

    companion object {
        fun serializeSolvedPaper(items: List<SolvedPaperQa>): String {
            val arr = JSONArray()
            items.forEach { qa ->
                arr.put(
                    JSONObject().apply {
                        put("section", qa.section)
                        put("marks", qa.marks)
                        put("question", qa.question)
                        put("answerEnglish", qa.answerEnglish)
                        put("answerTelugu", qa.answerTelugu)
                    }
                )
            }
            return arr.toString()
        }

        fun deserializeSolvedPaper(rawJson: String): List<SolvedPaperQa> {
            if (rawJson.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(rawJson)
                (0 until arr.length()).mapNotNull { i ->
                    val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                    SolvedPaperQa(
                        section = obj.optString("section", "A"),
                        marks = obj.optInt("marks", 5),
                        question = obj.optString("question", ""),
                        answerEnglish = obj.optString("answerEnglish", ""),
                        answerTelugu = obj.optString("answerTelugu", "")
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
