package com.example.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiTutorService
import com.example.data.firebase.DoubtChatMessage
import com.example.data.firebase.GeneratedStarQuestion
import com.example.data.firebase.GeneratedStudyNote
import com.example.data.firebase.SolvedPaperQa
import com.example.domain.model.AcademicSubject
import com.example.domain.model.MockTestDoc
import com.example.domain.model.QuestionPaperDoc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AiTutorViewModel"

sealed interface AiTutorUiState {
    data object Idle : AiTutorUiState
    data object Loading : AiTutorUiState
    data class Streaming(val text: String) : AiTutorUiState
    data class Success(val text: String) : AiTutorUiState
    data class Error(val message: String) : AiTutorUiState
}

sealed interface AiNoteGenState {
    data object Idle : AiNoteGenState
    data object Generating : AiNoteGenState
    data class Ready(val note: GeneratedStudyNote) : AiNoteGenState
    data class Error(val message: String) : AiNoteGenState
}

sealed interface StarGenUiState {
    data object Idle : StarGenUiState
    data object Generating : StarGenUiState
    data class Error(val message: String) : StarGenUiState
}

sealed interface PaperSolveUiState {
    data object Idle : PaperSolveUiState
    data class Solving(val paperId: String, val paperTitle: String) : PaperSolveUiState
    data class Error(val paperId: String, val message: String) : PaperSolveUiState
}

sealed interface LiveExamGenUiState {
    data object Idle : LiveExamGenUiState
    data object Generating : LiveExamGenUiState
    data class Error(val message: String) : LiveExamGenUiState
}

data class ActiveDoubtSession(
    val university: String,
    val courseName: String,
    val regulation: String,
    val semester: Int,
    val subjectId: String,
    val subjectName: String,
    val anchorQuestion: String,
    val messages: List<DoubtChatMessage> = emptyList(),
    val streamingReply: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AiTutorViewModel(
    private val aiTutorService: AiTutorService = AiTutorService()
) : ViewModel() {

    private val _tutorState = MutableStateFlow<AiTutorUiState>(AiTutorUiState.Idle)
    val tutorState: StateFlow<AiTutorUiState> = _tutorState.asStateFlow()

    private val _noteGenState = MutableStateFlow<AiNoteGenState>(AiNoteGenState.Idle)
    val noteGenState: StateFlow<AiNoteGenState> = _noteGenState.asStateFlow()

    private val _starGenState = MutableStateFlow<StarGenUiState>(StarGenUiState.Idle)
    val starGenState: StateFlow<StarGenUiState> = _starGenState.asStateFlow()

    private val _paperSolveState = MutableStateFlow<PaperSolveUiState>(PaperSolveUiState.Idle)
    val paperSolveState: StateFlow<PaperSolveUiState> = _paperSolveState.asStateFlow()

    private val _liveExamGenState = MutableStateFlow<LiveExamGenUiState>(LiveExamGenUiState.Idle)
    val liveExamGenState: StateFlow<LiveExamGenUiState> = _liveExamGenState.asStateFlow()

    private val _doubtSession = MutableStateFlow<ActiveDoubtSession?>(null)
    val doubtSession: StateFlow<ActiveDoubtSession?> = _doubtSession.asStateFlow()

    fun askTutor(
        university: String,
        courseName: String,
        regulation: String,
        semester: Int,
        subjectName: String,
        question: String,
        languagePreference: String
    ) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _tutorState.value = AiTutorUiState.Loading
            try {
                val result = aiTutorService.streamTutorExplanation(
                    university = university,
                    courseName = courseName,
                    regulation = regulation,
                    semester = semester,
                    subjectName = subjectName,
                    studentPrompt = question.trim(),
                    languagePreference = languagePreference,
                    onPartialUpdate = { partial ->
                        _tutorState.value = AiTutorUiState.Streaming(partial)
                    }
                )
                if (result.isNotBlank()) {
                    _tutorState.value = AiTutorUiState.Success(result)
                } else {
                    _tutorState.value = AiTutorUiState.Error("AI tutor returned an empty response. Please retry.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI tutor timed out", e)
                _tutorState.value = AiTutorUiState.Error("Request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI tutor failed", e)
                _tutorState.value = AiTutorUiState.Error(e.localizedMessage ?: "AI tutor request failed.")
            }
        }
    }

    fun generateBilingualNote(
        university: String,
        courseName: String,
        subject: AcademicSubject,
        topic: String
    ) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _noteGenState.value = AiNoteGenState.Generating
            try {
                val generated = aiTutorService.generateStructuredBilingualNote(
                    university = university,
                    courseName = courseName,
                    regulation = subject.regulation,
                    semester = subject.semester,
                    subjectName = subject.title,
                    topicPrompt = topic.trim()
                )
                _noteGenState.value = AiNoteGenState.Ready(generated)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI note generation timed out", e)
                _noteGenState.value = AiNoteGenState.Error("Note generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI note generation failed", e)
                _noteGenState.value = AiNoteGenState.Error(e.localizedMessage ?: "Could not generate notes.")
            }
        }
    }

    fun resetNoteGenerator() {
        _noteGenState.value = AiNoteGenState.Idle
    }

    // --- Contextual Multi-Turn "Ask AI" Doubt Sheet (Any Question / Paper / Note) ---

    fun openDoubtSheet(
        university: String,
        courseName: String,
        regulation: String,
        semester: Int,
        subjectId: String,
        subjectName: String,
        anchorQuestion: String,
        autoAskInitialPrompt: String? = null,
        languagePreference: String = "English + Telugu (Bilingual)"
    ) {
        _doubtSession.value = ActiveDoubtSession(
            university = university,
            courseName = courseName,
            regulation = regulation,
            semester = semester,
            subjectId = subjectId,
            subjectName = subjectName,
            anchorQuestion = anchorQuestion
        )
        if (!autoAskInitialPrompt.isNullOrBlank()) {
            sendDoubtMessage(autoAskInitialPrompt, languagePreference)
        }
    }

    fun sendDoubtMessage(prompt: String, languagePreference: String) {
        val current = _doubtSession.value ?: return
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank() || current.isLoading) return

        val historyBefore = current.messages
        val updatedWithUser = historyBefore + DoubtChatMessage(isUser = true, text = cleanPrompt)
        _doubtSession.value = current.copy(
            messages = updatedWithUser,
            streamingReply = null,
            isLoading = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val reply = aiTutorService.streamContextualDoubtReply(
                    university = current.university,
                    courseName = current.courseName,
                    regulation = current.regulation,
                    semester = current.semester,
                    subjectName = current.subjectName,
                    anchorQuestion = current.anchorQuestion,
                    history = historyBefore,
                    userMessage = cleanPrompt,
                    languagePreference = languagePreference,
                    onPartialUpdate = { partial ->
                        _doubtSession.value = _doubtSession.value?.copy(
                            streamingReply = partial,
                            isLoading = true
                        )
                    }
                )
                if (reply.isNotBlank()) {
                    _doubtSession.value = _doubtSession.value?.copy(
                        messages = updatedWithUser + DoubtChatMessage(isUser = false, text = reply),
                        streamingReply = null,
                        isLoading = false,
                        errorMessage = null
                    )
                } else {
                    _doubtSession.value = _doubtSession.value?.copy(
                        streamingReply = null,
                        isLoading = false,
                        errorMessage = "AI returned an empty reply. Please try again."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Contextual Ask AI timed out", e)
                _doubtSession.value = _doubtSession.value?.copy(
                    streamingReply = null,
                    isLoading = false,
                    errorMessage = "Request timed out. Please retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Contextual Ask AI failed", e)
                _doubtSession.value = _doubtSession.value?.copy(
                    streamingReply = null,
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Ask AI failed. Please try again."
                )
            }
        }
    }

    fun closeDoubtSheet() {
        _doubtSession.value = null
    }

    // --- Live Star Qs (LMR) Generation ---

    fun generateLiveStarQs(
        university: String,
        courseName: String,
        subject: AcademicSubject,
        focusUnitNumber: Int?,
        onGenerated: (List<GeneratedStarQuestion>) -> Unit
    ) {
        if (_starGenState.value is StarGenUiState.Generating) return
        viewModelScope.launch {
            _starGenState.value = StarGenUiState.Generating
            try {
                val list = aiTutorService.generateLiveStarQuestions(
                    university = university,
                    courseName = courseName,
                    regulation = subject.regulation,
                    semester = subject.semester,
                    subjectName = subject.title,
                    unitTitles = subject.syllabus.units.map { it.title },
                    focusUnitNumber = focusUnitNumber
                )
                _starGenState.value = StarGenUiState.Idle
                onGenerated(list)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live Star Qs timed out", e)
                _starGenState.value = StarGenUiState.Error("Star Qs generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live Star Qs failed", e)
                _starGenState.value = StarGenUiState.Error(e.localizedMessage ?: "Failed to generate Star Qs.")
            }
        }
    }

    fun clearStarGenError() {
        if (_starGenState.value is StarGenUiState.Error) _starGenState.value = StarGenUiState.Idle
    }

    // --- Live AI-Solved Question Paper ---

    fun solveQuestionPaper(
        university: String,
        paper: QuestionPaperDoc,
        onSolved: (List<SolvedPaperQa>) -> Unit
    ) {
        if (_paperSolveState.value is PaperSolveUiState.Solving) return
        viewModelScope.launch {
            _paperSolveState.value = PaperSolveUiState.Solving(
                paperId = paper.id,
                paperTitle = "${paper.subjectName} (${paper.sessionLabel} ${paper.examYear})"
            )
            try {
                val solutions = aiTutorService.solveQuestionPaperWithAi(
                    university = university,
                    paper = paper
                )
                _paperSolveState.value = PaperSolveUiState.Idle
                onSolved(solutions)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Solved paper generation timed out", e)
                _paperSolveState.value = PaperSolveUiState.Error(paper.id, "Paper solving timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Solved paper generation failed", e)
                _paperSolveState.value = PaperSolveUiState.Error(paper.id, e.localizedMessage ?: "Failed to solve paper.")
            }
        }
    }

    fun clearPaperSolveError() {
        if (_paperSolveState.value is PaperSolveUiState.Error) _paperSolveState.value = PaperSolveUiState.Idle
    }

    // --- Live AI PYQ Mock Exam Generation ---

    fun generateLiveMockExam(
        university: String,
        courseName: String,
        subject: AcademicSubject,
        questionCount: Int,
        difficultyLabel: String,
        onExamReady: (MockTestDoc) -> Unit
    ) {
        if (_liveExamGenState.value is LiveExamGenUiState.Generating) return
        viewModelScope.launch {
            _liveExamGenState.value = LiveExamGenUiState.Generating
            try {
                val testDoc = aiTutorService.generateLiveMockExam(
                    university = university,
                    courseId = subject.courseId,
                    courseName = courseName,
                    regulation = subject.regulation,
                    semester = subject.semester,
                    subjectId = subject.id,
                    subjectName = subject.title,
                    unitTitles = subject.syllabus.units.map { it.title },
                    questionCount = questionCount,
                    difficultyLabel = difficultyLabel
                )
                _liveExamGenState.value = LiveExamGenUiState.Idle
                onExamReady(testDoc)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live AI exam generation timed out", e)
                _liveExamGenState.value = LiveExamGenUiState.Error("Exam generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live AI exam generation failed", e)
                _liveExamGenState.value = LiveExamGenUiState.Error(e.localizedMessage ?: "Could not generate live exam.")
            }
        }
    }

    fun clearLiveExamError() {
        if (_liveExamGenState.value is LiveExamGenUiState.Error) _liveExamGenState.value = LiveExamGenUiState.Idle
    }
}
