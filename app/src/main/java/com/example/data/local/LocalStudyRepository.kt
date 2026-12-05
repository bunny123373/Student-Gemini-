package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.domain.model.BookmarkDoc
import com.example.domain.model.CommunityNoteDoc
import com.example.domain.model.MockAttemptDoc
import com.example.domain.model.RecentViewDoc
import com.example.domain.model.RegulationYear
import com.example.domain.model.SolvedPaperDoc
import com.example.domain.model.StarQuestionDoc
import com.example.domain.model.StudentNoteDoc
import com.example.domain.model.UserProfileDoc
import com.example.domain.repository.StudyDataRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private const val LOCAL_REPO_TAG = "LocalStudyRepo"
private const val LOCAL_USER_ID = "local_student"

private data class LocalStudyState(
    val profile: UserProfileDoc = UserProfileDoc(
        docId = LOCAL_USER_ID,
        userId = LOCAL_USER_ID,
        displayName = "AU Student"
    ),
    val bookmarks: List<BookmarkDoc> = emptyList(),
    val studentNotes: List<StudentNoteDoc> = emptyList(),
    val recentViews: List<RecentViewDoc> = emptyList(),
    val mockAttempts: List<MockAttemptDoc> = emptyList(),
    val solvedPapers: List<SolvedPaperDoc> = emptyList(),
    val starQuestions: List<StarQuestionDoc> = emptyList(),
    val communityNotes: List<CommunityNoteDoc> = emptyList()
)

/**
 * On-device persistent StudyDataRepository used whenever the student enters without signing in
 * (or when Google Sign-In credentials are not configured in an external CI build).
 * Performs zero Firestore calls and requires zero environment variables or secrets.
 */
class LocalStudyRepository(context: Context) : StudyDataRepository {

    override val isCloudSynced: Boolean = false

    private val storageFile = File(context.applicationContext.filesDir, "local_study_hub_state.json")
    private val mutex = Mutex()
    private val stateFlow = MutableStateFlow(LocalStudyState())

    @Volatile
    private var isLoaded = false

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "item" }

    private suspend fun ensureLoaded() {
        if (isLoaded) return
        mutex.withLock {
            if (isLoaded) return@withLock
            val loaded = withContext(Dispatchers.IO) { readFromDisk() }
            if (loaded != null) {
                stateFlow.value = loaded
            }
            isLoaded = true
        }
    }

    private suspend fun updateState(transform: (LocalStudyState) -> LocalStudyState) {
        ensureLoaded()
        mutex.withLock {
            val next = transform(stateFlow.value)
            stateFlow.value = next
            withContext(Dispatchers.IO) { writeToDisk(next) }
        }
    }

    override suspend fun ensureUserProfile(): Result<Unit> = runCatching {
        ensureLoaded()
    }

    override fun observeUserProfile(): Flow<UserProfileDoc?> = flow {
        ensureLoaded()
        emitAll(stateFlow.map { it.profile })
    }

    override suspend fun updateAcademicPreferences(
        university: String,
        courseId: String,
        regulation: String,
        semester: Int
    ): Result<Unit> = runCatching {
        val cleanUni = university.trim().take(120).ifBlank { "Andhra University (AU)" }
        val cleanCourse = courseId.trim().take(80).ifBlank { "bcom_gen" }
        val cleanReg = RegulationYear.fromCode(regulation).code
        val cleanSem = semester.coerceIn(1, 6)
        updateState { current ->
            current.copy(
                profile = current.profile.copy(
                    selectedUniversity = cleanUni,
                    selectedCourseId = cleanCourse,
                    selectedRegulation = cleanReg,
                    selectedSemester = cleanSem,
                    updatedAt = Timestamp.now()
                )
            )
        }
    }

    override suspend fun updateStudyProgress(
        dailyGoalMinutes: Int,
        completedMinutesToday: Int,
        streakDays: Int,
        completedTopicIds: List<String>
    ): Result<Unit> = runCatching {
        updateState { current ->
            current.copy(
                profile = current.profile.copy(
                    dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 600),
                    completedMinutesToday = completedMinutesToday.coerceIn(0, 1440),
                    streakDays = streakDays.coerceIn(0, 3650),
                    completedTopicIds = completedTopicIds.distinct().take(500),
                    updatedAt = Timestamp.now()
                )
            )
        }
    }

    override fun observeBookmarks(): Flow<List<BookmarkDoc>> = flow {
        ensureLoaded()
        emitAll(
            stateFlow.map { state ->
                state.bookmarks.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        )
    }

    override suspend fun toggleBookmark(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        subjectId: String,
        regulation: String,
        existingBookmarkDocId: String?
    ): Result<Boolean> = runCatching {
        if (!existingBookmarkDocId.isNullOrBlank()) {
            updateState { current ->
                current.copy(bookmarks = current.bookmarks.filterNot { it.docId == existingBookmarkDocId })
            }
            false
        } else {
            val safeId = sanitizeId("${LOCAL_USER_ID}_${itemType}_$itemId")
            val validType = if (itemType in setOf("NOTE", "MATERIAL", "PAPER", "SYLLABUS", "QUESTION")) itemType else "NOTE"
            val doc = BookmarkDoc(
                docId = safeId,
                userId = LOCAL_USER_ID,
                itemType = validType,
                itemId = itemId.take(128).ifBlank { "item" },
                title = title.take(200).ifBlank { "Saved Material" },
                subtitle = subtitle.take(250),
                subjectId = subjectId.take(128).ifBlank { "subject" },
                regulation = RegulationYear.fromCode(regulation).code,
                createdAt = Timestamp.now()
            )
            updateState { current ->
                current.copy(
                    bookmarks = listOf(doc) + current.bookmarks.filterNot { it.docId == safeId }
                )
            }
            true
        }
    }

    override fun observeStudentNotes(): Flow<List<StudentNoteDoc>> = flow {
        ensureLoaded()
        emitAll(
            stateFlow.map { state ->
                state.studentNotes.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
        )
    }

    override suspend fun saveStudentNote(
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
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val doc = StudentNoteDoc(
            docId = "note_${UUID.randomUUID().toString().take(12)}",
            userId = LOCAL_USER_ID,
            subjectId = subjectId.take(128).ifBlank { "general" },
            subjectName = subjectName.take(160).ifBlank { "Degree Subject" },
            university = university.take(120).ifBlank { "Andhra University (AU)" },
            regulation = RegulationYear.fromCode(regulation).code,
            semester = semester.coerceIn(1, 6),
            title = title.trim().take(200).ifBlank { "AI Study Note" },
            englishExplanation = englishExplanation.trim().take(12000).ifBlank { "Study explanation" },
            teluguExplanation = teluguExplanation.trim().take(12000),
            shortAnswer = shortAnswer.trim().take(4000),
            longAnswer = longAnswer.trim().take(12000),
            createdAt = now,
            updatedAt = now
        )
        updateState { current ->
            current.copy(studentNotes = listOf(doc) + current.studentNotes)
        }
    }

    override suspend fun deleteStudentNote(noteDocId: String): Result<Unit> = runCatching {
        updateState { current ->
            current.copy(studentNotes = current.studentNotes.filterNot { it.docId == noteDocId })
        }
    }

    override fun observeRecentViews(): Flow<List<RecentViewDoc>> = flow {
        ensureLoaded()
        emitAll(
            stateFlow.map { state ->
                state.recentViews
                    .sortedByDescending { it.viewedAt?.seconds ?: 0L }
                    .take(15)
            }
        )
    }

    override suspend fun recordRecentView(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        subjectId: String,
        regulation: String
    ): Result<Unit> = runCatching {
        val safeId = sanitizeId("${itemType}_$itemId")
        val validType = if (itemType in setOf("NOTE", "MATERIAL", "PAPER", "SYLLABUS")) itemType else "NOTE"
        val doc = RecentViewDoc(
            docId = safeId,
            itemType = validType,
            itemId = itemId.take(128).ifBlank { "item" },
            title = title.take(200).ifBlank { "Study Material" },
            subtitle = subtitle.take(250),
            subjectId = subjectId.take(128).ifBlank { "subject" },
            regulation = RegulationYear.fromCode(regulation).code,
            viewedAt = Timestamp.now()
        )
        updateState { current ->
            val updated = listOf(doc) + current.recentViews.filterNot { it.docId == safeId }
            current.copy(recentViews = updated.take(15))
        }
    }

    override fun observeMockAttempts(): Flow<List<MockAttemptDoc>> = flow {
        ensureLoaded()
        emitAll(
            stateFlow.map { state ->
                state.mockAttempts.sortedByDescending { it.completedAt?.seconds ?: 0L }
            }
        )
    }

    override suspend fun recordMockAttempt(
        mockTestId: String,
        testTitle: String,
        subjectId: String,
        subjectName: String,
        regulation: String,
        semester: Int,
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int
    ): Result<Unit> = runCatching {
        val safeTotal = totalQuestions.coerceIn(1, 200)
        val safeScore = score.coerceIn(0, safeTotal)
        val doc = MockAttemptDoc(
            docId = "mock_${UUID.randomUUID().toString().take(12)}",
            mockTestId = mockTestId.take(128).ifBlank { "mock_test" },
            testTitle = testTitle.take(200).ifBlank { "AU Mock Exam" },
            subjectId = subjectId.take(128).ifBlank { "subject" },
            subjectName = subjectName.take(160).ifBlank { "Subject" },
            regulation = RegulationYear.fromCode(regulation).code,
            semester = semester.coerceIn(1, 6),
            score = safeScore,
            totalQuestions = safeTotal,
            durationSeconds = durationSeconds.coerceIn(0, 18000),
            completedAt = Timestamp.now()
        )
        updateState { current ->
            current.copy(mockAttempts = listOf(doc) + current.mockAttempts)
        }
    }

    override suspend fun updateExamCountdownAndMastery(
        nextExamTitle: String?,
        nextExamDateMillis: Long?,
        masteredQuestionIds: List<String>
    ): Result<Unit> = runCatching {
        updateState { current ->
            current.copy(
                profile = current.profile.copy(
                    nextExamTitle = nextExamTitle?.trim()?.take(120) ?: current.profile.nextExamTitle,
                    nextExamDateMillis = if (nextExamDateMillis != null && nextExamDateMillis >= 0L) {
                        nextExamDateMillis
                    } else {
                        current.profile.nextExamDateMillis
                    },
                    masteredQuestionIds = masteredQuestionIds.distinct().take(500),
                    updatedAt = Timestamp.now()
                )
            )
        }
    }

    override fun observeSolvedPapers(): Flow<List<SolvedPaperDoc>> = flow {
        ensureLoaded()
        emitAll(
            stateFlow.map { state ->
                state.solvedPapers.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
        )
    }

    override suspend fun saveSolvedPaper(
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
    ): Result<Unit> = runCatching {
        val safeId = sanitizeId(paperId)
        val now = Timestamp.now()
        val cleanJson = solutionsJson.take(60000).ifBlank { "[]" }
        updateState { current ->
            val existing = current.solvedPapers.firstOrNull { it.docId == safeId }
            val updatedDoc = if (existing != null) {
                existing.copy(solutionsJson = cleanJson, updatedAt = now)
            } else {
                SolvedPaperDoc(
                    docId = safeId,
                    paperId = paperId.take(128).ifBlank { safeId },
                    subjectId = subjectId.take(128).ifBlank { "subject" },
                    subjectName = subjectName.take(160).ifBlank { "Degree Subject" },
                    courseName = courseName.take(120).ifBlank { "Degree Course" },
                    university = university.take(120).ifBlank { "Andhra University (AU)" },
                    regulation = RegulationYear.fromCode(regulation).code,
                    semester = semester.coerceIn(1, 6),
                    examYear = examYear.coerceIn(2018, 2035),
                    sessionLabel = sessionLabel.take(60).ifBlank { "Regular" },
                    solutionsJson = cleanJson,
                    createdAt = now,
                    updatedAt = now
                )
            }
            current.copy(
                solvedPapers = listOf(updatedDoc) + current.solvedPapers.filterNot { it.docId == safeId }
            )
        }
    }

    override suspend fun deleteSolvedPaper(docId: String): Result<Unit> = runCatching {
        updateState { current ->
            current.copy(solvedPapers = current.solvedPapers.filterNot { it.docId == docId })
        }
    }

    override fun observeStarQuestions(): Flow<List<StarQuestionDoc>> = flow {
        ensureLoaded()
        emitAll(
            stateFlow.map { state ->
                state.starQuestions.sortedWith(
                    compareByDescending<StarQuestionDoc> { it.starRating }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
        )
    }

    override suspend fun saveStarQuestion(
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
    ): Result<Unit> = runCatching {
        val doc = StarQuestionDoc(
            docId = "star_${UUID.randomUUID().toString().take(12)}",
            subjectId = subjectId.take(128).ifBlank { "subject" },
            subjectName = subjectName.take(160).ifBlank { "Degree Subject" },
            university = university.take(120).ifBlank { "Andhra University (AU)" },
            regulation = RegulationYear.fromCode(regulation).code,
            semester = semester.coerceIn(1, 6),
            unitNumber = unitNumber.coerceIn(1, 5),
            starRating = starRating.coerceIn(3, 5),
            marks = if (marks <= 6) 5 else 10,
            question = question.trim().take(500).let { if (it.length < 3) "Important Exam Question" else it },
            answerEnglish = answerEnglish.trim().take(12000).ifBlank { "Structured exam explanation." },
            answerTelugu = answerTelugu.trim().take(12000),
            examTip = examTip.trim().take(1000),
            createdAt = Timestamp.now()
        )
        updateState { current ->
            current.copy(starQuestions = listOf(doc) + current.starQuestions)
        }
    }

    override suspend fun deleteStarQuestion(docId: String): Result<Unit> = runCatching {
        updateState { current ->
            current.copy(starQuestions = current.starQuestions.filterNot { it.docId == docId })
        }
    }

    override fun observeCommunityNotes(regulation: String): Flow<List<CommunityNoteDoc>> = flow {
        ensureLoaded()
        val cleanReg = RegulationYear.fromCode(regulation).code
        emitAll(
            stateFlow.map { state ->
                state.communityNotes
                    .filter { it.regulation == cleanReg }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
        )
    }

    override suspend fun publishCommunityNote(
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
    ): Result<Unit> = runCatching {
        val cleanTitle = title.trim().take(200)
        val cleanEn = englishContent.trim().take(12000)
        require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
        require(cleanEn.length >= 10) { "Please write at least 10 characters of real study notes." }
        val now = Timestamp.now()
        val doc = CommunityNoteDoc(
            docId = "cnote_${UUID.randomUUID().toString().take(12)}",
            visibility = "PUBLIC",
            authorId = LOCAL_USER_ID,
            authorName = authorName.trim().take(100).ifBlank { "AU Student" },
            university = university.trim().take(120).ifBlank { "Andhra University (AU)" },
            courseId = courseId.trim().take(80).ifBlank { "bcom_gen" },
            subjectId = subjectId.trim().take(128).ifBlank { "general" },
            subjectName = subjectName.trim().take(160).ifBlank { "Degree Subject" },
            regulation = RegulationYear.fromCode(regulation).code,
            semester = semester.coerceIn(1, 6),
            unitNumber = unitNumber.coerceIn(1, 5),
            title = cleanTitle,
            englishContent = cleanEn,
            teluguContent = teluguContent.trim().take(12000),
            examTip = examTip.trim().take(1000),
            createdAt = now,
            updatedAt = now
        )
        updateState { current ->
            current.copy(communityNotes = listOf(doc) + current.communityNotes)
        }
    }

    override suspend fun deleteCommunityNote(noteDocId: String): Result<Unit> = runCatching {
        updateState { current ->
            current.copy(communityNotes = current.communityNotes.filterNot { it.docId == noteDocId })
        }
    }

    // --- JSON Disk Serialization (Atomic Write, Zero Extra Dependencies) ---

    private fun writeToDisk(state: LocalStudyState) {
        try {
            val root = JSONObject().apply {
                put("profile", encodeProfile(state.profile))
                put("bookmarks", JSONArray().apply { state.bookmarks.forEach { put(encodeBookmark(it)) } })
                put("studentNotes", JSONArray().apply { state.studentNotes.forEach { put(encodeStudentNote(it)) } })
                put("recentViews", JSONArray().apply { state.recentViews.forEach { put(encodeRecentView(it)) } })
                put("mockAttempts", JSONArray().apply { state.mockAttempts.forEach { put(encodeMockAttempt(it)) } })
                put("solvedPapers", JSONArray().apply { state.solvedPapers.forEach { put(encodeSolvedPaper(it)) } })
                put("starQuestions", JSONArray().apply { state.starQuestions.forEach { put(encodeStarQuestion(it)) } })
                put("communityNotes", JSONArray().apply { state.communityNotes.forEach { put(encodeCommunityNote(it)) } })
            }
            val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmpFile.writeText(root.toString())
            if (!tmpFile.renameTo(storageFile)) {
                storageFile.writeText(root.toString())
                tmpFile.delete()
            }
        } catch (e: Exception) {
            Log.w(LOCAL_REPO_TAG, "Failed to persist local study state: ${e.message}")
        }
    }

    private fun readFromDisk(): LocalStudyState? {
        if (!storageFile.exists()) return null
        return try {
            val root = JSONObject(storageFile.readText())
            LocalStudyState(
                profile = root.optJSONObject("profile")?.let(::decodeProfile) ?: LocalStudyState().profile,
                bookmarks = root.optJSONArray("bookmarks").toObjList(::decodeBookmark),
                studentNotes = root.optJSONArray("studentNotes").toObjList(::decodeStudentNote),
                recentViews = root.optJSONArray("recentViews").toObjList(::decodeRecentView),
                mockAttempts = root.optJSONArray("mockAttempts").toObjList(::decodeMockAttempt),
                solvedPapers = root.optJSONArray("solvedPapers").toObjList(::decodeSolvedPaper),
                starQuestions = root.optJSONArray("starQuestions").toObjList(::decodeStarQuestion),
                communityNotes = root.optJSONArray("communityNotes").toObjList(::decodeCommunityNote)
            )
        } catch (e: Exception) {
            Log.w(LOCAL_REPO_TAG, "Failed to read local study state, resetting cleanly: ${e.message}")
            null
        }
    }

    private fun <T> JSONArray?.toObjList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return buildList(length()) {
            for (i in 0 until length()) {
                optJSONObject(i)?.let { add(mapper(it)) }
            }
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList(length()) {
            for (i in 0 until length()) {
                val v = optString(i, "")
                if (v.isNotBlank()) add(v)
            }
        }
    }

    private fun encodeStringList(items: List<String>): JSONArray =
        JSONArray().apply { items.forEach { put(it) } }

    private fun decodeTimestamp(seconds: Long): Timestamp? =
        if (seconds > 0L) Timestamp(seconds, 0) else null

    private fun encodeProfile(p: UserProfileDoc) = JSONObject().apply {
        put("docId", p.docId)
        put("userId", p.userId)
        put("displayName", p.displayName)
        put("selectedUniversity", p.selectedUniversity)
        put("selectedCourseId", p.selectedCourseId)
        put("selectedRegulation", p.selectedRegulation)
        put("selectedSemester", p.selectedSemester)
        put("dailyGoalMinutes", p.dailyGoalMinutes)
        put("completedMinutesToday", p.completedMinutesToday)
        put("streakDays", p.streakDays)
        put("completedTopicIds", encodeStringList(p.completedTopicIds))
        put("nextExamTitle", p.nextExamTitle ?: JSONObject.NULL)
        put("nextExamDateMillis", p.nextExamDateMillis ?: -1L)
        put("masteredQuestionIds", encodeStringList(p.masteredQuestionIds))
        put("updatedAtSec", p.updatedAt?.seconds ?: 0L)
    }

    private fun decodeProfile(o: JSONObject): UserProfileDoc {
        val rawDate = o.optLong("nextExamDateMillis", -1L)
        return UserProfileDoc(
            docId = o.optString("docId", LOCAL_USER_ID),
            userId = o.optString("userId", LOCAL_USER_ID),
            displayName = o.optString("displayName", "AU Student"),
            selectedUniversity = o.optString("selectedUniversity", "Andhra University (AU)"),
            selectedCourseId = o.optString("selectedCourseId", "bcom_gen"),
            selectedRegulation = o.optString("selectedRegulation", "2024"),
            selectedSemester = o.optInt("selectedSemester", 1).coerceIn(1, 6),
            dailyGoalMinutes = o.optInt("dailyGoalMinutes", 60).coerceIn(5, 600),
            completedMinutesToday = o.optInt("completedMinutesToday", 0).coerceIn(0, 1440),
            streakDays = o.optInt("streakDays", 1).coerceIn(0, 3650),
            completedTopicIds = o.optJSONArray("completedTopicIds").toStringList(),
            nextExamTitle = if (o.isNull("nextExamTitle")) null else o.optString("nextExamTitle").ifBlank { null },
            nextExamDateMillis = if (rawDate >= 0L) rawDate else null,
            masteredQuestionIds = o.optJSONArray("masteredQuestionIds").toStringList(),
            updatedAt = decodeTimestamp(o.optLong("updatedAtSec", 0L))
        )
    }

    private fun encodeBookmark(b: BookmarkDoc) = JSONObject().apply {
        put("docId", b.docId)
        put("userId", b.userId)
        put("itemType", b.itemType)
        put("itemId", b.itemId)
        put("title", b.title)
        put("subtitle", b.subtitle)
        put("subjectId", b.subjectId)
        put("regulation", b.regulation)
        put("createdAtSec", b.createdAt?.seconds ?: 0L)
    }

    private fun decodeBookmark(o: JSONObject) = BookmarkDoc(
        docId = o.optString("docId"),
        userId = o.optString("userId", LOCAL_USER_ID),
        itemType = o.optString("itemType", "NOTE"),
        itemId = o.optString("itemId"),
        title = o.optString("title"),
        subtitle = o.optString("subtitle"),
        subjectId = o.optString("subjectId"),
        regulation = o.optString("regulation", "2024"),
        createdAt = decodeTimestamp(o.optLong("createdAtSec", 0L))
    )

    private fun encodeStudentNote(n: StudentNoteDoc) = JSONObject().apply {
        put("docId", n.docId)
        put("userId", n.userId)
        put("subjectId", n.subjectId)
        put("subjectName", n.subjectName)
        put("university", n.university)
        put("regulation", n.regulation)
        put("semester", n.semester)
        put("title", n.title)
        put("englishExplanation", n.englishExplanation)
        put("teluguExplanation", n.teluguExplanation)
        put("shortAnswer", n.shortAnswer)
        put("longAnswer", n.longAnswer)
        put("createdAtSec", n.createdAt?.seconds ?: 0L)
        put("updatedAtSec", n.updatedAt?.seconds ?: 0L)
    }

    private fun decodeStudentNote(o: JSONObject) = StudentNoteDoc(
        docId = o.optString("docId"),
        userId = o.optString("userId", LOCAL_USER_ID),
        subjectId = o.optString("subjectId"),
        subjectName = o.optString("subjectName"),
        university = o.optString("university", "Andhra University (AU)"),
        regulation = o.optString("regulation", "2024"),
        semester = o.optInt("semester", 1),
        title = o.optString("title"),
        englishExplanation = o.optString("englishExplanation"),
        teluguExplanation = o.optString("teluguExplanation"),
        shortAnswer = o.optString("shortAnswer"),
        longAnswer = o.optString("longAnswer"),
        createdAt = decodeTimestamp(o.optLong("createdAtSec", 0L)),
        updatedAt = decodeTimestamp(o.optLong("updatedAtSec", 0L))
    )

    private fun encodeRecentView(r: RecentViewDoc) = JSONObject().apply {
        put("docId", r.docId)
        put("itemType", r.itemType)
        put("itemId", r.itemId)
        put("title", r.title)
        put("subtitle", r.subtitle)
        put("subjectId", r.subjectId)
        put("regulation", r.regulation)
        put("viewedAtSec", r.viewedAt?.seconds ?: 0L)
    }

    private fun decodeRecentView(o: JSONObject) = RecentViewDoc(
        docId = o.optString("docId"),
        itemType = o.optString("itemType", "NOTE"),
        itemId = o.optString("itemId"),
        title = o.optString("title"),
        subtitle = o.optString("subtitle"),
        subjectId = o.optString("subjectId"),
        regulation = o.optString("regulation", "2024"),
        viewedAt = decodeTimestamp(o.optLong("viewedAtSec", 0L))
    )

    private fun encodeMockAttempt(m: MockAttemptDoc) = JSONObject().apply {
        put("docId", m.docId)
        put("mockTestId", m.mockTestId)
        put("testTitle", m.testTitle)
        put("subjectId", m.subjectId)
        put("subjectName", m.subjectName)
        put("regulation", m.regulation)
        put("semester", m.semester)
        put("score", m.score)
        put("totalQuestions", m.totalQuestions)
        put("durationSeconds", m.durationSeconds)
        put("completedAtSec", m.completedAt?.seconds ?: 0L)
    }

    private fun decodeMockAttempt(o: JSONObject) = MockAttemptDoc(
        docId = o.optString("docId"),
        mockTestId = o.optString("mockTestId"),
        testTitle = o.optString("testTitle"),
        subjectId = o.optString("subjectId"),
        subjectName = o.optString("subjectName"),
        regulation = o.optString("regulation", "2024"),
        semester = o.optInt("semester", 1),
        score = o.optInt("score", 0),
        totalQuestions = o.optInt("totalQuestions", 1),
        durationSeconds = o.optInt("durationSeconds", 0),
        completedAt = decodeTimestamp(o.optLong("completedAtSec", 0L))
    )

    private fun encodeSolvedPaper(s: SolvedPaperDoc) = JSONObject().apply {
        put("docId", s.docId)
        put("paperId", s.paperId)
        put("subjectId", s.subjectId)
        put("subjectName", s.subjectName)
        put("courseName", s.courseName)
        put("university", s.university)
        put("regulation", s.regulation)
        put("semester", s.semester)
        put("examYear", s.examYear)
        put("sessionLabel", s.sessionLabel)
        put("solutionsJson", s.solutionsJson)
        put("createdAtSec", s.createdAt?.seconds ?: 0L)
        put("updatedAtSec", s.updatedAt?.seconds ?: 0L)
    }

    private fun decodeSolvedPaper(o: JSONObject) = SolvedPaperDoc(
        docId = o.optString("docId"),
        paperId = o.optString("paperId"),
        subjectId = o.optString("subjectId"),
        subjectName = o.optString("subjectName"),
        courseName = o.optString("courseName"),
        university = o.optString("university", "Andhra University (AU)"),
        regulation = o.optString("regulation", "2024"),
        semester = o.optInt("semester", 1),
        examYear = o.optInt("examYear", 2024),
        sessionLabel = o.optString("sessionLabel"),
        solutionsJson = o.optString("solutionsJson", "[]"),
        createdAt = decodeTimestamp(o.optLong("createdAtSec", 0L)),
        updatedAt = decodeTimestamp(o.optLong("updatedAtSec", 0L))
    )

    private fun encodeStarQuestion(q: StarQuestionDoc) = JSONObject().apply {
        put("docId", q.docId)
        put("subjectId", q.subjectId)
        put("subjectName", q.subjectName)
        put("university", q.university)
        put("regulation", q.regulation)
        put("semester", q.semester)
        put("unitNumber", q.unitNumber)
        put("starRating", q.starRating)
        put("marks", q.marks)
        put("question", q.question)
        put("answerEnglish", q.answerEnglish)
        put("answerTelugu", q.answerTelugu)
        put("examTip", q.examTip)
        put("createdAtSec", q.createdAt?.seconds ?: 0L)
    }

    private fun decodeStarQuestion(o: JSONObject) = StarQuestionDoc(
        docId = o.optString("docId"),
        subjectId = o.optString("subjectId"),
        subjectName = o.optString("subjectName"),
        university = o.optString("university", "Andhra University (AU)"),
        regulation = o.optString("regulation", "2024"),
        semester = o.optInt("semester", 1),
        unitNumber = o.optInt("unitNumber", 1),
        starRating = o.optInt("starRating", 5),
        marks = o.optInt("marks", 10),
        question = o.optString("question"),
        answerEnglish = o.optString("answerEnglish"),
        answerTelugu = o.optString("answerTelugu"),
        examTip = o.optString("examTip"),
        createdAt = decodeTimestamp(o.optLong("createdAtSec", 0L))
    )

    private fun encodeCommunityNote(c: CommunityNoteDoc) = JSONObject().apply {
        put("docId", c.docId)
        put("visibility", c.visibility)
        put("authorId", c.authorId)
        put("authorName", c.authorName)
        put("university", c.university)
        put("courseId", c.courseId)
        put("subjectId", c.subjectId)
        put("subjectName", c.subjectName)
        put("regulation", c.regulation)
        put("semester", c.semester)
        put("unitNumber", c.unitNumber)
        put("title", c.title)
        put("englishContent", c.englishContent)
        put("teluguContent", c.teluguContent)
        put("examTip", c.examTip)
        put("createdAtSec", c.createdAt?.seconds ?: 0L)
        put("updatedAtSec", c.updatedAt?.seconds ?: 0L)
    }

    private fun decodeCommunityNote(o: JSONObject) = CommunityNoteDoc(
        docId = o.optString("docId"),
        visibility = o.optString("visibility", "PUBLIC"),
        authorId = o.optString("authorId", LOCAL_USER_ID),
        authorName = o.optString("authorName", "AU Student"),
        university = o.optString("university", "Andhra University (AU)"),
        courseId = o.optString("courseId", "bcom_gen"),
        subjectId = o.optString("subjectId"),
        subjectName = o.optString("subjectName"),
        regulation = o.optString("regulation", "2024"),
        semester = o.optInt("semester", 1),
        unitNumber = o.optInt("unitNumber", 1),
        title = o.optString("title"),
        englishContent = o.optString("englishContent"),
        teluguContent = o.optString("teluguContent"),
        examTip = o.optString("examTip"),
        createdAt = decodeTimestamp(o.optLong("createdAtSec", 0L)),
        updatedAt = decodeTimestamp(o.optLong("updatedAtSec", 0L))
    )
}
