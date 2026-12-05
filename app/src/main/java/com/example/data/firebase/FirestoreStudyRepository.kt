package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore repository strictly bound to R.string.firestore_database_id with 1:1 parity
 * against firestore.rules, ServerTimestampBehavior.ESTIMATE, and Result<T> crash-safe mutations.
 */
class FirestoreStudyRepository(private val db: FirebaseFirestore) : StudyDataRepository {

    override val isCloudSynced: Boolean = true

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc_item" }

    // --- 1. User Profile ---

    override suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.take(100)?.ifBlank { "AU Student" } ?: "AU Student"),
                    "email" to user.email?.take(200),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "selectedUniversity" to "Andhra University (AU)",
                    "selectedCourseId" to "bcom_gen",
                    "selectedRegulation" to "2024",
                    "selectedSemester" to 1,
                    "dailyGoalMinutes" to 60,
                    "completedMinutesToday" to 0,
                    "streakDays" to 1,
                    "completedTopicIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override fun observeUserProfile(): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun updateAcademicPreferences(
        university: String,
        courseId: String,
        regulation: String,
        semester: Int
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanUniversity = university.trim().take(120).ifBlank { "Andhra University (AU)" }
            val cleanCourse = courseId.trim().take(80).ifBlank { "bcom_gen" }
            val cleanReg = RegulationYear.fromCode(regulation).code
            val cleanSem = semester.coerceIn(1, 6)

            db.collection("users").document(uid).update(
                mapOf(
                    "selectedUniversity" to cleanUniversity,
                    "selectedCourseId" to cleanCourse,
                    "selectedRegulation" to cleanReg,
                    "selectedSemester" to cleanSem,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateStudyProgress(
        dailyGoalMinutes: Int,
        completedMinutesToday: Int,
        streakDays: Int,
        completedTopicIds: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5, 600),
                    "completedMinutesToday" to completedMinutesToday.coerceIn(0, 1440),
                    "streakDays" to streakDays.coerceIn(0, 3650),
                    "completedTopicIds" to completedTopicIds.distinct().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- 2. Bookmarks (Top-Level, Query-Scoped to userId) ---

    override fun observeBookmarks(): Flow<List<BookmarkDoc>> = flow {
        val uid = requireUserId()
        val path = "bookmarks"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BookmarkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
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
    ): Result<Boolean> {
        var docPath = "bookmarks"
        return try {
            val uid = requireUserId()
            if (!existingBookmarkDocId.isNullOrBlank()) {
                docPath = "bookmarks/$existingBookmarkDocId"
                db.collection("bookmarks").document(existingBookmarkDocId).delete().await()
                Result.success(false)
            } else {
                val safeId = sanitizeDocId("${uid}_${itemType}_$itemId")
                docPath = "bookmarks/$safeId"
                val validType = if (itemType in setOf("NOTE", "MATERIAL", "PAPER", "SYLLABUS", "QUESTION")) itemType else "NOTE"
                val payload = mapOf(
                    "userId" to uid,
                    "itemType" to validType,
                    "itemId" to itemId.take(128).ifBlank { "item" },
                    "title" to title.take(200).ifBlank { "Saved Material" },
                    "subtitle" to subtitle.take(250),
                    "subjectId" to subjectId.take(128).ifBlank { "subject" },
                    "regulation" to RegulationYear.fromCode(regulation).code,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("bookmarks").document(safeId).set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- 3. Student AI & Bilingual Notes (Top-Level /notes, Query-Scoped to userId) ---

    override fun observeStudentNotes(): Flow<List<StudentNoteDoc>> = flow {
        val uid = requireUserId()
        val path = "notes"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudentNoteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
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
    ): Result<Unit> {
        var docPath = "notes"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("notes").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "subjectId" to subjectId.take(128).ifBlank { "general" },
                "subjectName" to subjectName.take(160).ifBlank { "Degree Subject" },
                "university" to university.take(120).ifBlank { "Andhra University (AU)" },
                "regulation" to RegulationYear.fromCode(regulation).code,
                "semester" to semester.coerceIn(1, 6),
                "title" to title.trim().take(200).ifBlank { "AI Study Note" },
                "englishExplanation" to englishExplanation.trim().take(12000).ifBlank { "Study explanation" },
                "teluguExplanation" to teluguExplanation.trim().take(12000),
                "shortAnswer" to shortAnswer.trim().take(4000),
                "longAnswer" to longAnswer.trim().take(12000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteStudentNote(noteDocId: String): Result<Unit> {
        val docPath = "notes/$noteDocId"
        return try {
            requireUserId()
            require(noteDocId.isNotBlank())
            db.collection("notes").document(noteDocId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 4. Recently Viewed Materials (users/{uid}/recent_views) ---

    override fun observeRecentViews(): Flow<List<RecentViewDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/recent_views"
        emitAll(
            db.collection("users").document(uid).collection("recent_views")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RecentViewDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.viewedAt?.seconds ?: 0L }
                        .take(15)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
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
    ): Result<Unit> {
        var docPath = "users/unauthenticated/recent_views"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId("${itemType}_$itemId")
            val docRef = db.collection("users").document(uid).collection("recent_views").document(safeId)
            docPath = docRef.path
            val validType = if (itemType in setOf("NOTE", "MATERIAL", "PAPER", "SYLLABUS")) itemType else "NOTE"
            val payload = mapOf(
                "itemType" to validType,
                "itemId" to itemId.take(128).ifBlank { "item" },
                "title" to title.take(200).ifBlank { "Study Material" },
                "subtitle" to subtitle.take(250),
                "subjectId" to subjectId.take(128).ifBlank { "subject" },
                "regulation" to RegulationYear.fromCode(regulation).code,
                "viewedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- 5. Mock Test Score History (users/{uid}/mock_attempts) ---

    override fun observeMockAttempts(): Flow<List<MockAttemptDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/mock_attempts"
        emitAll(
            db.collection("users").document(uid).collection("mock_attempts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MockAttemptDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.completedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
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
    ): Result<Unit> {
        var docPath = "users/unauthenticated/mock_attempts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("mock_attempts").document()
            docPath = docRef.path
            val safeTotal = totalQuestions.coerceIn(1, 200)
            val safeScore = score.coerceIn(0, safeTotal)
            val payload = mapOf(
                "mockTestId" to mockTestId.take(128).ifBlank { "mock_test" },
                "testTitle" to testTitle.take(200).ifBlank { "AU Mock Exam" },
                "subjectId" to subjectId.take(128).ifBlank { "subject" },
                "subjectName" to subjectName.take(160).ifBlank { "Subject" },
                "regulation" to RegulationYear.fromCode(regulation).code,
                "semester" to semester.coerceIn(1, 6),
                "score" to safeScore,
                "totalQuestions" to safeTotal,
                "durationSeconds" to durationSeconds.coerceIn(0, 18000),
                "completedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- 6. Exam Countdown & LMR Mastery (users/{uid} Action 3) ---

    override suspend fun updateExamCountdownAndMastery(
        nextExamTitle: String?,
        nextExamDateMillis: Long?,
        masteredQuestionIds: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val updates = mutableMapOf<String, Any?>(
                "masteredQuestionIds" to masteredQuestionIds.distinct().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextExamTitle != null) {
                updates["nextExamTitle"] = nextExamTitle.trim().take(120)
            }
            if (nextExamDateMillis != null && nextExamDateMillis >= 0L) {
                updates["nextExamDateMillis"] = nextExamDateMillis
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- 7. Cloud-Saved AI-Solved Previous Question Papers (users/{uid}/solved_papers) ---

    override fun observeSolvedPapers(): Flow<List<SolvedPaperDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/solved_papers"
        emitAll(
            db.collection("users").document(uid).collection("solved_papers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SolvedPaperDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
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
    ): Result<Unit> {
        var docPath = "users/unauthenticated/solved_papers"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(paperId)
            val docRef = db.collection("users").document(uid).collection("solved_papers").document(safeId)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            val cleanJson = solutionsJson.take(60000).ifBlank { "[]" }
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "solutionsJson" to cleanJson,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "paperId" to paperId.take(128).ifBlank { safeId },
                    "subjectId" to subjectId.take(128).ifBlank { "subject" },
                    "subjectName" to subjectName.take(160).ifBlank { "Degree Subject" },
                    "courseName" to courseName.take(120).ifBlank { "Degree Course" },
                    "university" to university.take(120).ifBlank { "Andhra University (AU)" },
                    "regulation" to RegulationYear.fromCode(regulation).code,
                    "semester" to semester.coerceIn(1, 6),
                    "examYear" to examYear.coerceIn(2018, 2035),
                    "sessionLabel" to sessionLabel.take(60).ifBlank { "Regular" },
                    "solutionsJson" to cleanJson,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSolvedPaper(docId: String): Result<Unit> {
        var docPath = "users/unauthenticated/solved_papers/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            docPath = "users/$uid/solved_papers/$docId"
            db.collection("users").document(uid).collection("solved_papers").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 8. Cloud-Saved Live AI Star Qs (users/{uid}/star_questions) ---

    override fun observeStarQuestions(): Flow<List<StarQuestionDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/star_questions"
        emitAll(
            db.collection("users").document(uid).collection("star_questions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StarQuestionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<StarQuestionDoc> { it.starRating }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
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
    ): Result<Unit> {
        var docPath = "users/unauthenticated/star_questions"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("star_questions").document()
            docPath = docRef.path
            val payload = mapOf(
                "subjectId" to subjectId.take(128).ifBlank { "subject" },
                "subjectName" to subjectName.take(160).ifBlank { "Degree Subject" },
                "university" to university.take(120).ifBlank { "Andhra University (AU)" },
                "regulation" to RegulationYear.fromCode(regulation).code,
                "semester" to semester.coerceIn(1, 6),
                "unitNumber" to unitNumber.coerceIn(1, 5),
                "starRating" to starRating.coerceIn(3, 5),
                "marks" to if (marks <= 6) 5 else 10,
                "question" to question.trim().take(500).let { if (it.length < 3) "Important Exam Question" else it },
                "answerEnglish" to answerEnglish.trim().take(12000).ifBlank { "Structured exam explanation." },
                "answerTelugu" to answerTelugu.trim().take(12000),
                "examTip" to examTip.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteStarQuestion(docId: String): Result<Unit> {
        var docPath = "users/unauthenticated/star_questions/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            docPath = "users/$uid/star_questions/$docId"
            db.collection("users").document(uid).collection("star_questions").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 9. Student-Contributed Peer Community Notes (/community_notes, Query-Scoped PUBLIC + Regulation) ---

    override fun observeCommunityNotes(regulation: String): Flow<List<CommunityNoteDoc>> = flow {
        val uid = requireUserId()
        val cleanReg = RegulationYear.fromCode(regulation).code
        val path = "community_notes"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .whereEqualTo("regulation", cleanReg)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CommunityNoteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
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
    ): Result<Unit> {
        var docPath = "community_notes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(200)
            val cleanEn = englishContent.trim().take(12000)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            require(cleanEn.length >= 10) { "Please write at least 10 characters of real study notes." }

            val docRef = db.collection("community_notes").document()
            docPath = docRef.path
            val payload = mapOf(
                "visibility" to "PUBLIC",
                "authorId" to uid,
                "authorName" to authorName.trim().take(100).ifBlank { "AU Student" },
                "university" to university.trim().take(120).ifBlank { "Andhra University (AU)" },
                "courseId" to courseId.trim().take(80).ifBlank { "bcom_gen" },
                "subjectId" to subjectId.trim().take(128).ifBlank { "general" },
                "subjectName" to subjectName.trim().take(160).ifBlank { "Degree Subject" },
                "regulation" to RegulationYear.fromCode(regulation).code,
                "semester" to semester.coerceIn(1, 6),
                "unitNumber" to unitNumber.coerceIn(1, 5),
                "title" to cleanTitle,
                "englishContent" to cleanEn,
                "teluguContent" to teluguContent.trim().take(12000),
                "examTip" to examTip.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteCommunityNote(noteDocId: String): Result<Unit> {
        val docPath = "community_notes/$noteDocId"
        return try {
            requireUserId()
            require(noteDocId.isNotBlank())
            db.collection("community_notes").document(noteDocId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
