package com.example.features.ai

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.FileUtils
import com.example.presentation.DegreeAnalysisMode
import com.example.presentation.DegreeAnalystViewModel
import com.example.presentation.DegreeDepartment
import com.example.presentation.MarksFormat
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.GeminiSparkleMark
import com.example.ui.components.MarkdownText
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch

@Composable
fun DegreeAnalystScreen(
    viewModel: DegreeAnalystViewModel,
    isFavorite: Boolean,
    providerLabel: String,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveToNotes: (title: String, content: String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHost = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var questionText by rememberSaveable { mutableStateOf("") }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    val speechPlayer = rememberChatSpeechPlayer(
        onUnavailable = {
            scope.launch { snackbarHost.showSnackbar("Text-to-speech is not ready on this device") }
        }
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addAttachments(uris, forceImage = true)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addAttachments(uris, forceImage = false)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCaptureUri
        pendingCaptureUri = null
        if (ok && uri != null) {
            viewModel.addAttachments(listOf(uri), forceImage = true)
        }
    }

    ToolScaffold(
        title = "Degree Question Analyst",
        subtitle = providerLabel,
        isFavorite = isFavorite,
        onBack = {
            speechPlayer.stop()
            onBack()
        },
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Department Selector
            item(key = "dept_selector") {
                BaluSurfaceCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Department & Subject",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DegreeDepartment.entries) { dept ->
                                val selected = uiState.selectedDepartment == dept
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectDepartment(dept) },
                                    label = { Text(dept.shortName) },
                                    shape = RoundedCornerShape(20.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("degree_dept_${dept.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = uiState.selectedDepartment.fullName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Quick subject chips for the chosen department
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(uiState.selectedDepartment.sampleSubjects) { subject ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { viewModel.setSubjectOrSemester(subject) }
                                ) {
                                    Text(
                                        text = subject,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = uiState.subjectOrSemester,
                            onValueChange = viewModel::setSubjectOrSemester,
                            placeholder = { Text("Subject / Semester (e.g., Sem 4 • Operating Systems)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("degree_subject_input")
                        )
                    }
                }
            }

            // 2. Mode & Marks Format Selector
            item(key = "mode_and_marks") {
                BaluSurfaceCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Analysis Mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DegreeAnalysisMode.entries) { mode ->
                                FilterChip(
                                    selected = uiState.mode == mode,
                                    onClick = { viewModel.selectMode(mode) },
                                    label = { Text(mode.label) },
                                    shape = RoundedCornerShape(20.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("degree_mode_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "University Marks Pattern",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MarksFormat.entries) { marks ->
                                FilterChip(
                                    selected = uiState.marksFormat == marks,
                                    onClick = { viewModel.selectMarksFormat(marks) },
                                    label = { Text(marks.label) },
                                    shape = RoundedCornerShape(20.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("degree_marks_${marks.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Question / Paper Input + Camera / Photo / PDF Attachment Bar
            item(key = "question_input_card") {
                BaluSurfaceCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = when (uiState.mode) {
                                DegreeAnalysisMode.IMPORTANT_QUESTIONS -> "Syllabus Unit or Notes"
                                else -> "Exam Question or Question Paper"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        AnimatedVisibility(visible = uiState.pendingAttachments.isNotEmpty() || uiState.isAttaching) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(uiState.pendingAttachments, key = { it.id }) { att ->
                                    PendingAttachmentPreview(
                                        attachment = att,
                                        onRemove = { viewModel.removeAttachment(att.id) }
                                    )
                                }
                                if (uiState.isAttaching) {
                                    item(key = "degree_attaching_spinner") {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = questionText,
                            onValueChange = { questionText = it },
                            placeholder = {
                                Text(
                                    when (uiState.mode) {
                                        DegreeAnalysisMode.IMPORTANT_QUESTIONS ->
                                            "Paste a syllabus unit, topic name, or attach previous year paper…"
                                        else ->
                                            "Paste an exam question, numerical problem, or snap/attach a question paper…"
                                    }
                                )
                            },
                            minLines = 3,
                            maxLines = 8,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("degree_question_input")
                        )

                        // Attach Question Paper controls (Camera / Gallery / PDF)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DegreeAttachChip(
                                icon = Icons.Outlined.PhotoCamera,
                                label = "Snap Paper",
                                onClick = {
                                    runCatching {
                                        val (uri, _) = FileUtils.createCameraCaptureUri(context)
                                        pendingCaptureUri = uri
                                        cameraLauncher.launch(uri)
                                    }.onFailure {
                                        scope.launch { snackbarHost.showSnackbar("Camera unavailable") }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("degree_camera_button")
                            )
                            DegreeAttachChip(
                                icon = Icons.Outlined.AddPhotoAlternate,
                                label = "Photo",
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("degree_photo_button")
                            )
                            DegreeAttachChip(
                                icon = Icons.Outlined.AttachFile,
                                label = "PDF / File",
                                onClick = { filePicker.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("degree_file_button")
                            )
                        }

                        if (uiState.isLoading) {
                            Button(
                                onClick = { viewModel.stopGenerating() },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onSurface,
                                    contentColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("degree_stop_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Stop generating")
                            }
                        } else {
                            PrimaryActionButton(
                                text = uiState.mode.ctaLabel,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    speechPlayer.stop()
                                    viewModel.analyze(questionText)
                                },
                                enabled = (questionText.isNotBlank() || uiState.pendingAttachments.isNotEmpty()) && !uiState.isAttaching,
                                modifier = Modifier.testTag("degree_analyze_button")
                            )
                        }
                    }
                }
            }

            // 4. Error Banner
            if (uiState.error != null) {
                item(key = "degree_error") {
                    ErrorBannerCard(
                        message = uiState.error!!,
                        onRetry = { viewModel.retry() }
                    )
                }
            }

            // 5. Gemini Streaming & Final Result Card
            val displayMarkdown = uiState.streamingResult ?: uiState.finalResult
            if (uiState.isLoading || !displayMarkdown.isNullOrBlank()) {
                item(key = "degree_result_card") {
                    val pulse = rememberInfiniteTransition(label = "degree_pulse")
                    val alpha by pulse.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "degree_sparkle_alpha"
                    )
                    BaluSurfaceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GeminiSparkleMark(
                                        size = 20.dp,
                                        modifier = Modifier.alpha(if (uiState.isLoading) alpha else 1f)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (uiState.isLoading) "Analyzing for ${uiState.selectedDepartment.shortName}…" else "Analysis & Answer",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (!uiState.isLoading && !displayMarkdown.isNullOrBlank()) {
                                    TextButton(
                                        onClick = {
                                            val title = buildString {
                                                append(uiState.selectedDepartment.shortName)
                                                if (uiState.subjectOrSemester.isNotBlank()) {
                                                    append(" - ${uiState.subjectOrSemester.trim()}")
                                                } else if (questionText.isNotBlank()) {
                                                    append(" - ${questionText.trim().take(28)}")
                                                }
                                            }
                                            onSaveToNotes(title, displayMarkdown)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { snackbarHost.showSnackbar("Saved to Notes for exam revision") }
                                        },
                                        modifier = Modifier.testTag("degree_save_note_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save Note")
                                    }
                                }
                            }

                            if (displayMarkdown.isNullOrBlank()) {
                                Text(
                                    text = "Reading question structure and preparing ${uiState.marksFormat.label} answer…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                MarkdownText(markdown = displayMarkdown)
                            }

                            if (!uiState.isLoading && !displayMarkdown.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    val isSpeaking = speechPlayer.speakingMessageId == 999L
                                    IconButton(
                                        onClick = { speechPlayer.toggle(999L, displayMarkdown) },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("degree_listen_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Outlined.StopCircle else Icons.AutoMirrored.Outlined.VolumeUp,
                                            contentDescription = if (isSpeaking) "Stop listening" else "Listen aloud",
                                            tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            FileUtils.copyToClipboard(context, "Degree Answer", displayMarkdown)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { snackbarHost.showSnackbar("Copied to clipboard") }
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy answer",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { FileUtils.shareText(context, displayMarkdown) },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = "Share answer",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            speechPlayer.stop()
                                            viewModel.retry()
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("degree_regenerate_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = "Regenerate",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DegreeAttachChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
