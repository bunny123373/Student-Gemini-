package com.example.presentation

import android.content.Context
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
import com.example.domain.model.ToolIds
import com.example.domain.repository.ToolStateRepository
import com.example.services.AiServiceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val DEGREE_TAG = "DegreeAnalystVM"

enum class DegreeDepartment(
    val shortName: String,
    val fullName: String,
    val sampleSubjects: List<String>
) {
    CSE("CSE / IT", "Computer Science & IT (B.Tech / B.Sc / BCA)", listOf("Data Structures", "Operating Systems", "DBMS", "Computer Networks")),
    ECE("ECE", "Electronics & Communication (B.Tech)", listOf("Digital Logic", "Signals & Systems", "Microprocessors", "VLSI")),
    MECH("Mechanical", "Mechanical Engineering (B.Tech)", listOf("Thermodynamics", "Fluid Mechanics", "Strength of Materials", "Heat Transfer")),
    CIVIL("Civil", "Civil Engineering (B.Tech)", listOf("Structural Analysis", "Geotechnical", "Surveying", "Concrete Tech")),
    EEE("Electrical", "Electrical Engineering (B.Tech)", listOf("Circuit Theory", "Power Systems", "Control Systems", "Electrical Machines")),
    COMMERCE("B.Com", "Commerce & Accounting (B.Com)", listOf("Financial Accounting", "Cost Accounting", "Corporate Law", "Taxation")),
    BUSINESS("BBA / MBA", "Business Administration (BBA / MBA)", listOf("Marketing", "Financial Management", "Organizational Behavior", "Economics")),
    MATHS("Mathematics", "Mathematics (B.Sc)", listOf("Linear Algebra", "Real Analysis", "Differential Equations", "Probability")),
    SCIENCE("Physics / Chem", "Physics & Chemistry (B.Sc)", listOf("Quantum Mechanics", "Electromagnetism", "Organic Chemistry", "Thermodynamics")),
    BIOTECH("Life Sciences", "Biology & Biotechnology (B.Sc)", listOf("Genetics", "Biochemistry", "Microbiology", "Molecular Biology")),
    ARTS("Arts / B.A", "Arts & Humanities (B.A)", listOf("Economics", "Political Science", "Modern History", "English Literature")),
    MEDICAL_LAW("Medical / Law", "Pharmacy, Nursing & Law", listOf("Pharmacology", "Human Anatomy", "Constitutional Law", "Contract Law"))
}

enum class DegreeAnalysisMode(val label: String, val ctaLabel: String) {
    ANALYZE_AND_ANSWER("Analyze + Answer", "Analyze & Answer"),
    EXAM_ANSWER("Exam Answer", "Generate Exam Answer"),
    IMPORTANT_QUESTIONS("Important Qs", "Predict Important Questions")
}

enum class MarksFormat(val label: String, val guidance: String) {
    TWO_MARKS("2 Marks", "Concise 3–5 line definition with key term/formula suitable for a 2-mark short university question"),
    FIVE_MARKS("5 Marks", "Well-structured medium answer (~150–200 words) with brief intro, 4–5 crisp bullet points, and an example"),
    TEN_MARKS("10 Marks", "Comprehensive university essay (~350–450 words) with clear headings, explanation, diagram-in-text/formula, example, and conclusion"),
    FIFTEEN_MARKS("15 Marks", "In-depth long university answer (~550+ words) with introduction, detailed subsections, comparisons/derivations, real-world application, and conclusion"),
    NUMERICAL("Numerical", "Complete step-by-step mathematical/engineering solution: Given data, Formula, Substitution, Step-by-step calculation, and Final Answer with units")
}

data class DegreeAnalystUiState(
    val selectedDepartment: DegreeDepartment = DegreeDepartment.CSE,
    val subjectOrSemester: String = "",
    val mode: DegreeAnalysisMode = DegreeAnalysisMode.ANALYZE_AND_ANSWER,
    val marksFormat: MarksFormat = MarksFormat.FIVE_MARKS,
    val pendingAttachments: List<ChatAttachment> = emptyList(),
    val isAttaching: Boolean = false,
    val isLoading: Boolean = false,
    val streamingResult: String? = null,
    val finalResult: String? = null,
    val error: String? = null
)

class DegreeAnalystViewModel(
    private val appContext: Context,
    private val aiService: AiServiceManager,
    private val toolStateRepository: ToolStateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DegreeAnalystUiState())
    val uiState: StateFlow<DegreeAnalystUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastQuestionInput: String = ""

    fun selectDepartment(department: DegreeDepartment) {
        _uiState.value = _uiState.value.copy(selectedDepartment = department)
    }

    fun setSubjectOrSemester(value: String) {
        _uiState.value = _uiState.value.copy(subjectOrSemester = value)
    }

    fun selectMode(mode: DegreeAnalysisMode) {
        _uiState.value = _uiState.value.copy(mode = mode)
    }

    fun selectMarksFormat(format: MarksFormat) {
        _uiState.value = _uiState.value.copy(marksFormat = format)
    }

    fun addAttachments(uris: List<Uri>, forceImage: Boolean = false) {
        if (uris.isEmpty()) return
        val existing = _uiState.value.pendingAttachments
        val remaining = (4 - existing.size).coerceAtLeast(0)
        if (remaining == 0) {
            _uiState.value = _uiState.value.copy(error = "You can attach up to 4 question paper photos or files.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAttaching = true, error = null)
            val imported = mutableListOf<ChatAttachment>()
            var firstError: String? = null
            for (uri in uris.take(remaining)) {
                FileUtils.copyUriToChatAttachment(appContext, uri, forceImage)
                    .onSuccess { imported.add(it) }
                    .onFailure { err ->
                        Log.e(DEGREE_TAG, "Attachment failed", err)
                        if (firstError == null) {
                            firstError = err.localizedMessage ?: "Unable to attach selected file."
                        }
                    }
            }
            _uiState.value = _uiState.value.copy(
                isAttaching = false,
                pendingAttachments = _uiState.value.pendingAttachments + imported,
                error = firstError
            )
        }
    }

    fun removeAttachment(id: String) {
        val current = _uiState.value.pendingAttachments
        current.firstOrNull { it.id == id }?.let { FileUtils.deleteAttachmentFile(it.localPath) }
        _uiState.value = _uiState.value.copy(
            pendingAttachments = current.filterNot { it.id == id }
        )
    }

    fun analyze(questionInput: String) {
        val trimmed = questionInput.trim()
        val state = _uiState.value
        if (trimmed.isEmpty() && state.pendingAttachments.isEmpty()) {
            _uiState.value = state.copy(error = "Enter a question/topic or attach a question paper photo or PDF.")
            return
        }
        if (state.isLoading) return

        lastQuestionInput = trimmed
        val systemPrompt = buildSystemInstruction(state)
        val userPrompt = buildUserPrompt(state, trimmed)
        val attachments = state.pendingAttachments

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                streamingResult = null,
                finalResult = null,
                error = null
            )
            try {
                val output = aiService.streamMultimodalPrompt(
                    prompt = userPrompt,
                    systemInstruction = systemPrompt,
                    attachments = attachments,
                    onChunk = { accumulated ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = true,
                            streamingResult = accumulated
                        )
                    }
                )
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    streamingResult = null,
                    finalResult = output,
                    error = null
                )
                val summaryPrefix = "${state.selectedDepartment.shortName}: "
                val summaryBody = trimmed.ifBlank {
                    attachments.firstOrNull()?.displayName ?: state.mode.label
                }
                toolStateRepository.recordHistory(
                    toolId = ToolIds.DEGREE_ANALYST,
                    toolName = "Degree Question Analyst",
                    summary = (summaryPrefix + summaryBody).take(64)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(DEGREE_TAG, "Degree analysis timed out", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    streamingResult = null,
                    error = "Analysis timed out. Please retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(DEGREE_TAG, "Degree analysis failed", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    streamingResult = null,
                    error = e.localizedMessage ?: "Unable to analyze right now."
                )
            }
        }
    }

    fun stopGenerating() {
        val partial = _uiState.value.streamingResult?.trim()
        activeJob?.cancel()
        activeJob = null
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            streamingResult = null,
            finalResult = partial?.takeIf { it.isNotBlank() } ?: _uiState.value.finalResult
        )
    }

    fun retry() {
        analyze(lastQuestionInput)
    }

    fun clearResult() {
        activeJob?.cancel()
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            streamingResult = null,
            finalResult = null,
            error = null
        )
    }

    private fun buildSystemInstruction(state: DegreeAnalystUiState): String {
        val subjectNote = state.subjectOrSemester.trim()
            .takeIf { it.isNotEmpty() }
            ?.let { "Subject/Semester focus: $it." }
            ?: ""
        return """
            You are an expert University Professor and Exam Question Analyst for ${state.selectedDepartment.fullName}. $subjectNote
            Provide accurate, structured, exam-scoring Markdown output tailored to university degree examinations.
            Always use clear Markdown headings, concise bullet points, exact terminology, formulas where relevant, and practical examples.
        """.trimIndent()
    }

    private fun buildUserPrompt(state: DegreeAnalystUiState, input: String): String {
        val contextHeader = buildString {
            appendLine("Department: ${state.selectedDepartment.fullName}")
            if (state.subjectOrSemester.isNotBlank()) {
                appendLine("Subject / Semester: ${state.subjectOrSemester.trim()}")
            }
            appendLine("Target Format: ${state.marksFormat.label} (${state.marksFormat.guidance})")
        }
        val contentBlock = input.ifBlank {
            "Read all questions/topics visible in the attached question paper photo(s) or document(s)."
        }
        return when (state.mode) {
            DegreeAnalysisMode.ANALYZE_AND_ANSWER -> """
                $contextHeader
                
                Question / Paper:
                $contentBlock
                
                Respond in two clearly separated sections:
                ### 1. Question Analysis
                - **Core Topic & Unit:** Identify the exact syllabus topic
                - **Difficulty & Bloom's Level:** (Remember / Understand / Apply / Analyze)
                - **Scoring Strategy:** What examiners look for to award full ${state.marksFormat.label}
                - **Key Keywords & Formulas:** Must-include terms
                - **Common Mistakes to Avoid:** 2 crisp points
                
                ### 2. Model Exam Answer (${state.marksFormat.label})
                Write a clean, high-scoring university exam answer matching ${state.marksFormat.guidance}, ending with a 2-line **Quick Revision Takeaway**.
            """.trimIndent()

            DegreeAnalysisMode.EXAM_ANSWER -> """
                $contextHeader
                
                Question(s):
                $contentBlock
                
                Write a structured, exam-ready university answer matching ${state.marksFormat.guidance}.
                Include: clear definition/introduction, numbered or bulleted core points, key formulas or ASCII diagram if helpful, a short example, and a crisp concluding summary.
            """.trimIndent()

            DegreeAnalysisMode.IMPORTANT_QUESTIONS -> """
                $contextHeader
                
                Syllabus Topic / Notes / Previous Paper:
                $contentBlock
                
                Generate an Exam Question Prediction & Revision Pack:
                1. **Top 5 Short Questions (2 Marks)** — each with a crisp 2–3 line model answer.
                2. **Top 4 Long Questions (${state.marksFormat.label})** — each with the key points/outline needed to score full marks.
                3. **High-Probability Exam Tips** — 3 rapid tips for this unit.
            """.trimIndent()
        }
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DegreeAnalystViewModel(
                    appContext = container.applicationContext,
                    aiService = container.aiServiceManager,
                    toolStateRepository = container.toolStateRepository
                )
            }
        }
    }
}
