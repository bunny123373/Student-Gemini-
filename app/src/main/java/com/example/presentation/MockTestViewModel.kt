package com.example.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.MockTestDoc
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveMockExamState(
    val test: MockTestDoc,
    val currentQuestionIndex: Int = 0,
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val flaggedQuestionIds: Set<String> = emptySet(),
    val remainingSeconds: Int = 600,
    val totalDurationSeconds: Int = 600,
    val submitted: Boolean = false,
    val score: Int = 0
)

class MockTestViewModel : ViewModel() {

    private val _examState = MutableStateFlow<ActiveMockExamState?>(null)
    val examState: StateFlow<ActiveMockExamState?> = _examState.asStateFlow()

    private var timerJob: Job? = null
    private var onAutoSubmitCallback: ((ActiveMockExamState) -> Unit)? = null

    fun startTest(test: MockTestDoc, onSubmitted: (ActiveMockExamState) -> Unit) {
        timerJob?.cancel()
        onAutoSubmitCallback = onSubmitted
        val totalSecs = (test.durationMinutes * 60).coerceAtLeast(60)
        _examState.value = ActiveMockExamState(
            test = test,
            currentQuestionIndex = 0,
            selectedAnswers = emptyMap(),
            flaggedQuestionIds = emptySet(),
            remainingSeconds = totalSecs,
            totalDurationSeconds = totalSecs,
            submitted = false,
            score = 0
        )
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _examState.value ?: break
                if (current.submitted) break
                val next = current.remainingSeconds - 1
                if (next <= 0) {
                    submitTest()
                    break
                } else {
                    _examState.value = current.copy(remainingSeconds = next)
                }
            }
        }
    }

    fun selectAnswer(questionId: String, optionIndex: Int) {
        val current = _examState.value ?: return
        if (current.submitted) return
        _examState.value = current.copy(
            selectedAnswers = current.selectedAnswers + (questionId to optionIndex)
        )
    }

    fun toggleFlag(questionId: String) {
        val current = _examState.value ?: return
        if (current.submitted) return
        val nextFlags = if (questionId in current.flaggedQuestionIds) {
            current.flaggedQuestionIds - questionId
        } else {
            current.flaggedQuestionIds + questionId
        }
        _examState.value = current.copy(flaggedQuestionIds = nextFlags)
    }

    fun goToQuestion(index: Int) {
        val current = _examState.value ?: return
        val safeIdx = index.coerceIn(0, (current.test.questions.size - 1).coerceAtLeast(0))
        _examState.value = current.copy(currentQuestionIndex = safeIdx)
    }

    fun submitTest() {
        val current = _examState.value ?: return
        if (current.submitted) return
        timerJob?.cancel()
        val calculatedScore = current.test.questions.count { q ->
            current.selectedAnswers[q.id] == q.correctIndex
        }
        val finished = current.copy(
            submitted = true,
            score = calculatedScore
        )
        _examState.value = finished
        onAutoSubmitCallback?.invoke(finished)
    }

    fun exitExam() {
        timerJob?.cancel()
        _examState.value = null
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
