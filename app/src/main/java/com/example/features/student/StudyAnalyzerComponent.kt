package com.example.features.student

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.FileUtils
import com.example.domain.model.HighlightedExamQuestion
import com.example.domain.model.StudyAnalysisReport
import com.example.features.ai.ChatSpeechPlayer
import com.example.features.ai.PendingAttachmentPreview
import com.example.features.ai.rememberChatSpeechPlayer
import com.example.presentation.DegreeDepartment
import com.example.presentation.StudentModeUiState
import com.example.presentation.StudentModeViewModel
import com.example.presentation.StudyMaterialMode
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.GeminiSparkleMark
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch

@Composable
fun StudyAnalyzerScreen(
    viewModel: StudentModeViewModel,
    isFavorite: Boolean,
    providerLabel: String,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onChangeDepartment: () -> Unit,
    onSaveToNotes: (title: String, content: String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val currentDepartment = remember(settings.studentDepartment) {
        viewModel.resolveDepartment(settings.studentDepartment)
    }

    var notesInput by rememberSaveable { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    val speechPlayer = rememberChatSpeechPlayer(
        onUnavailable = {
            scope.launch { snackbarHostState.showSnackbar("Text-to-speech is unavailable on this device.") }
        }
    )

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            viewModel.addAttachments(listOf(uri), forceImage = true)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addAttachments(uris, forceImage = true)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addAttachments(uris, forceImage = false)
    }

    ToolScaffold(
        title = "Study Analyzer",
        subtitle = "${currentDepartment.shortName} • $providerLabel",
        isFavorite = isFavorite,
        onBack = {
            speechPlayer.stop()
            onBack()
        },
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHostState,
        extraActions = {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onChangeDepartment)
                    .testTag("study_analyzer_department_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = currentDepartment.shortName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Change department",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    ) {
        StudyAnalyzerComponent(
            department = currentDepartment,
            subjectFocus = settings.studentSemester,
            notesInput = notesInput,
            onNotesInputChange = { notesInput = it },
            uiState = uiState,
            speechPlayer = speechPlayer,
            onChangeDepartment = onChangeDepartment,
            onSelectMaterialMode = viewModel::selectMaterialMode,
            onCaptureCamera = {
                runCatching { FileUtils.createCameraCaptureUri(context) }
                    .onSuccess { (uri, _) ->
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    }
                    .onFailure {
                        scope.launch { snackbarHostState.showSnackbar("Unable to open camera right now.") }
                    }
            },
            onPickPhotos = {
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickFiles = {
                documentPickerLauncher.launch(arrayOf("application/pdf", "text/*", "image/*"))
            },
            onRemoveAttachment = viewModel::removeAttachment,
            onAnalyze = { viewModel.analyzeStudyMaterial(notesInput) },
            onStop = viewModel::stopGenerating,
            onSaveQuestionToBank = viewModel::saveHighlightedQuestionToBank,
            onSaveAllQuestionsToBank = viewModel::saveAllHighlightedQuestionsToBank,
            onCopy = { text ->
                clipboard.setText(AnnotatedString(text))
                scope.launch { snackbarHostState.showSnackbar("Study analysis copied") }
            },
            onShare = { text, title ->
                FileUtils.shareText(context, text, title)
            },
            onSaveToNotes = { title, content ->
                onSaveToNotes(title, content)
                scope.launch { snackbarHostState.showSnackbar("Saved study summary to Notes") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyAnalyzerComponent(
    department: DegreeDepartment,
    subjectFocus: String,
    notesInput: String,
    onNotesInputChange: (String) -> Unit,
    uiState: StudentModeUiState,
    speechPlayer: ChatSpeechPlayer,
    onChangeDepartment: () -> Unit,
    onSelectMaterialMode: (StudyMaterialMode) -> Unit,
    onCaptureCamera: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onAnalyze: () -> Unit,
    onStop: () -> Unit,
    onSaveQuestionToBank: (HighlightedExamQuestion) -> Unit,
    onSaveAllQuestionsToBank: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (text: String, title: String) -> Unit,
    onSaveToNotes: (title: String, content: String) -> Unit
) {
    val report = uiState.studyAnalysisReport

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Department Context Banner
        item(key = "analyzer_dept_banner") {
            BaluSurfaceCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                onClick = onChangeDepartment,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_analyzer_dept_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = department.fullName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (subjectFocus.isNotBlank()) "Subject: $subjectFocus" else "Tap to change department or subject focus",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 2. Capture Camera Notes + Text Input Card
        item(key = "analyzer_capture_and_input") {
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                // Featured Camera Capture Action
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onCaptureCamera)
                        .testTag("study_analyzer_camera_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = "Capture notes with camera",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Capture Study Notes with Camera",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Snap notebook pages, textbook chapters, or whiteboard diagrams",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Secondary attachment actions (Gallery & PDF/Docs)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickPhotos,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("study_analyzer_gallery_button")
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery Photos", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onPickFiles,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("study_analyzer_docs_button")
                    ) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF / Notes", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (uiState.isAttaching) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Preparing captured study page…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (uiState.pendingAttachments.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.pendingAttachments, key = { it.id }) { att ->
                            PendingAttachmentPreview(
                                attachment = att,
                                onRemove = { onRemoveAttachment(att.id) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StudyMaterialMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.materialMode == mode,
                            onClick = { onSelectMaterialMode(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(16.dp),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("study_analyzer_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = onNotesInputChange,
                    placeholder = {
                        Text("Type or paste your lecture notes, chapter text, or key concepts…")
                    },
                    minLines = 4,
                    maxLines = 9,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_analyzer_notes_input")
                )

                Spacer(Modifier.height(14.dp))
                if (uiState.isAnalyzingMaterial) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Gemini is summarizing & spotting exam questions…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onStop,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("study_analyzer_stop_button")
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                } else {
                    PrimaryActionButton(
                        text = "Analyze & Highlight Questions",
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = onAnalyze,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_analyzer_submit_button")
                    )
                }
            }
        }

        if (uiState.error != null) {
            item(key = "analyzer_error") {
                ErrorBannerCard(message = uiState.error, onRetry = onAnalyze)
            }
        }

        if (uiState.isAnalyzingMaterial && report == null) {
            item(key = "analyzer_skeleton") {
                ShimmerSkeletonCard(lines = 5)
            }
        }

        if (report != null) {
            // 3. Executive Overview + Key Points Summary Card
            item(key = "analyzer_summary_card") {
                StudySummaryOverviewCard(
                    report = report,
                    isSpeaking = speechPlayer.speakingMessageId == 3001L,
                    onToggleSpeak = { speechPlayer.toggle(3001L, report.toFormattedMarkdown()) },
                    onCopy = { onCopy(report.toFormattedMarkdown()) },
                    onShare = { onShare(report.toFormattedMarkdown(), "${report.topicTitle} — Study Summary") },
                    onSaveToNotes = { onSaveToNotes(report.topicTitle, report.toFormattedMarkdown()) }
                )
            }

            // 4. Highlighted Potential Exam Questions Header
            if (report.potentialQuestions.isNotEmpty()) {
                item(key = "analyzer_questions_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Quiz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Potential Exam Questions (${report.potentialQuestions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        FilledTonalButton(
                            onClick = onSaveAllQuestionsToBank,
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("study_analyzer_save_all_questions")
                        ) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save All", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                itemsIndexed(
                    items = report.potentialQuestions,
                    key = { idx, q -> "hl_${idx}_${q.question.hashCode()}" }
                ) { idx, question ->
                    HighlightedExamQuestionCard(
                        index = idx + 1,
                        item = question,
                        isSaved = question.question in uiState.savedHighlightedQuestions,
                        onSaveToBank = { onSaveQuestionToBank(question) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudySummaryOverviewCard(
    report: StudyAnalysisReport,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSaveToNotes: () -> Unit
) {
    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GeminiSparkleMark(size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = report.topicTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        if (report.overview.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = report.overview,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (report.keyPoints.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Key Points Summary",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.keyPoints.forEachIndexed { idx, point ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (report.keyTerms.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Key Terms & Formulas",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                report.keyTerms.forEach { term ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Text(
                            text = term,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleSpeak, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Outlined.StopCircle else Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = if (isSpeaking) "Stop speaking" else "Listen to summary",
                        tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy summary", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onShare, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share summary", modifier = Modifier.size(18.dp))
                }
            }
            TextButton(
                onClick = onSaveToNotes,
                modifier = Modifier.testTag("study_analyzer_save_note_button")
            ) {
                Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Save Note")
            }
        }
    }
}

@Composable
private fun HighlightedExamQuestionCard(
    index: Int,
    item: HighlightedExamQuestion,
    isSaved: Boolean,
    onSaveToBank: () -> Unit
) {
    var showOutline by rememberSaveable(item.question) { mutableStateOf(false) }
    val isHighPriority = item.likelihood.equals("High", ignoreCase = true)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isHighPriority) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_analyzer_question_$index")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = item.marksLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = if (isHighPriority) "High Probability" else "Likely Question",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isHighPriority) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                TextButton(
                    onClick = onSaveToBank,
                    enabled = !isSaved,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("study_analyzer_save_q_$index")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                        contentDescription = if (isSaved) "Saved to bank" else "Save question to bank",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSaved) "Saved" else "Save", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Q$index. ${item.question}",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.whyItMatters.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.whyItMatters,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (item.answerOutline.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showOutline = !showOutline }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showOutline) "Hide key answer outline" else "View key answer outline",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showOutline) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                AnimatedVisibility(visible = showOutline) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Text(
                            text = item.answerOutline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
