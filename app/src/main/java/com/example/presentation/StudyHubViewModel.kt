package com.example.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.OfflinePdfEngine
import com.example.data.catalog.AuAcademicCatalog
import com.example.data.firebase.AiTutorService
import com.example.data.firebase.GeneratedStarQuestion
import com.example.domain.repository.StudyDataRepository
import com.example.data.firebase.SolvedPaperQa
import com.example.domain.model.AcademicSubject
import com.example.domain.model.BookmarkDoc
import com.example.domain.model.CommunityNoteDoc
import com.example.domain.model.GlobalSearchResult
import com.example.domain.model.MockAttemptDoc
import com.example.domain.model.OfflinePdfItem
import com.example.domain.model.QuestionPaperDoc
import com.example.domain.model.RecentViewDoc
import com.example.domain.model.SolvedPaperDoc
import com.example.domain.model.StarQuestionDoc
import com.example.domain.model.StudyLanguageMode
import com.example.domain.model.StudentNoteDoc
import com.example.domain.model.UserProfileDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface StreamUiState<out T> {
    data object Loading : StreamUiState<Nothing>
    data class Success<T>(val data: T) : StreamUiState<T>
    data class Error(val message: String) : StreamUiState<Nothing>
}

data class ActivePdfState(
    val title: String,
    val subtitle: String,
    val file: File
)

class StudyHubViewModel(
    private val repository: StudyDataRepository,
    val pdfEngine: OfflinePdfEngine
) : ViewModel() {

    val isCloudSynced: Boolean
        get() = repository.isCloudSynced

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _languageMode = MutableStateFlow(StudyLanguageMode.BOTH)
    val languageMode: StateFlow<StudyLanguageMode> = _languageMode.asStateFlow()

    private val _offlinePdfs = MutableStateFlow<List<OfflinePdfItem>>(emptyList())
    val offlinePdfs: StateFlow<List<OfflinePdfItem>> = _offlinePdfs.asStateFlow()

    private val _activePdf = MutableStateFlow<ActivePdfState?>(null)
    val activePdf: StateFlow<ActivePdfState?> = _activePdf.asStateFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    // Global Search & Filter state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchCourseFilter = MutableStateFlow<String?>(null)
    val searchCourseFilter: StateFlow<String?> = _searchCourseFilter.asStateFlow()

    private val _searchSemesterFilter = MutableStateFlow<Int?>(null)
    val searchSemesterFilter: StateFlow<Int?> = _searchSemesterFilter.asStateFlow()

    private val _searchYearFilter = MutableStateFlow<Int?>(null)
    val searchYearFilter: StateFlow<Int?> = _searchYearFilter.asStateFlow()

    val profileState: StateFlow<StreamUiState<UserProfileDoc>> = repository.observeUserProfile()
        .map<UserProfileDoc?, StreamUiState<UserProfileDoc>> { profile ->
            StreamUiState.Success(profile ?: UserProfileDoc())
        }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(StreamUiState.Error((fsError ?: error).message ?: "Failed to sync profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    val bookmarksState: StateFlow<StreamUiState<List<BookmarkDoc>>> = repository.observeBookmarks()
        .map<List<BookmarkDoc>, StreamUiState<List<BookmarkDoc>>> { StreamUiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(StreamUiState.Error((fsError ?: error).message ?: "Failed to load bookmarks"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    val studentNotesState: StateFlow<StreamUiState<List<StudentNoteDoc>>> = repository.observeStudentNotes()
        .map<List<StudentNoteDoc>, StreamUiState<List<StudentNoteDoc>>> { StreamUiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(StreamUiState.Error((fsError ?: error).message ?: "Failed to load saved notes"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    val recentViewsState: StateFlow<StreamUiState<List<RecentViewDoc>>> = repository.observeRecentViews()
        .map<List<RecentViewDoc>, StreamUiState<List<RecentViewDoc>>> { StreamUiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(StreamUiState.Error((fsError ?: error).message ?: "Failed to load recent history"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    val mockAttemptsState: StateFlow<StreamUiState<List<MockAttemptDoc>>> = repository.observeMockAttempts()
        .map<List<MockAttemptDoc>, StreamUiState<List<MockAttemptDoc>>> { StreamUiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(StreamUiState.Error((fsError ?: error).message ?: "Failed to load mock history"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    val solvedPapersState: StateFlow<StreamUiState<List<SolvedPaperDoc>>> = repository.observeSolvedPapers()
        .map<List<SolvedPaperDoc>, StreamUiState<List<SolvedPaperDoc>>> { StreamUiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(StreamUiState.Error((fsError ?: error).message ?: "Failed to load solved papers"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    val starQuestionsState: StateFlow<StreamUiState<List<StarQuestionDoc>>> = repository.observeStarQuestions()
        .map<List<StarQuestionDoc>, StreamUiState<List<StarQuestionDoc>>> { StreamUiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(StreamUiState.Error((fsError ?: error).message ?: "Failed to load Star Qs"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val communityNotesState: StateFlow<StreamUiState<List<CommunityNoteDoc>>> = profileState
        .map { state -> (state as? StreamUiState.Success)?.data?.selectedRegulation ?: "2024" }
        .distinctUntilChanged()
        .flatMapLatest { reg ->
            repository.observeCommunityNotes(reg)
                .map<List<CommunityNoteDoc>, StreamUiState<List<CommunityNoteDoc>>> { StreamUiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(StreamUiState.Error((fsError ?: error).message ?: "Failed to load peer notes"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamUiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
        refreshOfflinePdfs()
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun currentProfile(): UserProfileDoc =
        (profileState.value as? StreamUiState.Success)?.data ?: UserProfileDoc()

    fun setLanguageMode(mode: StudyLanguageMode) {
        _languageMode.value = mode
    }

    fun updateAcademicSelection(
        university: String,
        courseId: String,
        regulation: String,
        semester: Int
    ) {
        viewModelScope.launch {
            repository.ensureUserProfile()
            val result = repository.updateAcademicPreferences(university, courseId, regulation, semester)
            if (result.isSuccess) {
                _snackbarMessage.tryEmit("Updated: $university • R$regulation • Sem $semester")
            } else {
                _snackbarMessage.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to update preferences")
            }
        }
    }

    fun updateSemesterQuick(semester: Int) {
        val p = currentProfile()
        updateAcademicSelection(p.selectedUniversity, p.selectedCourseId, p.selectedRegulation, semester)
    }

    fun updateRegulationQuick(regulation: String) {
        val p = currentProfile()
        updateAcademicSelection(p.selectedUniversity, p.selectedCourseId, regulation, p.selectedSemester)
    }

    fun updateCourseQuick(courseId: String) {
        val p = currentProfile()
        updateAcademicSelection(p.selectedUniversity, courseId, p.selectedRegulation, p.selectedSemester)
    }

    fun toggleTopicCompleted(topicId: String) {
        val p = currentProfile()
        val updated = if (topicId in p.completedTopicIds) {
            p.completedTopicIds - topicId
        } else {
            p.completedTopicIds + topicId
        }
        val addedMinutes = if (topicId !in p.completedTopicIds) 10 else 0
        viewModelScope.launch {
            val res = repository.updateStudyProgress(
                dailyGoalMinutes = p.dailyGoalMinutes,
                completedMinutesToday = (p.completedMinutesToday + addedMinutes).coerceAtMost(1440),
                streakDays = p.streakDays.coerceAtLeast(1),
                completedTopicIds = updated
            )
            if (res.isSuccess) {
                _snackbarMessage.tryEmit(
                    if (topicId in updated) "Topic marked complete (+10 min logged)" else "Topic unmarked"
                )
            }
        }
    }

    fun logStudyMinutes(minutesToAdd: Int) {
        val p = currentProfile()
        val nextMinutes = (p.completedMinutesToday + minutesToAdd).coerceIn(0, 1440)
        val nextStreak = if (nextMinutes >= p.dailyGoalMinutes && p.completedMinutesToday < p.dailyGoalMinutes) {
            p.streakDays + 1
        } else {
            p.streakDays
        }
        viewModelScope.launch {
            val res = repository.updateStudyProgress(
                dailyGoalMinutes = p.dailyGoalMinutes,
                completedMinutesToday = nextMinutes,
                streakDays = nextStreak,
                completedTopicIds = p.completedTopicIds
            )
            if (res.isSuccess) {
                _snackbarMessage.tryEmit("Logged +$minutesToAdd study mins ($nextMinutes/${p.dailyGoalMinutes}m today)")
            }
        }
    }

    fun updateDailyGoal(goalMinutes: Int) {
        val p = currentProfile()
        val safeGoal = goalMinutes.coerceIn(15, 360)
        viewModelScope.launch {
            val res = repository.updateStudyProgress(
                dailyGoalMinutes = safeGoal,
                completedMinutesToday = p.completedMinutesToday,
                streakDays = p.streakDays,
                completedTopicIds = p.completedTopicIds
            )
            if (res.isSuccess) {
                _snackbarMessage.tryEmit("Daily study goal set to $safeGoal mins")
            }
        }
    }

    fun toggleBookmark(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        subjectId: String,
        regulation: String
    ) {
        val currentBookmarks = (bookmarksState.value as? StreamUiState.Success)?.data.orEmpty()
        val existing = currentBookmarks.firstOrNull { it.itemType == itemType && it.itemId == itemId }
        viewModelScope.launch {
            val res = repository.toggleBookmark(
                itemType = itemType,
                itemId = itemId,
                title = title,
                subtitle = subtitle,
                subjectId = subjectId,
                regulation = regulation,
                existingBookmarkDocId = existing?.docId
            )
            res.onSuccess { saved ->
                val target = if (isCloudSynced) "cloud" else "device"
                _snackbarMessage.tryEmit(if (saved) "Bookmarked to $target" else "Removed from bookmarks")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Bookmark update failed")
            }
        }
    }

    fun recordRecentView(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        subjectId: String,
        regulation: String
    ) {
        viewModelScope.launch {
            repository.recordRecentView(itemType, itemId, title, subtitle, subjectId, regulation)
        }
    }

    fun saveAiStudentNote(
        subject: AcademicSubject,
        title: String,
        englishExplanation: String,
        teluguExplanation: String,
        shortAnswer: String,
        longAnswer: String
    ) {
        val p = currentProfile()
        viewModelScope.launch {
            val res = repository.saveStudentNote(
                subjectId = subject.id,
                subjectName = subject.title,
                university = p.selectedUniversity,
                regulation = subject.regulation,
                semester = subject.semester,
                title = title,
                englishExplanation = englishExplanation,
                teluguExplanation = teluguExplanation,
                shortAnswer = shortAnswer,
                longAnswer = longAnswer
            )
            res.onSuccess {
                val target = if (isCloudSynced) "cloud" else "device"
                _snackbarMessage.tryEmit("Saved bilingual AI note to $target")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Could not save note")
            }
        }
    }

    fun deleteStudentNote(noteDocId: String) {
        viewModelScope.launch {
            val res = repository.deleteStudentNote(noteDocId)
            res.onSuccess {
                _snackbarMessage.tryEmit("Deleted note")
            }
        }
    }

    fun recordMockAttempt(
        mockTestId: String,
        testTitle: String,
        subjectId: String,
        subjectName: String,
        regulation: String,
        semester: Int,
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int
    ) {
        viewModelScope.launch {
            val res = repository.recordMockAttempt(
                mockTestId = mockTestId,
                testTitle = testTitle,
                subjectId = subjectId,
                subjectName = subjectName,
                regulation = regulation,
                semester = semester,
                score = score,
                totalQuestions = totalQuestions,
                durationSeconds = durationSeconds
            )
            if (res.isSuccess) {
                logStudyMinutes((durationSeconds / 60).coerceAtLeast(5))
            }
        }
    }

    // --- Offline PDF Generation, Viewing & Sharing ---

    fun refreshOfflinePdfs() {
        _offlinePdfs.value = pdfEngine.listOfflinePdfs()
    }

    fun openOrDownloadQuestionPaper(paper: QuestionPaperDoc, openImmediately: Boolean) {
        val uni = AuAcademicCatalog.getUniversityByName(currentProfile().selectedUniversity)
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            try {
                val file = pdfEngine.generateOrGetQuestionPaperPdf(paper, uni.name, uni.shortName)
                refreshOfflinePdfs()
                recordRecentView(
                    itemType = "PAPER",
                    itemId = paper.id,
                    title = "${paper.subjectName} (${paper.sessionLabel} ${paper.examYear})",
                    subtitle = "${paper.courseName} • Sem ${paper.semester} • R${paper.regulation}",
                    subjectId = paper.subjectId,
                    regulation = paper.regulation
                )
                if (openImmediately) {
                    _activePdf.value = ActivePdfState(
                        title = "${paper.subjectName} — ${paper.sessionLabel} ${paper.examYear}",
                        subtitle = "${uni.shortName} • ${paper.courseName} • Sem ${paper.semester} • ${paper.paperCode}",
                        file = file
                    )
                } else {
                    _snackbarMessage.tryEmit("Saved offline PDF (${file.length() / 1024} KB)")
                }
            } catch (e: Exception) {
                _snackbarMessage.tryEmit(e.localizedMessage ?: "PDF creation failed")
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }

    fun openOrDownloadSyllabus(subject: AcademicSubject, openImmediately: Boolean) {
        val uni = AuAcademicCatalog.getUniversityByName(currentProfile().selectedUniversity)
        val courseName = AuAcademicCatalog.getCourseById(subject.courseId).name
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            try {
                val file = pdfEngine.generateOrGetSyllabusPdf(subject, courseName, uni.name, uni.shortName)
                refreshOfflinePdfs()
                recordRecentView(
                    itemType = "SYLLABUS",
                    itemId = subject.syllabus.id,
                    title = "${subject.title} Official Syllabus",
                    subtitle = "$courseName • Sem ${subject.semester} • R${subject.regulation}",
                    subjectId = subject.id,
                    regulation = subject.regulation
                )
                if (openImmediately) {
                    _activePdf.value = ActivePdfState(
                        title = "${subject.title} — Official Syllabus",
                        subtitle = "${uni.shortName} • $courseName • Sem ${subject.semester} • R${subject.regulation}",
                        file = file
                    )
                } else {
                    _snackbarMessage.tryEmit("Syllabus PDF saved offline")
                }
            } catch (e: Exception) {
                _snackbarMessage.tryEmit(e.localizedMessage ?: "Syllabus PDF failed")
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }

    fun openOfflinePdfFile(item: OfflinePdfItem) {
        val file = File(item.filePath)
        if (file.exists()) {
            _activePdf.value = ActivePdfState(
                title = item.displayTitle,
                subtitle = "Offline Cached PDF • ${item.sizeKb} KB",
                file = file
            )
        } else {
            refreshOfflinePdfs()
            _snackbarMessage.tryEmit("PDF file no longer exists")
        }
    }

    fun deleteOfflinePdf(item: OfflinePdfItem) {
        if (pdfEngine.deleteOfflinePdf(item.filePath)) {
            refreshOfflinePdfs()
            _snackbarMessage.tryEmit("Removed offline PDF")
        }
    }

    fun closePdfViewer() {
        _activePdf.value = null
    }

    fun sharePdf(file: File, title: String) {
        try {
            pdfEngine.sharePdf(file, title)
        } catch (e: Exception) {
            _snackbarMessage.tryEmit("Unable to share PDF: ${e.localizedMessage}")
        }
    }

    fun shareMaterialText(title: String, body: String) {
        try {
            pdfEngine.shareStudyText(title, body)
        } catch (e: Exception) {
            _snackbarMessage.tryEmit("Unable to share material")
        }
    }

    // --- Global Search & Filtering ---

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilters(courseId: String?, semester: Int?, examYear: Int?) {
        _searchCourseFilter.value = courseId
        _searchSemesterFilter.value = semester
        _searchYearFilter.value = examYear
    }

    fun performGlobalSearch(regulation: String): List<GlobalSearchResult> {
        return AuAcademicCatalog.globalSearch(
            query = _searchQuery.value,
            regulationFilter = regulation,
            courseFilterId = _searchCourseFilter.value,
            semesterFilter = _searchSemesterFilter.value,
            examYearFilter = _searchYearFilter.value
        )
    }

    // --- SIA Exam Ready Actions: Countdown, LMR Mastery, Live Star Qs, Solved Papers & Peer Notes ---

    fun updateExamCountdown(examTitle: String, examDateMillis: Long) {
        val p = currentProfile()
        val cleanTitle = examTitle.trim().take(120).ifBlank { "Semester Exams" }
        viewModelScope.launch {
            repository.ensureUserProfile()
            val res = repository.updateExamCountdownAndMastery(
                nextExamTitle = cleanTitle,
                nextExamDateMillis = examDateMillis.coerceAtLeast(0L),
                masteredQuestionIds = p.masteredQuestionIds
            )
            res.onSuccess {
                _snackbarMessage.tryEmit("Exam countdown updated: $cleanTitle")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Could not save exam countdown")
            }
        }
    }

    fun toggleStarQuestionMastered(questionId: String) {
        val p = currentProfile()
        val updated = if (questionId in p.masteredQuestionIds) {
            p.masteredQuestionIds - questionId
        } else {
            p.masteredQuestionIds + questionId
        }
        viewModelScope.launch {
            repository.ensureUserProfile()
            val res = repository.updateExamCountdownAndMastery(
                nextExamTitle = p.nextExamTitle,
                nextExamDateMillis = p.nextExamDateMillis,
                masteredQuestionIds = updated
            )
            res.onSuccess {
                if (questionId in updated) {
                    _snackbarMessage.tryEmit("Marked mastered in LMR checklist")
                }
            }
        }
    }

    fun saveGeneratedStarQuestions(subject: AcademicSubject, items: List<GeneratedStarQuestion>) {
        val p = currentProfile()
        viewModelScope.launch {
            var savedCount = 0
            items.forEach { q ->
                val res = repository.saveStarQuestion(
                    subjectId = subject.id,
                    subjectName = subject.title,
                    university = p.selectedUniversity,
                    regulation = subject.regulation,
                    semester = subject.semester,
                    unitNumber = q.unitNumber,
                    starRating = q.starRating,
                    marks = q.marks,
                    question = q.question,
                    answerEnglish = q.answerEnglish,
                    answerTelugu = q.answerTelugu,
                    examTip = q.examTip
                )
                if (res.isSuccess) savedCount++
            }
            if (savedCount > 0) {
                _snackbarMessage.tryEmit("Saved $savedCount live AI Star Qs to your LMR bank")
            }
        }
    }

    fun deleteStarQuestion(docId: String) {
        viewModelScope.launch {
            repository.deleteStarQuestion(docId).onSuccess {
                _snackbarMessage.tryEmit("Removed Star Q from LMR bank")
            }
        }
    }

    fun saveSolvedPaper(paper: QuestionPaperDoc, solutions: List<SolvedPaperQa>) {
        val p = currentProfile()
        val json = AiTutorService.serializeSolvedPaper(solutions)
        viewModelScope.launch {
            val res = repository.saveSolvedPaper(
                paperId = paper.id,
                subjectId = paper.subjectId,
                subjectName = paper.subjectName,
                courseName = paper.courseName,
                university = p.selectedUniversity,
                regulation = paper.regulation,
                semester = paper.semester,
                examYear = paper.examYear,
                sessionLabel = paper.sessionLabel,
                solutionsJson = json
            )
            res.onSuccess {
                val target = if (isCloudSynced) "cloud" else "device"
                _snackbarMessage.tryEmit("Saved AI-solved paper (${solutions.size} answers) to $target")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Failed to save solved paper")
            }
        }
    }

    fun openOrDownloadSolvedPaperPdf(
        paper: QuestionPaperDoc,
        solutions: List<SolvedPaperQa>,
        openImmediately: Boolean
    ) {
        val uni = AuAcademicCatalog.getUniversityByName(currentProfile().selectedUniversity)
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            try {
                val file = pdfEngine.generateOrGetSolvedPaperPdf(paper, solutions, uni.name, uni.shortName)
                refreshOfflinePdfs()
                if (openImmediately) {
                    _activePdf.value = ActivePdfState(
                        title = "${paper.subjectName} — AI-Solved Paper (${paper.examYear})",
                        subtitle = "${uni.shortName} • ${paper.courseName} • Sem ${paper.semester} • R${paper.regulation}",
                        file = file
                    )
                } else {
                    _snackbarMessage.tryEmit("Solved Paper PDF saved offline (${file.length() / 1024} KB)")
                }
            } catch (e: Exception) {
                _snackbarMessage.tryEmit(e.localizedMessage ?: "Solved PDF export failed")
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }

    fun publishCommunityNote(
        subject: AcademicSubject,
        unitNumber: Int,
        title: String,
        englishContent: String,
        teluguContent: String,
        examTip: String
    ) {
        val p = currentProfile()
        viewModelScope.launch {
            val res = repository.publishCommunityNote(
                authorName = p.displayName.ifBlank { "AU Student" },
                university = p.selectedUniversity,
                courseId = subject.courseId,
                subjectId = subject.id,
                subjectName = subject.title,
                regulation = subject.regulation,
                semester = subject.semester,
                unitNumber = unitNumber,
                title = title,
                englishContent = englishContent,
                teluguContent = teluguContent,
                examTip = examTip
            )
            res.onSuccess {
                _snackbarMessage.tryEmit(
                    if (isCloudSynced) {
                        "Published peer note to R${subject.regulation} community"
                    } else {
                        "Saved study note on device (sign in anytime for cloud sync)"
                    }
                )
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Could not publish note")
            }
        }
    }

    fun deleteCommunityNote(docId: String) {
        viewModelScope.launch {
            repository.deleteCommunityNote(docId).onSuccess {
                _snackbarMessage.tryEmit("Deleted your peer note")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Could not delete peer note")
            }
        }
    }
}
