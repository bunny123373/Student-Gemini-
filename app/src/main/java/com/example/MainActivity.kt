package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.OfflinePdfEngine
import com.example.core.StudyTtsController
import com.example.core.configureAppCheck
import com.example.data.catalog.AuAcademicCatalog
import com.example.data.firebase.FirestoreStudyRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.signOutUser
import com.example.data.local.LocalStudyRepository
import com.example.domain.model.MockTestDoc
import com.example.domain.model.UserProfileDoc
import com.example.domain.repository.StudyDataRepository
import com.example.presentation.AiTutorViewModel
import com.example.presentation.AuthGateState
import com.example.presentation.AuthViewModel
import com.example.presentation.MockTestViewModel
import com.example.presentation.StreamUiState
import com.example.presentation.StudyHubViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.components.AcademicSelectorBottomSheet
import com.example.ui.components.AskAiDoubtBottomSheet
import com.example.ui.components.ExamCountdownEditorDialog
import com.example.ui.components.FloatingTtsAudioBar
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.InAppPdfViewerDialog
import com.example.ui.courses.CoursesScreen
import com.example.ui.courses.SubjectDetailScreen
import com.example.ui.home.HomeScreen
import com.example.ui.mocktests.MockTestsScreen
import com.example.ui.papers.QuestionPapersScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.theme.AuStudyHubTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferenceStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class NavDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val primaryDestinations = listOf(
    NavDestination("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination("Courses", Icons.Rounded.School, Icons.Outlined.School, "nav_courses"),
    NavDestination("Papers", Icons.Rounded.Description, Icons.Outlined.Description, "nav_papers"),
    NavDestination("Exam Ready", Icons.Rounded.Quiz, Icons.Outlined.Quiz, "nav_mock_tests"),
    NavDestination("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent BEFORE UI/ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val themeStore = ThemePreferenceStore(applicationContext)

        setContent {
            val themeMode by themeStore.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val scope = rememberCoroutineScope()

            AuStudyHubTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AuStudyHubRoot(
                        themeMode = themeMode,
                        onChangeThemeMode = { next ->
                            scope.launch { themeStore.setThemeMode(next) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuStudyHubRoot(
    themeMode: ThemeMode,
    onChangeThemeMode: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val authViewModel: AuthViewModel = viewModel()
    val gateState by authViewModel.gateState.collectAsStateWithLifecycle()

    val signedInUser = (gateState as? AuthGateState.Authenticated)?.user ?: Firebase.auth.currentUser
    val isSignedIn = signedInUser != null
    var showAuthScreen by rememberSaveable { mutableStateOf(false) }

    // Non-blocking background silent sign-in: never blocks app entry if offline or unconfigured
    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = authViewModel::onInteractiveSignInSuccess,
                onUnauthenticated = authViewModel::onSilentCheckCompletedUnauthenticated,
                scope = scope
            )
        }
    }

    LaunchedEffect(isSignedIn) {
        if (isSignedIn) {
            showAuthScreen = false
        }
    }

    Crossfade(
        targetState = showAuthScreen && !isSignedIn,
        animationSpec = tween(durationMillis = 260),
        label = "auth_root_transition"
    ) { showingSignIn ->
        if (showingSignIn) {
            AuthScreen(
                gateState = gateState,
                onSilentCheckUnauthenticated = authViewModel::onSilentCheckCompletedUnauthenticated,
                onSignInStarted = authViewModel::onInteractiveSignInStarted,
                onSignInSuccess = authViewModel::onInteractiveSignInSuccess,
                onSignInCancelled = authViewModel::onInteractiveSignInCancelled,
                onSignInError = authViewModel::onInteractiveSignInError,
                onDismissError = authViewModel::dismissError,
                onContinueWithoutSignIn = { showAuthScreen = false }
            )
        } else {
            val activeUid = signedInUser?.uid ?: "local_student"
            val workspaceKey = if (isSignedIn) "cloud_$activeUid" else "local_student"
            key(workspaceKey) {
                StudyWorkspace(
                    isSignedIn = isSignedIn,
                    currentUserId = activeUid,
                    workspaceKey = workspaceKey,
                    themeMode = themeMode,
                    onChangeThemeMode = onChangeThemeMode,
                    onOpenSignIn = { showAuthScreen = true },
                    onSignedOut = authViewModel::onSignedOut
                )
            }
        }
    }
}

@Composable
private fun StudyWorkspace(
    isSignedIn: Boolean,
    currentUserId: String,
    workspaceKey: String,
    themeMode: ThemeMode,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onOpenSignIn: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val ttsController = remember(context) { StudyTtsController(context.applicationContext) }
    DisposableEffect(ttsController) {
        onDispose { ttsController.release() }
    }
    val ttsState by ttsController.state.collectAsStateWithLifecycle()

    val studyViewModel: StudyHubViewModel = viewModel(
        key = "study_$workspaceKey",
        factory = viewModelFactory {
            initializer {
                val repo: StudyDataRepository = if (isSignedIn && Firebase.auth.currentUser != null) {
                    FirestoreStudyRepository(context.applicationContext)
                } else {
                    LocalStudyRepository(context.applicationContext)
                }
                StudyHubViewModel(
                    repository = repo,
                    pdfEngine = OfflinePdfEngine(context.applicationContext)
                )
            }
        }
    )
    val mockTestViewModel: MockTestViewModel = viewModel(key = "mock_$workspaceKey")
    val aiTutorViewModel: AiTutorViewModel = viewModel(key = "ai_$workspaceKey")

    val profileState by studyViewModel.profileState.collectAsStateWithLifecycle()
    val bookmarksState by studyViewModel.bookmarksState.collectAsStateWithLifecycle()
    val studentNotesState by studyViewModel.studentNotesState.collectAsStateWithLifecycle()
    val recentViewsState by studyViewModel.recentViewsState.collectAsStateWithLifecycle()
    val mockAttemptsState by studyViewModel.mockAttemptsState.collectAsStateWithLifecycle()
    val solvedPapersState by studyViewModel.solvedPapersState.collectAsStateWithLifecycle()
    val starQuestionsState by studyViewModel.starQuestionsState.collectAsStateWithLifecycle()
    val communityNotesState by studyViewModel.communityNotesState.collectAsStateWithLifecycle()
    val languageMode by studyViewModel.languageMode.collectAsStateWithLifecycle()
    val offlinePdfs by studyViewModel.offlinePdfs.collectAsStateWithLifecycle()
    val activePdf by studyViewModel.activePdf.collectAsStateWithLifecycle()
    val searchQuery by studyViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchCourseFilter by studyViewModel.searchCourseFilter.collectAsStateWithLifecycle()
    val searchSemesterFilter by studyViewModel.searchSemesterFilter.collectAsStateWithLifecycle()
    val searchYearFilter by studyViewModel.searchYearFilter.collectAsStateWithLifecycle()

    val activeMockExam by mockTestViewModel.examState.collectAsStateWithLifecycle()
    val tutorState by aiTutorViewModel.tutorState.collectAsStateWithLifecycle()
    val noteGenState by aiTutorViewModel.noteGenState.collectAsStateWithLifecycle()
    val starGenState by aiTutorViewModel.starGenState.collectAsStateWithLifecycle()
    val paperSolveState by aiTutorViewModel.paperSolveState.collectAsStateWithLifecycle()
    val liveExamGenState by aiTutorViewModel.liveExamGenState.collectAsStateWithLifecycle()
    val doubtSession by aiTutorViewModel.doubtSession.collectAsStateWithLifecycle()

    val profile = (profileState as? StreamUiState.Success)?.data ?: UserProfileDoc(
        userId = currentUserId,
        displayName = Firebase.auth.currentUser?.displayName ?: "AU Student",
        email = Firebase.auth.currentUser?.email,
        photoUrl = Firebase.auth.currentUser?.photoUrl?.toString()
    )
    val bookmarks = (bookmarksState as? StreamUiState.Success)?.data.orEmpty()
    val savedNotes = (studentNotesState as? StreamUiState.Success)?.data.orEmpty()
    val recentViews = (recentViewsState as? StreamUiState.Success)?.data.orEmpty()
    val mockAttempts = (mockAttemptsState as? StreamUiState.Success)?.data.orEmpty()
    val solvedPapers = (solvedPapersState as? StreamUiState.Success)?.data.orEmpty()
    val cloudStarQuestions = (starQuestionsState as? StreamUiState.Success)?.data.orEmpty()
    val communityNotes = (communityNotesState as? StreamUiState.Success)?.data.orEmpty()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var examReadyInitialMode by rememberSaveable { mutableIntStateOf(0) }
    var openSubjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAcademicSelector by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showCountdownEditor by remember { mutableStateOf(false) }

    LaunchedEffect(studyViewModel) {
        studyViewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val uniShort = remember(profile.selectedUniversity) {
        AuAcademicCatalog.getUniversityByName(profile.selectedUniversity).shortName
    }
    val activeCourseName = remember(profile.selectedCourseId) {
        AuAcademicCatalog.getCourseById(profile.selectedCourseId).name
    }
    val totalStarCountForCourse = remember(profile.selectedRegulation, profile.selectedCourseId, cloudStarQuestions) {
        val catalogCount = AuAcademicCatalog.getSubjects(profile.selectedRegulation, profile.selectedCourseId)
            .sumOf { sub -> sub.chapters.sumOf { it.shortAnswers.size + it.longAnswers.size } }
        val cloudCount = cloudStarQuestions.count { it.regulation == profile.selectedRegulation }
        catalogCount + cloudCount
    }

    val startTimedTest: (MockTestDoc) -> Unit = { test ->
        mockTestViewModel.startTest(test) { finished ->
            val elapsed = (finished.totalDurationSeconds - finished.remainingSeconds).coerceAtLeast(1)
            studyViewModel.recordMockAttempt(
                mockTestId = finished.test.id,
                testTitle = finished.test.title,
                subjectId = finished.test.subjectId,
                subjectName = finished.test.subjectName,
                regulation = finished.test.regulation,
                semester = finished.test.semester,
                score = finished.score,
                totalQuestions = finished.test.questions.size,
                durationSeconds = elapsed
            )
        }
    }

    val openContextualAskAi: (String, String, String, Int, String) -> Unit = { subjectId, subjectName, reg, sem, question ->
        aiTutorViewModel.openDoubtSheet(
            university = profile.selectedUniversity,
            courseName = activeCourseName,
            regulation = reg,
            semester = sem,
            subjectId = subjectId,
            subjectName = subjectName,
            anchorQuestion = question
        )
    }

    // Active Subject Detail Screen overrides primary scaffold cleanly
    val activeSubject = remember(openSubjectId) {
        openSubjectId?.let { AuAcademicCatalog.getSubjectById(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeSubject != null) {
            SubjectDetailScreen(
                subject = activeSubject,
                currentUserId = currentUserId,
                universityName = profile.selectedUniversity,
                languageMode = languageMode,
                completedTopicIds = profile.completedTopicIds,
                bookmarks = bookmarks,
                savedAiNotes = savedNotes,
                communityNotes = communityNotes,
                tutorState = tutorState,
                noteGenState = noteGenState,
                onLanguageChange = studyViewModel::setLanguageMode,
                onToggleTopicCompleted = studyViewModel::toggleTopicCompleted,
                onToggleBookmark = { type, id, title, subtitle ->
                    studyViewModel.toggleBookmark(type, id, title, subtitle, activeSubject.id, activeSubject.regulation)
                },
                onShareText = studyViewModel::shareMaterialText,
                onDownloadSyllabusPdf = { openImmediately ->
                    studyViewModel.openOrDownloadSyllabus(activeSubject, openImmediately)
                },
                onAskAiTutor = { q, langPref ->
                    aiTutorViewModel.askTutor(
                        university = profile.selectedUniversity,
                        courseName = AuAcademicCatalog.getCourseById(activeSubject.courseId).name,
                        regulation = activeSubject.regulation,
                        semester = activeSubject.semester,
                        subjectName = activeSubject.title,
                        question = q,
                        languagePreference = langPref
                    )
                },
                onGenerateAiNote = { topic ->
                    aiTutorViewModel.generateBilingualNote(
                        university = profile.selectedUniversity,
                        courseName = AuAcademicCatalog.getCourseById(activeSubject.courseId).name,
                        subject = activeSubject,
                        topic = topic
                    )
                },
                onSaveGeneratedNote = { title, en, te, shortA, longA ->
                    studyViewModel.saveAiStudentNote(activeSubject, title, en, te, shortA, longA)
                    aiTutorViewModel.resetNoteGenerator()
                },
                onDeleteSavedNote = studyViewModel::deleteStudentNote,
                onPublishCommunityNote = { unit, title, en, te, tip ->
                    studyViewModel.publishCommunityNote(activeSubject, unit, title, en, te, tip)
                },
                onDeleteCommunityNote = studyViewModel::deleteCommunityNote,
                onSpeak = { title, en, te -> ttsController.speak(title, en, te) },
                onAskContextualAi = { q ->
                    openContextualAskAi(
                        activeSubject.id,
                        activeSubject.title,
                        activeSubject.regulation,
                        activeSubject.semester,
                        q
                    )
                },
                onRecordOpened = {
                    studyViewModel.recordRecentView(
                        itemType = "MATERIAL",
                        itemId = activeSubject.id,
                        title = activeSubject.title,
                        subtitle = "${AuAcademicCatalog.getCourseById(activeSubject.courseId).shortCode} • Sem ${activeSubject.semester} • R${activeSubject.regulation}",
                        subjectId = activeSubject.id,
                        regulation = activeSubject.regulation
                    )
                },
                onBack = { openSubjectId = null }
            )

            // Dock floating TTS bar cleanly at bottom of SubjectDetailScreen
            FloatingTtsAudioBar(
                ttsState = ttsState,
                onTogglePlayStop = ttsController::togglePlayStop,
                onSwitchLanguage = ttsController::setLanguage,
                onCycleSpeed = ttsController::cycleSpeed,
                onDismiss = ttsController::stopAndDismiss,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            FloatingTtsAudioBar(
                                ttsState = ttsState,
                                onTogglePlayStop = ttsController::togglePlayStop,
                                onSwitchLanguage = ttsController::setLanguage,
                                onCycleSpeed = ttsController::cycleSpeed,
                                onDismiss = ttsController::stopAndDismiss
                            )
                            if (!useRail && activeMockExam == null) {
                                NavigationBar {
                                    primaryDestinations.forEachIndexed { idx, dest ->
                                        NavigationBarItem(
                                            selected = selectedTab == idx,
                                            onClick = { selectedTab = idx },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selectedTab == idx) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag(dest.tag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail && activeMockExam == null) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                primaryDestinations.forEachIndexed { idx, dest ->
                                    NavigationRailItem(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        icon = {
                                            Icon(
                                                imageVector = if (selectedTab == idx) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        modifier = Modifier.testTag(dest.tag)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 840.dp)
                            ) {
                                when (selectedTab) {
                                    0 -> HomeScreen(
                                        profile = profile,
                                        recentViews = recentViews,
                                        communityNotes = communityNotes,
                                        totalStarCount = totalStarCountForCourse,
                                        onOpenSearch = { showGlobalSearch = true },
                                        onOpenAcademicSelector = { showAcademicSelector = true },
                                        onEditCountdown = { showCountdownEditor = true },
                                        onSelectCourse = studyViewModel::updateCourseQuick,
                                        onSelectSemester = studyViewModel::updateSemesterQuick,
                                        onOpenSubject = { openSubjectId = it },
                                        onOpenPaper = { paper -> studyViewModel.openOrDownloadQuestionPaper(paper, openImmediately = true) },
                                        onNavigateToPapers = { selectedTab = 2 },
                                        onNavigateToStarQs = {
                                            examReadyInitialMode = 0
                                            selectedTab = 3
                                        },
                                        onNavigateToLiveExams = {
                                            examReadyInitialMode = 1
                                            selectedTab = 3
                                        },
                                        onLogQuickStudyMinutes = studyViewModel::logStudyMinutes,
                                        isPaperDownloaded = { paperId -> studyViewModel.pdfEngine.isPaperDownloaded(paperId, uniShort) }
                                    )
                                    1 -> CoursesScreen(
                                        profile = profile,
                                        onSelectRegulation = studyViewModel::updateRegulationQuick,
                                        onSelectCourse = studyViewModel::updateCourseQuick,
                                        onSelectSemester = studyViewModel::updateSemesterQuick,
                                        onOpenSubject = { openSubjectId = it },
                                        onDownloadSyllabusPdf = { sub -> studyViewModel.openOrDownloadSyllabus(sub, openImmediately = true) }
                                    )
                                    2 -> QuestionPapersScreen(
                                        profile = profile,
                                        bookmarks = bookmarks,
                                        solvedPapers = solvedPapers,
                                        paperSolveState = paperSolveState,
                                        isPaperDownloaded = { paperId -> studyViewModel.pdfEngine.isPaperDownloaded(paperId, uniShort) },
                                        onSelectRegulation = studyViewModel::updateRegulationQuick,
                                        onViewPaperPdf = { paper -> studyViewModel.openOrDownloadQuestionPaper(paper, openImmediately = true) },
                                        onDownloadPaperPdf = { paper -> studyViewModel.openOrDownloadQuestionPaper(paper, openImmediately = false) },
                                        onSolvePaperWithAi = { paper, onSolved ->
                                            aiTutorViewModel.solveQuestionPaper(
                                                university = profile.selectedUniversity,
                                                paper = paper,
                                                onSolved = { solutions ->
                                                    studyViewModel.saveSolvedPaper(paper, solutions)
                                                    onSolved(solutions)
                                                }
                                            )
                                        },
                                        onExportSolvedPaperPdf = { paper, solutions ->
                                            studyViewModel.openOrDownloadSolvedPaperPdf(paper, solutions, openImmediately = true)
                                        },
                                        onSpeak = { title, en, te -> ttsController.speak(title, en, te) },
                                        onAskAi = openContextualAskAi,
                                        onToggleBookmark = { paper ->
                                            studyViewModel.toggleBookmark(
                                                itemType = "PAPER",
                                                itemId = paper.id,
                                                title = "${paper.subjectName} (${paper.sessionLabel} ${paper.examYear})",
                                                subtitle = "${paper.courseName} • Sem ${paper.semester} • R${paper.regulation}",
                                                subjectId = paper.subjectId,
                                                regulation = paper.regulation
                                            )
                                        }
                                    )
                                    3 -> MockTestsScreen(
                                        profile = profile,
                                        attempts = mockAttempts,
                                        cloudStarQuestions = cloudStarQuestions,
                                        activeExam = activeMockExam,
                                        starGenState = starGenState,
                                        liveExamGenState = liveExamGenState,
                                        initialMode = examReadyInitialMode,
                                        onEditCountdown = { showCountdownEditor = true },
                                        onGenerateLiveStarQs = { subject, focusUnit ->
                                            aiTutorViewModel.generateLiveStarQs(
                                                university = profile.selectedUniversity,
                                                courseName = AuAcademicCatalog.getCourseById(subject.courseId).name,
                                                subject = subject,
                                                focusUnitNumber = focusUnit,
                                                onGenerated = { generated ->
                                                    studyViewModel.saveGeneratedStarQuestions(subject, generated)
                                                }
                                            )
                                        },
                                        onClearStarGenError = aiTutorViewModel::clearStarGenError,
                                        onToggleStarMastered = studyViewModel::toggleStarQuestionMastered,
                                        onDeleteStarQuestion = studyViewModel::deleteStarQuestion,
                                        onGenerateLiveMockExam = { subject, count, diff ->
                                            aiTutorViewModel.generateLiveMockExam(
                                                university = profile.selectedUniversity,
                                                courseName = AuAcademicCatalog.getCourseById(subject.courseId).name,
                                                subject = subject,
                                                questionCount = count,
                                                difficultyLabel = diff,
                                                onExamReady = startTimedTest
                                            )
                                        },
                                        onClearLiveExamError = aiTutorViewModel::clearLiveExamError,
                                        onSpeak = { title, en, te -> ttsController.speak(title, en, te) },
                                        onAskAi = openContextualAskAi,
                                        onStartTest = startTimedTest,
                                        onSelectAnswer = mockTestViewModel::selectAnswer,
                                        onToggleFlag = mockTestViewModel::toggleFlag,
                                        onGoToQuestion = mockTestViewModel::goToQuestion,
                                        onSubmitExam = mockTestViewModel::submitTest,
                                        onExitExam = mockTestViewModel::exitExam
                                    )
                                    4 -> ProfileScreen(
                                        profile = profile,
                                        bookmarks = bookmarks,
                                        recentViews = recentViews,
                                        savedNotes = savedNotes,
                                        offlinePdfs = offlinePdfs,
                                        themeMode = themeMode,
                                        onChangeThemeMode = onChangeThemeMode,
                                        onOpenAcademicSelector = { showAcademicSelector = true },
                                        onUpdateDailyGoal = studyViewModel::updateDailyGoal,
                                        onLogStudyMinutes = studyViewModel::logStudyMinutes,
                                        onOpenSubject = { openSubjectId = it },
                                        onRemoveBookmark = { bm ->
                                            studyViewModel.toggleBookmark(
                                                itemType = bm.itemType,
                                                itemId = bm.itemId,
                                                title = bm.title,
                                                subtitle = bm.subtitle,
                                                subjectId = bm.subjectId,
                                                regulation = bm.regulation
                                            )
                                        },
                                        onDeleteSavedNote = studyViewModel::deleteStudentNote,
                                        onOpenOfflinePdf = studyViewModel::openOfflinePdfFile,
                                        onDeleteOfflinePdf = studyViewModel::deleteOfflinePdf,
                                        isCloudSynced = studyViewModel.isCloudSynced,
                                        onOpenSignIn = onOpenSignIn,
                                        onSignOut = {
                                            ttsController.stopAndDismiss()
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = onSignedOut
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Contextual Multi-Turn "Ask AI" Doubt Solver Sheet
    val activeDoubt = doubtSession
    if (activeDoubt != null) {
        AskAiDoubtBottomSheet(
            session = activeDoubt,
            onSendPrompt = aiTutorViewModel::sendDoubtMessage,
            onSpeakReply = { title, text -> ttsController.speak(title, text, text) },
            onDismiss = aiTutorViewModel::closeDoubtSheet
        )
    }

    // Exam Countdown Editor Dialog
    if (showCountdownEditor) {
        ExamCountdownEditorDialog(
            currentTitle = profile.nextExamTitle,
            currentDateMillis = profile.nextExamDateMillis,
            onSave = studyViewModel::updateExamCountdown,
            onDismiss = { showCountdownEditor = false }
        )
    }

    // Academic Profile & All-University Bottom Sheet
    if (showAcademicSelector) {
        AcademicSelectorBottomSheet(
            currentUniversity = profile.selectedUniversity,
            currentCourseId = profile.selectedCourseId,
            currentRegulation = profile.selectedRegulation,
            currentSemester = profile.selectedSemester,
            onDismiss = { showAcademicSelector = false },
            onApply = { uni, courseId, reg, sem ->
                studyViewModel.updateAcademicSelection(uni, courseId, reg, sem)
            }
        )
    }

    // Global Search & Multi-Faceted Filter Dialog
    if (showGlobalSearch) {
        val searchResults = remember(searchQuery, profile.selectedRegulation, searchCourseFilter, searchSemesterFilter, searchYearFilter) {
            studyViewModel.performGlobalSearch(profile.selectedRegulation)
        }
        GlobalSearchDialog(
            query = searchQuery,
            activeRegulation = profile.selectedRegulation,
            courseFilterId = searchCourseFilter,
            semesterFilter = searchSemesterFilter,
            examYearFilter = searchYearFilter,
            results = searchResults,
            onQueryChange = studyViewModel::updateSearchQuery,
            onRegulationChange = studyViewModel::updateRegulationQuick,
            onFiltersChange = studyViewModel::updateSearchFilters,
            onResultClick = { res ->
                showGlobalSearch = false
                when (res.type) {
                    "COURSE" -> {
                        studyViewModel.updateCourseQuick(res.courseId)
                        selectedTab = 1
                    }
                    "PAPER" -> {
                        val paper = AuAcademicCatalog.getQuestionPapers(
                            regulation = res.regulation,
                            courseId = res.courseId,
                            semester = res.semester,
                            examYear = res.academicYear
                        ).firstOrNull { it.id == res.id }
                        if (paper != null) {
                            studyViewModel.openOrDownloadQuestionPaper(paper, openImmediately = true)
                        } else {
                            selectedTab = 2
                        }
                    }
                    else -> {
                        if (res.subjectId.isNotBlank()) {
                            openSubjectId = res.subjectId
                        }
                    }
                }
            },
            onDismiss = { showGlobalSearch = false }
        )
    }

    // Built-In In-App PDF Viewer Dialog
    val pdfToView = activePdf
    if (pdfToView != null) {
        InAppPdfViewerDialog(
            pdfState = pdfToView,
            onShare = { studyViewModel.sharePdf(pdfToView.file, pdfToView.title) },
            onDismiss = studyViewModel::closePdfViewer
        )
    }
}
