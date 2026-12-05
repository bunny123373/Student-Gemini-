package com.example.ui.mocktests

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AuAcademicCatalog
import com.example.domain.model.AcademicSubject
import com.example.domain.model.MockAttemptDoc
import com.example.domain.model.MockTestDoc
import com.example.domain.model.StarQuestionDoc
import com.example.domain.model.UserProfileDoc
import com.example.presentation.ActiveMockExamState
import com.example.presentation.LiveExamGenUiState
import com.example.presentation.StarGenUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockTestsScreen(
    profile: UserProfileDoc,
    attempts: List<MockAttemptDoc>,
    cloudStarQuestions: List<StarQuestionDoc>,
    activeExam: ActiveMockExamState?,
    starGenState: StarGenUiState,
    liveExamGenState: LiveExamGenUiState,
    initialMode: Int = 0,
    onEditCountdown: () -> Unit,
    onGenerateLiveStarQs: (subject: AcademicSubject, focusUnit: Int?) -> Unit,
    onClearStarGenError: () -> Unit,
    onToggleStarMastered: (questionId: String) -> Unit,
    onDeleteStarQuestion: (docId: String) -> Unit,
    onGenerateLiveMockExam: (subject: AcademicSubject, questionCount: Int, difficulty: String) -> Unit,
    onClearLiveExamError: () -> Unit,
    onSpeak: (title: String, english: String, telugu: String) -> Unit,
    onAskAi: (subjectId: String, subjectName: String, regulation: String, semester: Int, question: String) -> Unit,
    onStartTest: (MockTestDoc) -> Unit,
    onSelectAnswer: (questionId: String, optionIndex: Int) -> Unit,
    onToggleFlag: (questionId: String) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSubmitExam: () -> Unit,
    onExitExam: () -> Unit
) {
    if (activeExam != null) {
        ActiveMockExamView(
            state = activeExam,
            onSelectAnswer = onSelectAnswer,
            onToggleFlag = onToggleFlag,
            onGoToQuestion = onGoToQuestion,
            onSubmitExam = onSubmitExam,
            onExitExam = onExitExam,
            onSpeak = onSpeak,
            onAskAi = onAskAi
        )
        return
    }

    var selectedMode by rememberSaveable(initialMode) { mutableIntStateOf(initialMode) } // 0 = Star Qs (LMR), 1 = Live AI Exams

    val courseSubjects = remember(profile.selectedRegulation, profile.selectedCourseId) {
        AuAcademicCatalog.getSubjects(
            regulation = profile.selectedRegulation,
            courseId = profile.selectedCourseId
        )
    }

    val modeHeader: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "SIA Exam Ready Hub",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${profile.selectedUniversity} • R${profile.selectedRegulation} • Live AI Star Qs & Timed PYQ Exams",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_ready_mode_switcher")
            ) {
                val modes = listOf("Star Qs (LMR)", "Live AI Exams")
                modes.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedMode == idx,
                        onClick = { selectedMode = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                        modifier = Modifier.testTag("exam_ready_mode_$idx")
                    ) {
                        Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (selectedMode == 0) {
        StarQsLmrPanel(
            profile = profile,
            subjects = courseSubjects,
            cloudStarQuestions = cloudStarQuestions,
            starGenState = starGenState,
            onEditCountdown = onEditCountdown,
            onGenerateLiveStarQs = onGenerateLiveStarQs,
            onClearStarGenError = onClearStarGenError,
            onToggleMastered = onToggleStarMastered,
            onDeleteStarQuestion = onDeleteStarQuestion,
            onSpeak = onSpeak,
            onAskAi = onAskAi,
            headerContent = modeHeader
        )
        return
    }

    // Mode 1: Live AI Exams + Timed Mock Tests + Cloud Score History
    val defaultSubject = remember(courseSubjects, profile.selectedSemester) {
        courseSubjects.firstOrNull { it.semester == profile.selectedSemester } ?: courseSubjects.firstOrNull()
    }
    var liveExamSubjectId by remember(defaultSubject?.id) { mutableStateOf(defaultSubject?.id) }
    val selectedLiveSubject = courseSubjects.firstOrNull { it.id == liveExamSubjectId } ?: defaultSubject
    var liveQuestionCount by remember { mutableIntStateOf(5) }
    var liveDifficulty by remember { mutableStateOf("University PYQ") }

    var semesterFilter by remember { mutableIntStateOf(0) }
    val tests = remember(profile.selectedRegulation, profile.selectedCourseId, semesterFilter) {
        AuAcademicCatalog.getMockTests(
            regulation = profile.selectedRegulation,
            courseId = profile.selectedCourseId,
            semester = if (semesterFilter == 0) null else semesterFilter
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { modeHeader() }

        // Live AI PYQ Mock Exam Generator Card (Zero-Mock Live Gemini Generation)
        if (selectedLiveSubject != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Generate Live AI PYQ Exam",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Fresh timed MCQs generated live from your R${profile.selectedRegulation} syllabus with EN + తెలుగు answer keys",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            courseSubjects.forEach { sub ->
                                FilterChip(
                                    selected = liveExamSubjectId == sub.id,
                                    onClick = {
                                        liveExamSubjectId = sub.id
                                        onClearLiveExamError()
                                    },
                                    label = { Text("S${sub.semester}: ${sub.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10).forEach { count ->
                                FilterChip(
                                    selected = liveQuestionCount == count,
                                    onClick = { liveQuestionCount = count },
                                    label = { Text("$count MCQs") }
                                )
                            }
                            listOf("University PYQ", "Tough Viva").forEach { diff ->
                                FilterChip(
                                    selected = liveDifficulty == diff,
                                    onClick = { liveDifficulty = diff },
                                    label = { Text(diff) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onGenerateLiveMockExam(selectedLiveSubject, liveQuestionCount, liveDifficulty)
                            },
                            enabled = liveExamGenState !is LiveExamGenUiState.Generating,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_live_exam_button")
                        ) {
                            if (liveExamGenState is LiveExamGenUiState.Generating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Building Live Timed Exam via Gemini…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate & Start $liveQuestionCount-Q Live Exam")
                            }
                        }

                        if (liveExamGenState is LiveExamGenUiState.Error) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = liveExamGenState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            onGenerateLiveMockExam(selectedLiveSubject, liveQuestionCount, liveDifficulty)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Summary KPI Card from Cloud Score History
        if (attempts.isNotEmpty()) {
            item {
                val avgPct = remember(attempts) {
                    val sum = attempts.sumOf { (it.score * 100) / it.totalQuestions.coerceAtLeast(1) }
                    sum / attempts.size
                }
                val bestPct = remember(attempts) {
                    attempts.maxOf { (it.score * 100) / it.totalQuestions.coerceAtLeast(1) }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Mock Exam Performance",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${attempts.size} exams completed • Avg $avgPct% • Best $bestPct%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Syllabus Timed Practice Papers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = semesterFilter == 0,
                        onClick = { semesterFilter = 0 },
                        label = { Text("All Sems") }
                    )
                    (1..6).forEach { sem ->
                        FilterChip(
                            selected = semesterFilter == sem,
                            onClick = { semesterFilter = sem },
                            label = { Text("Sem $sem") }
                        )
                    }
                }
            }
        }

        items(tests, key = { it.id }) { test ->
            val lastAttempt = attempts.firstOrNull { it.mockTestId == test.id }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mock_test_card_${test.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Sem ${test.semester} • R${test.regulation} • ${test.sourceTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (lastAttempt != null) {
                            Text(
                                text = "Last: ${lastAttempt.score}/${lastAttempt.totalQuestions}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = test.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${test.questions.size} MCQs • ${test.durationMinutes} Mins Timed Exam • Instant Bilingual Key",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = { onStartTest(test) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_mock_${test.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (lastAttempt == null) "Start Timed Mock Test" else "Retake Mock Test")
                    }
                }
            }
        }

        if (attempts.isNotEmpty()) {
            item {
                Text(
                    text = "Cloud Score History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(attempts.take(10), key = { it.docId }) { att ->
                val pct = (att.score * 100) / att.totalQuestions.coerceAtLeast(1)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(att.subjectName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Sem ${att.semester} • R${att.regulation} • ${att.durationSeconds}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (pct >= 60) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${att.score}/${att.totalQuestions} ($pct%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveMockExamView(
    state: ActiveMockExamState,
    onSelectAnswer: (String, Int) -> Unit,
    onToggleFlag: (String) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSubmitExam: () -> Unit,
    onExitExam: () -> Unit,
    onSpeak: (title: String, english: String, telugu: String) -> Unit,
    onAskAi: (subjectId: String, subjectName: String, regulation: String, semester: Int, question: String) -> Unit
) {
    BackHandler(onBack = onExitExam)

    val mins = state.remainingSeconds / 60
    val secs = state.remainingSeconds % 60
    val timerText = "%02d:%02d".format(mins, secs)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (state.submitted) "Mock Exam Scorecard" else state.test.subjectName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sem ${state.test.semester} • Regulation R${state.test.regulation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onExitExam) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit exam")
                    }
                },
                actions = {
                    if (!state.submitted) {
                        Surface(
                            color = if (state.remainingSeconds < 60) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(timerText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.submitted) {
            val pct = (state.score * 100) / state.test.questions.size.coerceAtLeast(1)
            val elapsed = (state.totalDurationSeconds - state.remainingSeconds).coerceAtLeast(0)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Score: ${state.score} / ${state.test.questions.size} ($pct%)",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Time taken: ${elapsed}s • Synced to Cloud Score History",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(
                                onClick = onExitExam,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mock_finish_done_button")
                            ) {
                                Text("Back to Mock Tests")
                            }
                        }
                    }
                }

                item {
                    Text("Detailed Answer Key & Explanations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(state.test.questions, key = { it.id }) { q ->
                    val chosen = state.selectedAnswers[q.id]
                    val correct = chosen == q.correctIndex
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (correct) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = if (correct) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (correct) "Correct • ${q.previousYearTag}" else "Review • ${q.previousYearTag}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (correct) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(q.prompt, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Correct Answer: ${q.options.getOrElse(q.correctIndex) { "" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (chosen != null && !correct) {
                                Text(
                                    text = "Your Answer: ${q.options.getOrElse(chosen) { "" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            HorizontalDivider()
                            Text(q.explanationEnglish, style = MaterialTheme.typography.bodySmall)
                            Text(q.explanationTelugu, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSpeak(
                                            "MCQ Explanation • ${state.test.subjectName}",
                                            "${q.prompt}. Correct answer: ${q.options.getOrElse(q.correctIndex) { "" }}. ${q.explanationEnglish}",
                                            q.explanationTelugu
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Listen", style = MaterialTheme.typography.labelMedium)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        onAskAi(
                                            state.test.subjectId,
                                            state.test.subjectName,
                                            state.test.regulation,
                                            state.test.semester,
                                            q.prompt
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask AI", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(76.dp)) }
            }
        } else {
            val question = state.test.questions[state.currentQuestionIndex]
            val selectedOpt = state.selectedAnswers[question.id]
            val isFlagged = question.id in state.flaggedQuestionIds
            val progress = (state.selectedAnswers.size.toFloat() / state.test.questions.size.coerceAtLeast(1).toFloat())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                // Question Palette
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.test.questions.forEachIndexed { idx, q ->
                        val answered = state.selectedAnswers.containsKey(q.id)
                        val flagged = q.id in state.flaggedQuestionIds
                        FilterChip(
                            selected = idx == state.currentQuestionIndex,
                            onClick = { onGoToQuestion(idx) },
                            label = {
                                Text(
                                    text = "Q${idx + 1}" + (if (flagged) "*" else if (answered) " ✓" else "")
                                )
                            }
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Question ${state.currentQuestionIndex + 1} of ${state.test.questions.size} • ${question.previousYearTag}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { onToggleFlag(question.id) }) {
                                Icon(
                                    imageVector = if (isFlagged) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                                    contentDescription = "Flag question",
                                    tint = if (isFlagged) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = question.prompt,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        question.options.forEachIndexed { optIdx, optText ->
                            val isChosen = selectedOpt == optIdx
                            val letter = ('A' + optIdx).toString()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isChosen) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    width = if (isChosen) 2.dp else 1.dp,
                                    color = if (isChosen) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectAnswer(question.id, optIdx) }
                                    .testTag("mock_option_$optIdx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "$letter.",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onGoToQuestion(state.currentQuestionIndex - 1) },
                        enabled = state.currentQuestionIndex > 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Previous")
                    }
                    if (state.currentQuestionIndex < state.test.questions.size - 1) {
                        FilledTonalButton(
                            onClick = { onGoToQuestion(state.currentQuestionIndex + 1) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Next")
                        }
                    } else {
                        Button(
                            onClick = onSubmitExam,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("submit_mock_exam_button")
                        ) {
                            Text("Submit Exam")
                        }
                    }
                }
            }
        }
    }
}
