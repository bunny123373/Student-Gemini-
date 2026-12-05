package com.example.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiTutorService
import com.example.data.firebase.GeneratedStudyNote
import com.example.domain.model.AcademicSubject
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

class AiTutorViewModel(
    private val aiTutorService: AiTutorService = AiTutorService()
) : ViewModel() {

    private val _tutorState = MutableStateFlow<AiTutorUiState>(AiTutorUiState.Idle)
    val tutorState: StateFlow<AiTutorUiState> = _tutorState.asStateFlow()

    private val _noteGenState = MutableStateFlow<AiNoteGenState>(AiNoteGenState.Idle)
    val noteGenState: StateFlow<AiNoteGenState> = _noteGenState.asStateFlow()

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
}
