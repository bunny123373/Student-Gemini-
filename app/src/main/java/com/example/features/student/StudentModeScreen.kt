package com.example.features.student

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.features.ai.rememberChatSpeechPlayer
import com.example.presentation.DegreeDepartment
import com.example.presentation.StudentModeViewModel
import com.example.presentation.StudentTab
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch

@Composable
fun StudentModeScreen(
    viewModel: StudentModeViewModel,
    isFavorite: Boolean,
    providerLabel: String,
    initialTab: StudentTab? = null,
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
    val questionBankItems by viewModel.questionBankItems.collectAsStateWithLifecycle()

    val currentDepartment = remember(settings.studentDepartment) {
        viewModel.resolveDepartment(settings.studentDepartment)
    }

    var materialInput by rememberSaveable { mutableStateOf("") }
    var answerQuestionInput by rememberSaveable { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            viewModel.selectTab(initialTab)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    val speechPlayer = rememberChatSpeechPlayer(
        onUnavailable = {
            scope.launch { snackbarHostState.showSnackbar("Text-to-speech is not ready on this device.") }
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

    val launchCamera: () -> Unit = {
        runCatching { FileUtils.createCameraCaptureUri(context) }
            .onSuccess { (uri, _) ->
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            }
            .onFailure {
                scope.launch { snackbarHostState.showSnackbar("Unable to open camera right now.") }
            }
    }

    val launchPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val launchDocPicker: () -> Unit = {
        documentPickerLauncher.launch(arrayOf("application/pdf", "text/*", "image/*"))
    }

    ToolScaffold(
        title = "Student Mode",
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
                    .testTag("student_department_pill")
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
        Column(modifier = Modifier.fillMaxSize()) {
            // Segmented Gemini-style 3-tab switcher
            StudentTabBar(
                activeTab = uiState.activeTab,
                bankCount = questionBankItems.size,
                onSelectTab = viewModel::selectTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            )

            Box(modifier = Modifier.weight(1f)) {
                when (uiState.activeTab) {
                    StudentTab.MATERIALS -> StudyAnalyzerComponent(
                        department = currentDepartment,
                        subjectFocus = settings.studentSemester,
                        notesInput = materialInput,
                        onNotesInputChange = { materialInput = it },
                        uiState = uiState,
                        speechPlayer = speechPlayer,
                        onChangeDepartment = onChangeDepartment,
                        onSelectMaterialMode = viewModel::selectMaterialMode,
                        onCaptureCamera = launchCamera,
                        onPickPhotos = launchPhotoPicker,
                        onPickFiles = launchDocPicker,
                        onRemoveAttachment = viewModel::removeAttachment,
                        onAnalyze = { viewModel.analyzeStudyMaterial(materialInput) },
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

                    StudentTab.QUESTION_BANK -> QuestionBankManagerTab(
                        currentDepartment = currentDepartment,
                        currentSubject = settings.studentSemester,
                        items = questionBankItems,
                        isExtractingBank = uiState.isExtractingBank,
                        generatingAnswerForId = uiState.generatingAnswerForId,
                        error = uiState.error,
                        speechPlayer = speechPlayer,
                        onGenerateAiBank = { topic ->
                            viewModel.extractQuestionsToBank(
                                sourceText = topic,
                                count = 5,
                                switchToBankTab = false
                            )
                        },
                        onSaveItem = viewModel::saveQuestionItem,
                        onToggleMastered = viewModel::toggleMastered,
                        onDeleteItem = viewModel::deleteQuestion,
                        onGenerateAnswerForItem = viewModel::generateAnswerForBankItem,
                        onCopy = { text ->
                            clipboard.setText(AnnotatedString(text))
                            scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                        },
                        onShare = { text, title ->
                            FileUtils.shareText(context, text, title)
                        }
                    )

                    StudentTab.ANSWERS -> StructuredAnswerLabTab(
                        department = currentDepartment,
                        subjectFocus = settings.studentSemester,
                        questionInput = answerQuestionInput,
                        onQuestionInputChange = { answerQuestionInput = it },
                        uiState = uiState,
                        speechPlayer = speechPlayer,
                        onSelectMarksFormat = viewModel::selectMarksFormat,
                        onSelectAnswerStyle = viewModel::selectAnswerStyle,
                        onSnapCamera = launchCamera,
                        onPickPhotos = launchPhotoPicker,
                        onPickFiles = launchDocPicker,
                        onRemoveAttachment = viewModel::removeAttachment,
                        onGenerate = { viewModel.generateStructuredAnswer(answerQuestionInput) },
                        onStop = viewModel::stopGenerating,
                        onSaveToBank = viewModel::saveCurrentAnswerToBank,
                        onCopy = { text ->
                            clipboard.setText(AnnotatedString(text))
                            scope.launch { snackbarHostState.showSnackbar("Answer copied") }
                        },
                        onShare = { text ->
                            FileUtils.shareText(context, text, "${currentDepartment.shortName} Exam Answer")
                        },
                        onSaveToNotes = { content ->
                            val title = "${currentDepartment.shortName} (${uiState.marksFormat.label}): ${uiState.lastAnswerQuestion.take(36)}"
                            onSaveToNotes(title, content)
                            scope.launch { snackbarHostState.showSnackbar("Saved to Notes") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentTabBar(
    activeTab: StudentTab,
    bankCount: Int,
    onSelectTab: (StudentTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudentTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val icon = when (tab) {
                    StudentTab.MATERIALS -> Icons.Outlined.MenuBook
                    StudentTab.QUESTION_BANK -> Icons.Outlined.LibraryBooks
                    StudentTab.ANSWERS -> Icons.Outlined.AutoAwesome
                }
                val label = if (tab == StudentTab.QUESTION_BANK && bankCount > 0) {
                    "Bank ($bankCount)"
                } else {
                    tab.label
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("student_tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DepartmentPickerBottomSheet(
    selectedDepartment: DegreeDepartment,
    subjectOrSemester: String,
    onSelectDepartment: (DegreeDepartment) -> Unit,
    onSubjectOrSemesterChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var localSubject by remember(subjectOrSemester) { mutableStateOf(subjectOrSemester) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "Academic Department",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tailors study analysis, question banks, and marking schemes to your degree.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = localSubject,
                onValueChange = {
                    localSubject = it
                    onSubjectOrSemesterChange(it)
                },
                label = { Text("Active Subject or Semester (Optional)") },
                placeholder = { Text("e.g. Sem 4 • ${selectedDepartment.sampleSubjects.first()}") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_subject_input")
            )

            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                selectedDepartment.sampleSubjects.forEach { subj ->
                    FilterChip(
                        selected = localSubject.equals(subj, ignoreCase = true),
                        onClick = {
                            localSubject = subj
                            onSubjectOrSemesterChange(subj)
                        },
                        label = { Text(subj, style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(16.dp),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(DegreeDepartment.entries, key = { it.name }) { dept ->
                    val selected = dept == selectedDepartment
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onSelectDepartment(dept)
                                onDismiss()
                            }
                            .testTag("student_dept_option_${dept.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.School,
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dept.shortName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = dept.fullName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
