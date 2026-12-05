package com.example.domain.repository

import com.example.domain.model.BookmarkDoc
import com.example.domain.model.CommunityNoteDoc
import com.example.domain.model.MockAttemptDoc
import com.example.domain.model.RecentViewDoc
import com.example.domain.model.SolvedPaperDoc
import com.example.domain.model.StarQuestionDoc
import com.example.domain.model.StudentNoteDoc
import com.example.domain.model.UserProfileDoc
import kotlinx.coroutines.flow.Flow

/**
 * Common data repository contract backed either by Cloud Firestore (when signed in with Google)
 * or by on-device LocalStudyRepository (when studying without sign-in or build-time credentials).
 */
interface StudyDataRepository {

    val isCloudSynced: Boolean

    suspend fun ensureUserProfile(): Result<Unit>

    fun observeUserProfile(): Flow<UserProfileDoc?>

    suspend fun updateAcademicPreferences(
        university: String,
        courseId: String,
        regulation: String,
        semester: Int
    ): Result<Unit>

    suspend fun updateStudyProgress(
        dailyGoalMinutes: Int,
        completedMinutesToday: Int,
        streakDays: Int,
        completedTopicIds: List<String>
    ): Result<Unit>

    fun observeBookmarks(): Flow<List<BookmarkDoc>>

    suspend fun toggleBookmark(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        subjectId: String,
        regulation: String,
        existingBookmarkDocId: String?
    ): Result<Boolean>

    fun observeStudentNotes(): Flow<List<StudentNoteDoc>>

    suspend fun saveStudentNote(
        subjectId: String,
        subjectName: String,
        university: String,
        regulation: String,
        semester: Int,
        title: String,
        englishExplanation: String,
        teluguExplanation: String,
        shortAnswer: String,
        longAnswer: String
    ): Result<Unit>

    suspend fun deleteStudentNote(noteDocId: String): Result<Unit>

    fun observeRecentViews(): Flow<List<RecentViewDoc>>

    suspend fun recordRecentView(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        subjectId: String,
        regulation: String
    ): Result<Unit>

    fun observeMockAttempts(): Flow<List<MockAttemptDoc>>

    suspend fun recordMockAttempt(
        mockTestId: String,
        testTitle: String,
        subjectId: String,
        subjectName: String,
        regulation: String,
        semester: Int,
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int
    ): Result<Unit>

    suspend fun updateExamCountdownAndMastery(
        nextExamTitle: String?,
        nextExamDateMillis: Long?,
        masteredQuestionIds: List<String>
    ): Result<Unit>

    fun observeSolvedPapers(): Flow<List<SolvedPaperDoc>>

    suspend fun saveSolvedPaper(
        paperId: String,
        subjectId: String,
        subjectName: String,
        courseName: String,
        university: String,
        regulation: String,
        semester: Int,
        examYear: Int,
        sessionLabel: String,
        solutionsJson: String
    ): Result<Unit>

    suspend fun deleteSolvedPaper(docId: String): Result<Unit>

    fun observeStarQuestions(): Flow<List<StarQuestionDoc>>

    suspend fun saveStarQuestion(
        subjectId: String,
        subjectName: String,
        university: String,
        regulation: String,
        semester: Int,
        unitNumber: Int,
        starRating: Int,
        marks: Int,
        question: String,
        answerEnglish: String,
        answerTelugu: String,
        examTip: String
    ): Result<Unit>

    suspend fun deleteStarQuestion(docId: String): Result<Unit>

    fun observeCommunityNotes(regulation: String): Flow<List<CommunityNoteDoc>>

    suspend fun publishCommunityNote(
        authorName: String,
        university: String,
        courseId: String,
        subjectId: String,
        subjectName: String,
        regulation: String,
        semester: Int,
        unitNumber: Int,
        title: String,
        englishContent: String,
        teluguContent: String,
        examTip: String
    ): Result<Unit>

    suspend fun deleteCommunityNote(noteDocId: String): Result<Unit>
}
