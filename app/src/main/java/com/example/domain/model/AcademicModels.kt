package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StudyLanguageMode(val label: String) {
    BOTH("EN + తెలుగు"),
    ENGLISH("English"),
    TELUGU("తెలుగు")
}

enum class RegulationYear(val code: String, val badge: String, val summary: String) {
    R2023("2023", "R23", "AU NEP 2023-24 Regulation (Major-Minor UG Framework)"),
    R2024("2024", "R24", "AU Revised 2024-25 Regulation (Updated Skill & Core Credits)"),
    R2025("2025", "R25", "AU 2025-26 Regulation (Modernized Outcome-Based Curriculum)"),
    R2026("2026", "R26", "AU 2026+ Regulation (Latest Updated UG Honours Syllabus)");

    companion object {
        fun fromCode(code: String?): RegulationYear =
            entries.firstOrNull { it.code == code } ?: R2024
    }
}

data class UniversityOption(
    val id: String,
    val name: String,
    val shortName: String,
    val region: String,
    val affiliatedNote: String
)

data class DegreeCourse(
    val id: String,
    val name: String,
    val shortCode: String,
    val stream: String,
    val combinations: List<String>,
    val description: String
)

data class ExamQaItem(
    val id: String,
    val marks: Int,
    val question: String,
    val answerEnglish: String,
    val answerTelugu: String,
    val repeatedYears: String
)

data class ImportantDefinition(
    val term: String,
    val englishMeaning: String,
    val teluguMeaning: String
)

data class ChapterNote(
    val id: String,
    val unitNumber: Int,
    val title: String,
    val englishExplanation: String,
    val teluguExplanation: String,
    val examPrepGuide: String,
    val shortAnswers: List<ExamQaItem>,
    val longAnswers: List<ExamQaItem>,
    val importantQuestions: List<String>,
    val definitions: List<ImportantDefinition>
)

data class SyllabusUnit(
    val unitNumber: Int,
    val title: String,
    val topics: List<String>,
    val hours: Int
)

data class SyllabusDoc(
    val id: String,
    val subjectId: String,
    val courseId: String,
    val regulation: String,
    val semester: Int,
    val paperCode: String,
    val credits: Int,
    val internalMarks: Int,
    val externalMarks: Int,
    val units: List<SyllabusUnit>,
    val textbooks: List<String>,
    val referenceBooks: List<String>
)

data class QuestionPaperDoc(
    val id: String,
    val subjectId: String,
    val subjectName: String,
    val courseId: String,
    val courseName: String,
    val regulation: String,
    val semester: Int,
    val examYear: Int,
    val sessionLabel: String,
    val paperCode: String,
    val durationMinutes: Int,
    val maxMarks: Int,
    val partAShortQuestions: List<String>,
    val partBLongQuestions: List<String>
)

data class MockQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationEnglish: String,
    val explanationTelugu: String,
    val previousYearTag: String
)

data class MockTestDoc(
    val id: String,
    val title: String,
    val subjectId: String,
    val subjectName: String,
    val courseId: String,
    val regulation: String,
    val semester: Int,
    val durationMinutes: Int,
    val sourceTag: String,
    val questions: List<MockQuestion>
)

data class AcademicSubject(
    val id: String,
    val courseId: String,
    val regulation: String,
    val semester: Int,
    val yearNumber: Int,
    val code: String,
    val title: String,
    val credits: Int,
    val overview: String,
    val chapters: List<ChapterNote>,
    val syllabus: SyllabusDoc,
    val paperCategory: String = "Major Core",
    val updateBadge: String? = null
)

data class RegulationUpdateSummary(
    val regulation: String,
    val headline: String,
    val highlights: List<String>
)

// --- Firestore Persisted Models (1:1 parity with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val displayName: String = "AU Student",
    val email: String? = null,
    val photoUrl: String? = null,
    val selectedUniversity: String = "Andhra University (AU)",
    val selectedCourseId: String = "bcom_gen",
    val selectedRegulation: String = "2024",
    val selectedSemester: Int = 1,
    val dailyGoalMinutes: Int = 60,
    val completedMinutesToday: Int = 0,
    val streakDays: Int = 1,
    val completedTopicIds: List<String> = emptyList(),
    val nextExamTitle: String? = null,
    val nextExamDateMillis: Long? = null,
    val masteredQuestionIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SolvedPaperDoc(
    @DocumentId val docId: String = "",
    val paperId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val courseName: String = "",
    val university: String = "Andhra University (AU)",
    val regulation: String = "2024",
    val semester: Int = 1,
    val examYear: Int = 2024,
    val sessionLabel: String = "",
    val solutionsJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StarQuestionDoc(
    @DocumentId val docId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val university: String = "Andhra University (AU)",
    val regulation: String = "2024",
    val semester: Int = 1,
    val unitNumber: Int = 1,
    val starRating: Int = 5,
    val marks: Int = 10,
    val question: String = "",
    val answerEnglish: String = "",
    val answerTelugu: String = "",
    val examTip: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityNoteDoc(
    @DocumentId val docId: String = "",
    val visibility: String = "PUBLIC",
    val authorId: String = "",
    val authorName: String = "Student",
    val university: String = "Andhra University (AU)",
    val courseId: String = "bcom_gen",
    val subjectId: String = "",
    val subjectName: String = "",
    val regulation: String = "2024",
    val semester: Int = 1,
    val unitNumber: Int = 1,
    val title: String = "",
    val englishContent: String = "",
    val teluguContent: String = "",
    val examTip: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecentViewDoc(
    @DocumentId val docId: String = "",
    val itemType: String = "NOTE",
    val itemId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val subjectId: String = "",
    val regulation: String = "2024",
    @ServerTimestamp val viewedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MockAttemptDoc(
    @DocumentId val docId: String = "",
    val mockTestId: String = "",
    val testTitle: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val regulation: String = "2024",
    val semester: Int = 1,
    val score: Int = 0,
    val totalQuestions: Int = 1,
    val durationSeconds: Int = 0,
    @ServerTimestamp val completedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkDoc(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val itemType: String = "NOTE",
    val itemId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val subjectId: String = "",
    val regulation: String = "2024",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentNoteDoc(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val university: String = "Andhra University (AU)",
    val regulation: String = "2024",
    val semester: Int = 1,
    val title: String = "",
    val englishExplanation: String = "",
    val teluguExplanation: String = "",
    val shortAnswer: String = "",
    val longAnswer: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class OfflinePdfItem(
    val fileName: String,
    val displayTitle: String,
    val filePath: String,
    val sizeKb: Long,
    val lastModifiedMillis: Long
)

data class GlobalSearchResult(
    val id: String,
    val type: String, // COURSE, SUBJECT, CHAPTER, TOPIC, PAPER, SYLLABUS
    val title: String,
    val subtitle: String,
    val courseId: String,
    val subjectId: String,
    val regulation: String,
    val semester: Int,
    val academicYear: Int? = null
)
