package com.example.features.student

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChatAttachment
import com.example.features.ai.ChatSpeechPlayer
import com.example.features.ai.PendingAttachmentPreview
import com.example.presentation.DegreeDepartment
import com.example.presentation.MarksFormat
import com.example.presentation.StructuredAnswerStyle
import com.example.presentation.StudentModeUiState
import com.example.presentation.StudyMaterialMode
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.GeminiSparkleMark
import com.example.ui.components.MarkdownText
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ShimmerSkeletonCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyMaterialAnalyzerTab(
    department: DegreeDepartment,
    subjectFocus: String,
    materialInput: String,
    onMaterialInputChange: (String) -> Unit,
    uiState: StudentModeUiState,
    speechPlayer: ChatSpeechPlayer,
    onOpenDepartmentPicker: () -> Unit,
    onSelectMaterialMode: (StudyMaterialMode) -> Unit,
    onSnapCamera: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onAnalyze: () -> Unit,
    onExtractToBank: () -> Unit,
    onStop: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSaveToNotes: (String) -> Unit
) {
    val activeResult = uiState.materialStreamingResult ?: uiState.materialFinalResult
    val isBusy = uiState.isAnalyzingMaterial || uiState.isExtractingBank

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Context summary strip
        item(key = "material_context_card") {
            BaluSurfaceCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                onClick = onOpenDepartmentPicker,
                modifier = Modifier.fillMaxWidth()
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
                            text = if (subjectFocus.isNotBlank()) "Focus: $subjectFocus" else "Tap to set active semester or subject",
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

        // Material Input + Mode + Attachments
        item(key = "material_input_card") {
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Study Material & Syllabus",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))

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
                            modifier = Modifier.testTag("student_material_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = materialInput,
                    onValueChange = onMaterialInputChange,
                    placeholder = {
                        Text("Paste lecture notes, textbook excerpts, or syllabus topics—or snap/attach PDFs below…")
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
                        .testTag("student_material_input")
                )

                Spacer(Modifier.height(12.dp))
                StudentAttachmentStrip(
                    attachments = uiState.pendingAttachments,
                    isAttaching = uiState.isAttaching,
                    onSnapCamera = onSnapCamera,
                    onPickPhotos = onPickPhotos,
                    onPickFiles = onPickFiles,
                    onRemoveAttachment = onRemoveAttachment
                )

                Spacer(Modifier.height(14.dp))

                if (isBusy) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = if (uiState.isExtractingBank) "Extracting structured questions…" else "Analyzing study material…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onStop,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.testTag("student_stop_button")
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                } else {
                    PrimaryActionButton(
                        text = "Analyze Material",
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = onAnalyze,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_analyze_material_button")
                    )
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = onExtractToBank,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("student_extract_bank_button")
                    ) {
                        Icon(Icons.Outlined.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Extract 5 Questions to Bank")
                    }
                }
            }
        }

        if (uiState.error != null) {
            item(key = "material_error") {
                ErrorBannerCard(message = uiState.error, onRetry = onAnalyze)
            }
        }

        if (uiState.isAnalyzingMaterial && activeResult.isNullOrBlank()) {
            item(key = "material_skeleton") {
                ShimmerSkeletonCard(lines = 5)
            }
        }

        if (!activeResult.isNullOrBlank()) {
            item(key = "material_output") {
                StudentMarkdownResultCard(
                    headerTitle = uiState.materialMode.label,
                    markdown = activeResult,
                    isStreaming = uiState.isAnalyzingMaterial,
                    isSpeaking = speechPlayer.speakingMessageId == 1001L,
                    onToggleSpeak = { speechPlayer.toggle(1001L, activeResult) },
                    onCopy = { onCopy(activeResult) },
                    onShare = { onShare(activeResult) },
                    onSaveToNotes = { onSaveToNotes(activeResult) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StructuredAnswerLabTab(
    department: DegreeDepartment,
    subjectFocus: String,
    questionInput: String,
    onQuestionInputChange: (String) -> Unit,
    uiState: StudentModeUiState,
    speechPlayer: ChatSpeechPlayer,
    onSelectMarksFormat: (MarksFormat) -> Unit,
    onSelectAnswerStyle: (StructuredAnswerStyle) -> Unit,
    onSnapCamera: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onGenerate: () -> Unit,
    onStop: () -> Unit,
    onSaveToBank: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSaveToNotes: (String) -> Unit
) {
    val activeResult = uiState.answerStreamingResult ?: uiState.answerFinalResult

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "answer_lab_input") {
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Exam Marks Pattern",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MarksFormat.entries, key = { it.name }) { marks ->
                        FilterChip(
                            selected = uiState.marksFormat == marks,
                            onClick = { onSelectMarksFormat(marks) },
                            label = { Text(marks.label) },
                            shape = RoundedCornerShape(16.dp),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("student_marks_${marks.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Answer Structure",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StructuredAnswerStyle.entries.forEach { style ->
                        FilterChip(
                            selected = uiState.answerStyle == style,
                            onClick = { onSelectAnswerStyle(style) },
                            label = { Text(style.label, style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(16.dp),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = questionInput,
                    onValueChange = onQuestionInputChange,
                    placeholder = {
                        val hintSubject = subjectFocus.ifBlank { department.sampleSubjects.first() }
                        Text("Enter your $hintSubject exam question or attach a question paper photo…")
                    },
                    minLines = 3,
                    maxLines = 7,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_answer_question_input")
                )

                Spacer(Modifier.height(12.dp))
                StudentAttachmentStrip(
                    attachments = uiState.pendingAttachments,
                    isAttaching = uiState.isAttaching,
                    onSnapCamera = onSnapCamera,
                    onPickPhotos = onPickPhotos,
                    onPickFiles = onPickFiles,
                    onRemoveAttachment = onRemoveAttachment
                )

                Spacer(Modifier.height(14.dp))
                if (uiState.isGeneratingAnswer) {
                    OutlinedButton(
                        onClick = onStop,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("student_answer_stop_button")
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Stop Generating")
                    }
                } else {
                    PrimaryActionButton(
                        text = "Generate ${uiState.marksFormat.label} Answer",
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = onGenerate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_generate_answer_button")
                    )
                }
            }
        }

        if (uiState.error != null) {
            item(key = "answer_error") {
                ErrorBannerCard(message = uiState.error, onRetry = onGenerate)
            }
        }

        if (uiState.isGeneratingAnswer && activeResult.isNullOrBlank()) {
            item(key = "answer_skeleton") {
                ShimmerSkeletonCard(lines = 5)
            }
        }

        if (!activeResult.isNullOrBlank()) {
            item(key = "answer_output") {
                StudentMarkdownResultCard(
                    headerTitle = "${uiState.marksFormat.label} • ${uiState.answerStyle.label}",
                    markdown = activeResult,
                    isStreaming = uiState.isGeneratingAnswer,
                    isSpeaking = speechPlayer.speakingMessageId == 1002L,
                    onToggleSpeak = { speechPlayer.toggle(1002L, activeResult) },
                    onCopy = { onCopy(activeResult) },
                    onShare = { onShare(activeResult) },
                    onSaveToNotes = { onSaveToNotes(activeResult) },
                    extraPrimaryAction = if (!uiState.isGeneratingAnswer) {
                        {
                            FilledTonalButton(
                                onClick = onSaveToBank,
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("student_save_answer_to_bank_button")
                            ) {
                                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save to Bank", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun StudentAttachmentStrip(
    attachments: List<ChatAttachment>,
    isAttaching: Boolean,
    onSnapCamera: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onRemoveAttachment: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AttachmentActionPill(
            icon = Icons.Outlined.PhotoCamera,
            label = "Snap",
            onClick = onSnapCamera,
            modifier = Modifier
                .weight(1f)
                .testTag("student_attach_camera")
        )
        AttachmentActionPill(
            icon = Icons.Outlined.PhotoLibrary,
            label = "Photos",
            onClick = onPickPhotos,
            modifier = Modifier
                .weight(1f)
                .testTag("student_attach_photos")
        )
        AttachmentActionPill(
            icon = Icons.Outlined.AttachFile,
            label = "PDF/Doc",
            onClick = onPickFiles,
            modifier = Modifier
                .weight(1f)
                .testTag("student_attach_docs")
        )
    }

    if (isAttaching) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Preparing study file…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (attachments.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(attachments, key = { it.id }) { att ->
                PendingAttachmentPreview(
                    attachment = att,
                    onRemove = { onRemoveAttachment(att.id) }
                )
            }
        }
    }
}

@Composable
private fun AttachmentActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StudentMarkdownResultCard(
    headerTitle: String,
    markdown: String,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSaveToNotes: () -> Unit,
    extraPrimaryAction: (@Composable () -> Unit)? = null
) {
    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GeminiSparkleMark(size = 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (isStreaming) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            }
        }

        Spacer(Modifier.height(12.dp))
        MarkdownText(markdown = markdown)

        if (!isStreaming) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleSpeak,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Outlined.StopCircle else Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = if (isSpeaking) "Stop reading" else "Listen",
                            tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TextButton(onClick = onSaveToNotes) {
                        Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Note")
                    }
                }
                extraPrimaryAction?.invoke()
            }
        }
    }
}
