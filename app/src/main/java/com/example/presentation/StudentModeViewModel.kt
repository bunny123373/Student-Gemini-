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
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatAttachment
import com.example.domain.model.HighlightedExamQuestion
import com.example.domain.model.QuestionBankItem
import com.example.domain.model.StudyAnalysisReport
import com.example.domain.model.ToolIds
import com.example.domain.repository.QuestionBankRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.ToolStateRepository
import com.example.services.AiServiceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STUDENT_TAG = "StudentModeVM"

enum class StudentTab(val label: String) {
    MATERIALS("Analyze"),
    QUESTION_BANK("Question Bank"),
    ANSWERS("Answers")
}

enum class StudyMaterialMode(val label: String, val guidance: String) {
    KEY_CONCEPTS(
        label = "Key Concepts",
        guidance = "Distill the study material into core exam concepts, hierarchical revision bullets, real-world examples, and a 3-point rapid recap."
    ),
    FORMULAS_DEFS(
        label = "Formulas & Defs",
        guidance = "Extract every important definition, theorem, law, notation, and formula into a clean university revision cheat sheet."
    ),
    UNIT_WEIGHTAGE(
        label = "Exam Blueprint",
        guidance = "Break the syllabus/notes into likely 2-mark, 5-mark, and 10-mark exam focus areas with examiner traps and high-yield topics."
    )
}

enum class StructuredAnswerStyle(val label: String) {
    ANALYZE_AND_MODEL("Analyze + Model"),
    DIRECT_EXAM("Direct Answer"),
    COMPARE_CONTRAST("Compare & Contrast"),
    STEP_DERIVATION("Step-by-Step")
}

data class StudentModeUiState(
    val activeTab: StudentTab = StudentTab.MATERIALS,
    val materialMode: StudyMaterialMode = StudyMaterialMode.KEY_CONCEPTS,
    val answerStyle: StructuredAnswerStyle = StructuredAnswerStyle.ANALYZE_AND_MODEL,
    val marksFormat: MarksFormat = MarksFormat.FIVE_MARKS,
    val pendingAttachments: List<ChatAttachment> = emptyList(),
    val isAttaching: Boolean = false,
    val isAnalyzingMaterial: Boolean = false,
    val isExtractingBank: Boolean = false,
    val isGeneratingAnswer: Boolean = false,
    val generatingAnswerForId: Long? = null,
    val materialStreamingResult: String? = null,
    val materialFinalResult: String? = null,
    val studyAnalysisReport: StudyAnalysisReport? = null,
    val savedHighlightedQuestions: Set<String> = emptySet(),
    val answerStreamingResult: String? = null,
    val answerFinalResult: String? = null,
    val lastAnswerQuestion: String = "",
    val statusMessage: String? = null,
    val error: String? = null
)

class StudentModeViewModel(
    private val appContext: Context,
    private val aiService: AiServiceManager,
    private val questionBankRepository: QuestionBankRepository,
    private val settingsRepository: SettingsRepository,
    private val toolStateRepository: ToolStateRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    val questionBankItems: StateFlow<List<QuestionBankItem>> = questionBankRepository.items.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _uiState = MutableStateFlow(StudentModeUiState())
    val uiState: StateFlow<StudentModeUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun resolveDepartment(code: String): DegreeDepartment =
        DegreeDepartment.entries.firstOrNull { it.name == code } ?: DegreeDepartment.CSE

    fun selectTab(tab: StudentTab) {
        _uiState.value = _uiState.value.copy(activeTab = tab, error = null)
    }

    fun selectDepartment(department: DegreeDepartment) {
        viewModelScope.launch {
            settingsRepository.setStudentDepartment(department.name)
            if (!settings.value.studentModeEnabled) {
                settingsRepository.setStudentModeEnabled(true)
            }
        }
    }

    fun setSemesterOrSubject(value: String) {
        viewModelScope.launch {
            settingsRepository.setStudentSemester(value)
        }
    }

    fun selectMaterialMode(mode: StudyMaterialMode) {
        _uiState.value = _uiState.value.copy(materialMode = mode)
    }

    fun selectAnswerStyle(style: StructuredAnswerStyle) {
        _uiState.value = _uiState.value.copy(answerStyle = style)
    }

    fun selectMarksFormat(format: MarksFormat) {
        _uiState.value = _uiState.value.copy(marksFormat = format)
    }

    fun clearStatus() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun addAttachments(uris: List<Uri>, forceImage: Boolean = false) {
        if (uris.isEmpty()) return
        val existing = _uiState.value.pendingAttachments
        val remaining = (4 - existing.size).coerceAtLeast(0)
        if (remaining == 0) {
            _uiState.value = _uiState.value.copy(error = "You can attach up to 4 study photos or documents.")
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
                        Log.e(STUDENT_TAG, "Attachment failed", err)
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

    fun analyzeStudyMaterial(notesInput: String) {
        val trimmed = notesInput.trim()
        val state = _uiState.value
        if (trimmed.isEmpty() && state.pendingAttachments.isEmpty()) {
            _uiState.value = state.copy(error = "Type/paste study notes or capture a photo of your notes first.")
            return
        }
        if (state.isAnalyzingMaterial || state.isExtractingBank) return

        val dept = resolveDepartment(settings.value.studentDepartment)
        val subjectFocus = settings.value.studentSemester.trim()
        val attachments = state.pendingAttachments

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isAnalyzingMaterial = true,
                materialStreamingResult = null,
                materialFinalResult = null,
                studyAnalysisReport = null,
                savedHighlightedQuestions = emptySet(),
                error = null
            )
            try {
                val report = aiService.analyzeStudyNotesStructured(
                    departmentFullName = dept.fullName,
                    subject = subjectFocus.ifBlank { dept.sampleSubjects.first() },
                    focusLabel = "${state.materialMode.label}: ${state.materialMode.guidance}",
                    notesText = trimmed,
                    attachments = attachments
                )
                _uiState.value = _uiState.value.copy(
                    isAnalyzingMaterial = false,
                    materialStreamingResult = null,
                    materialFinalResult = report.toFormattedMarkdown(),
                    studyAnalysisReport = report
                )
                toolStateRepository.recordHistory(
                    toolId = ToolIds.STUDY_ANALYZER,
                    toolName = "Study Analyzer",
                    summary = "${dept.shortName} • ${report.topicTitle}".take(64)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(STUDENT_TAG, "Study material analysis timed out", e)
                _uiState.value = _uiState.value.copy(
                    isAnalyzingMaterial = false,
                    materialStreamingResult = null,
                    error = "Analysis timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDENT_TAG, "Study material analysis failed", e)
                _uiState.value = _uiState.value.copy(
                    isAnalyzingMaterial = false,
                    materialStreamingResult = null,
                    error = e.localizedMessage ?: "Unable to analyze study material."
                )
            }
        }
    }

    fun saveHighlightedQuestionToBank(highlighted: HighlightedExamQuestion) {
        val dept = resolveDepartment(settings.value.studentDepartment)
        val subject = settings.value.studentSemester.trim().ifBlank {
            _uiState.value.studyAnalysisReport?.topicTitle?.take(40) ?: dept.sampleSubjects.first()
        }
        viewModelScope.launch {
            questionBankRepository.upsert(
                QuestionBankItem(
                    department = dept.name,
                    subject = subject,
                    question = highlighted.question,
                    marksLabel = highlighted.marksLabel,
                    difficulty = if (highlighted.likelihood.equals("High", ignoreCase = true)) "Hard" else "Medium",
                    answerMarkdown = buildString {
                        if (highlighted.answerOutline.isNotBlank()) {
                            appendLine(highlighted.answerOutline)
                        }
                        if (highlighted.whyItMatters.isNotBlank()) {
                            appendLine()
                            append("**Exam Tip:** ${highlighted.whyItMatters}")
                        }
                    }.trim(),
                    isMastered = false
                )
            )
            _uiState.value = _uiState.value.copy(
                savedHighlightedQuestions = _uiState.value.savedHighlightedQuestions + highlighted.question,
                statusMessage = "Saved question to Question Bank"
            )
        }
    }

    fun saveAllHighlightedQuestionsToBank() {
        val report = _uiState.value.studyAnalysisReport ?: return
        val unsaved = report.potentialQuestions.filterNot { it.question in _uiState.value.savedHighlightedQuestions }
        if (unsaved.isEmpty()) {
            _uiState.value = _uiState.value.copy(statusMessage = "All highlighted questions are already saved")
            return
        }
        val dept = resolveDepartment(settings.value.studentDepartment)
        val subject = settings.value.studentSemester.trim().ifBlank {
            report.topicTitle.take(40).ifBlank { dept.sampleSubjects.first() }
        }
        viewModelScope.launch {
            unsaved.forEach { highlighted ->
                questionBankRepository.upsert(
                    QuestionBankItem(
                        department = dept.name,
                        subject = subject,
                        question = highlighted.question,
                        marksLabel = highlighted.marksLabel,
                        difficulty = if (highlighted.likelihood.equals("High", ignoreCase = true)) "Hard" else "Medium",
                        answerMarkdown = buildString {
                            if (highlighted.answerOutline.isNotBlank()) appendLine(highlighted.answerOutline)
                            if (highlighted.whyItMatters.isNotBlank()) {
                                appendLine()
                                append("**Exam Tip:** ${highlighted.whyItMatters}")
                            }
                        }.trim(),
                        isMastered = false
                    )
                )
            }
            _uiState.value = _uiState.value.copy(
                savedHighlightedQuestions = _uiState.value.savedHighlightedQuestions + unsaved.map { it.question },
                statusMessage = "Saved ${unsaved.size} exam questions to Question Bank"
            )
        }
    }

    fun extractQuestionsToBank(sourceText: String, count: Int = 5, switchToBankTab: Boolean = true) {
        val state = _uiState.value
        if (state.isExtractingBank || state.isAnalyzingMaterial) return

        val dept = resolveDepartment(settings.value.studentDepartment)
        val subjectFocus = settings.value.studentSemester.trim()
        val attachments = state.pendingAttachments

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isExtractingBank = true,
                error = null,
                statusMessage = null
            )
            try {
                val items = aiService.generateStructuredQuestionBank(
                    departmentCode = dept.name,
                    departmentFullName = dept.fullName,
                    subject = subjectFocus.ifBlank { dept.sampleSubjects.first() },
                    sourceText = sourceText.trim(),
                    attachments = attachments,
                    count = count
                )
                items.forEach { item ->
                    questionBankRepository.upsert(item)
                }
                _uiState.value = _uiState.value.copy(
                    isExtractingBank = false,
                    activeTab = if (switchToBankTab) StudentTab.QUESTION_BANK else _uiState.value.activeTab,
                    statusMessage = "Added ${items.size} structured questions to your Question Bank"
                )
                toolStateRepository.recordHistory(
                    toolId = ToolIds.STUDENT_MODE,
                    toolName = "Student Mode",
                    summary = "Extracted ${items.size} Qs (${dept.shortName})".take(64)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(STUDENT_TAG, "Question bank extraction timed out", e)
                _uiState.value = _uiState.value.copy(
                    isExtractingBank = false,
                    error = "Question extraction timed out. Please retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDENT_TAG, "Question bank extraction failed", e)
                _uiState.value = _uiState.value.copy(
                    isExtractingBank = false,
                    error = e.localizedMessage ?: "Unable to extract questions right now."
                )
            }
        }
    }

    fun generateStructuredAnswer(questionInput: String) {
        val trimmed = questionInput.trim()
        val state = _uiState.value
        if (trimmed.isEmpty() && state.pendingAttachments.isEmpty()) {
            _uiState.value = state.copy(error = "Enter an exam question or attach a question photo/PDF.")
            return
        }
        if (state.isGeneratingAnswer) return

        val dept = resolveDepartment(settings.value.studentDepartment)
        val subjectFocus = settings.value.studentSemester.trim()
        val attachments = state.pendingAttachments

        val systemInstruction = """
            You are an expert University Professor & Exam Evaluator for ${dept.fullName}.
            ${if (subjectFocus.isNotEmpty()) "Subject / Semester: $subjectFocus." else ""}
            Write accurate, structured, high-scoring university exam answers in clean Markdown.
        """.trimIndent()

        val styleInstruction = when (state.answerStyle) {
            StructuredAnswerStyle.ANALYZE_AND_MODEL ->
                "Provide TWO clearly separated sections:\n### 1. Question Breakdown (Core Topic, Bloom's Level, Scoring Keywords)\n### 2. Model Exam Answer (${state.marksFormat.label}) matching ${state.marksFormat.guidance}, plus a 2-line Quick Revision Takeaway."
            StructuredAnswerStyle.DIRECT_EXAM ->
                "Write a crisp, exam-ready university answer matching ${state.marksFormat.guidance} with Definition/Intro, structured headings or numbered points, diagram/formula if helpful, example, and Conclusion."
            StructuredAnswerStyle.COMPARE_CONTRAST ->
                "Present a structured side-by-side Markdown comparison table covering Definition, Core Mechanism, Key Advantages, Limitations, and Real-World Use Cases, followed by a brief exam summary."
            StructuredAnswerStyle.STEP_DERIVATION ->
                "Solve or derive strictly step-by-step: 1) Given / Assumptions, 2) Core Principle / Formula, 3) Numbered Logical Steps / Derivation, 4) Final Boxed Result & Verification."
        }

        val prompt = buildString {
            appendLine("Department: ${dept.fullName}")
            if (subjectFocus.isNotEmpty()) appendLine("Subject / Semester: $subjectFocus")
            appendLine("Target Pattern: ${state.marksFormat.label}")
            appendLine("Style: ${state.answerStyle.label}")
            appendLine()
            appendLine("Question:")
            appendLine(trimmed.ifBlank { "Answer the question(s) shown in the attached photo or document." })
            appendLine()
            appendLine(styleInstruction)
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isGeneratingAnswer = true,
                answerStreamingResult = null,
                answerFinalResult = null,
                lastAnswerQuestion = trimmed.ifBlank {
                    attachments.firstOrNull()?.displayName ?: "Exam Question"
                },
                error = null
            )
            try {
                val output = aiService.streamMultimodalPrompt(
                    prompt = prompt,
                    systemInstruction = systemInstruction,
                    attachments = attachments,
                    onChunk = { accumulated ->
                        _uiState.value = _uiState.value.copy(
                            isGeneratingAnswer = true,
                            answerStreamingResult = accumulated
                        )
                    }
                )
                _uiState.value = _uiState.value.copy(
                    isGeneratingAnswer = false,
                    answerStreamingResult = null,
                    answerFinalResult = output
                )
                toolStateRepository.recordHistory(
                    toolId = ToolIds.STUDENT_MODE,
                    toolName = "Student Mode",
                    summary = "${dept.shortName} ${state.marksFormat.label}: ${trimmed.ifBlank { "Photo Q" }}".take(64)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(STUDENT_TAG, "Structured answer timed out", e)
                _uiState.value = _uiState.value.copy(
                    isGeneratingAnswer = false,
                    answerStreamingResult = null,
                    error = "Answer generation timed out. Please retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDENT_TAG, "Structured answer failed", e)
                _uiState.value = _uiState.value.copy(
                    isGeneratingAnswer = false,
                    answerStreamingResult = null,
                    error = e.localizedMessage ?: "Unable to generate answer."
                )
            }
        }
    }

    fun saveCurrentAnswerToBank() {
        val state = _uiState.value
        val answer = state.answerFinalResult?.trim().orEmpty()
        val question = state.lastAnswerQuestion.trim()
        if (answer.isBlank() || question.isBlank()) return
        val dept = resolveDepartment(settings.value.studentDepartment)
        val subjectFocus = settings.value.studentSemester.trim().ifBlank { dept.sampleSubjects.first() }
        viewModelScope.launch {
            questionBankRepository.upsert(
                QuestionBankItem(
                    department = dept.name,
                    subject = subjectFocus,
                    question = question,
                    marksLabel = state.marksFormat.label,
                    difficulty = "Medium",
                    answerMarkdown = answer,
                    isMastered = false
                )
            )
            _uiState.value = _uiState.value.copy(
                statusMessage = "Saved to Question Bank"
            )
        }
    }

    fun saveQuestionItem(item: QuestionBankItem) {
        viewModelScope.launch {
            questionBankRepository.upsert(item)
            _uiState.value = _uiState.value.copy(
                statusMessage = if (item.id == 0L) "Question added to bank" else "Question updated"
            )
        }
    }

    fun toggleMastered(id: Long, isMastered: Boolean) {
        viewModelScope.launch {
            questionBankRepository.toggleMastered(id, isMastered)
        }
    }

    fun deleteQuestion(id: Long) {
        viewModelScope.launch {
            questionBankRepository.delete(id)
            _uiState.value = _uiState.value.copy(statusMessage = "Removed from Question Bank")
        }
    }

    fun generateAnswerForBankItem(item: QuestionBankItem) {
        if (_uiState.value.generatingAnswerForId != null) return
        val dept = resolveDepartment(item.department)
        val marksGuidance = MarksFormat.entries.firstOrNull { it.label == item.marksLabel }?.guidance
            ?: MarksFormat.FIVE_MARKS.guidance

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                generatingAnswerForId = item.id,
                error = null
            )
            try {
                val answer = aiService.streamSinglePrompt(
                    prompt = """
                        Department: ${dept.fullName}
                        Subject: ${item.subject}
                        Marks: ${item.marksLabel} ($marksGuidance)
                        
                        Question: ${item.question}
                        
                        Write a clear, structured, high-scoring university exam answer in Markdown with headings/bullets, key terms or formulas, and a brief 1-line summary.
                    """.trimIndent(),
                    systemInstruction = "You are a university professor writing crisp, exam-ready Markdown model answers.",
                    onChunk = {}
                )
                questionBankRepository.updateAnswer(item.id, answer.trim())
                _uiState.value = _uiState.value.copy(
                    generatingAnswerForId = null,
                    statusMessage = "Structured answer updated"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDENT_TAG, "Bank item answer generation failed", e)
                _uiState.value = _uiState.value.copy(
                    generatingAnswerForId = null,
                    error = e.localizedMessage ?: "Unable to generate answer for this question."
                )
            }
        }
    }

    fun stopGenerating() {
        val state = _uiState.value
        activeJob?.cancel()
        activeJob = null
        _uiState.value = state.copy(
            isAnalyzingMaterial = false,
            isExtractingBank = false,
            isGeneratingAnswer = false,
            materialStreamingResult = null,
            materialFinalResult = state.materialStreamingResult?.takeIf { it.isNotBlank() } ?: state.materialFinalResult,
            answerStreamingResult = null,
            answerFinalResult = state.answerStreamingResult?.takeIf { it.isNotBlank() } ?: state.answerFinalResult
        )
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                StudentModeViewModel(
                    appContext = container.applicationContext,
                    aiService = container.aiServiceManager,
                    questionBankRepository = container.questionBankRepository,
                    settingsRepository = container.settingsRepository,
                    toolStateRepository = container.toolStateRepository
                )
            }
        }
    }
}
