package com.example.features.student

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.QuestionBankItem
import com.example.features.ai.ChatSpeechPlayer
import com.example.presentation.DegreeDepartment
import com.example.presentation.MarksFormat
import com.example.ui.components.BaluSearchBar
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.MarkdownText

private enum class BankFilter(val label: String) {
    ALL("All"),
    CURRENT_DEPT("My Dept"),
    TO_REVIEW("To Review"),
    MASTERED("Mastered")
}

@Composable
fun QuestionBankManagerTab(
    currentDepartment: DegreeDepartment,
    currentSubject: String,
    items: List<QuestionBankItem>,
    isExtractingBank: Boolean,
    generatingAnswerForId: Long?,
    error: String?,
    speechPlayer: ChatSpeechPlayer,
    onGenerateAiBank: (topic: String) -> Unit,
    onSaveItem: (QuestionBankItem) -> Unit,
    onToggleMastered: (id: Long, mastered: Boolean) -> Unit,
    onDeleteItem: (id: Long) -> Unit,
    onGenerateAnswerForItem: (QuestionBankItem) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (text: String, title: String) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(BankFilter.ALL) }
    var expandedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingItem by remember { mutableStateOf<QuestionBankItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val masteredCount = remember(items) { items.count { it.isMastered } }
    val filteredItems = remember(items, searchQuery, activeFilter, currentDepartment) {
        val q = searchQuery.trim().lowercase()
        items.filter { item ->
            val filterMatch = when (activeFilter) {
                BankFilter.ALL -> true
                BankFilter.CURRENT_DEPT -> item.department == currentDepartment.name
                BankFilter.TO_REVIEW -> !item.isMastered
                BankFilter.MASTERED -> item.isMastered
            }
            val searchMatch = q.isEmpty() ||
                item.question.lowercase().contains(q) ||
                item.subject.lowercase().contains(q) ||
                item.marksLabel.lowercase().contains(q)
            filterMatch && searchMatch
        }
    }

    if (showAddDialog || editingItem != null) {
        QuestionEditorDialog(
            initialItem = editingItem,
            defaultDepartment = currentDepartment.name,
            defaultSubject = currentSubject.ifBlank { currentDepartment.sampleSubjects.first() },
            onDismiss = {
                showAddDialog = false
                editingItem = null
            },
            onSave = { item ->
                onSaveItem(item)
                showAddDialog = false
                editingItem = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Progress + Quick Actions header card
        item(key = "bank_summary_card") {
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${currentDepartment.shortName} Question Bank",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (items.isEmpty()) {
                                "Build your revision bank with AI or add questions manually"
                            } else {
                                "$masteredCount of ${items.size} mastered"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        val pct = if (items.isEmpty()) 0 else (masteredCount * 100 / items.size)
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = {
                        if (items.isEmpty()) 0f else masteredCount.toFloat() / items.size.toFloat()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onGenerateAiBank(currentSubject) },
                        enabled = !isExtractingBank,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("bank_ai_generate_button")
                    ) {
                        if (isExtractingBank) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Generating…", maxLines = 1)
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Generate 5", maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("bank_add_manual_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        if (error != null) {
            item(key = "bank_error") {
                ErrorBannerCard(message = error)
            }
        }

        if (items.isNotEmpty()) {
            item(key = "bank_search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BaluSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search questions or subjects…"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BankFilter.entries, key = { it.name }) { filter ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(filter.label) },
                                shape = RoundedCornerShape(18.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item(key = "bank_empty") {
                EmptyStateCard(
                    icon = Icons.Outlined.LibraryBooks,
                    title = if (items.isEmpty()) "Your Question Bank is empty" else "No matching questions",
                    subtitle = if (items.isEmpty()) {
                        "Tap \"AI Generate 5\" above to create exam questions for ${currentDepartment.shortName}, or extract questions from your notes in the Analyze tab."
                    } else {
                        "Try switching filter pills or clearing your search query."
                    },
                    actionLabel = if (items.isEmpty()) "Generate 5 Questions" else "Show All",
                    onAction = {
                        if (items.isEmpty()) {
                            onGenerateAiBank(currentSubject)
                        } else {
                            searchQuery = ""
                            activeFilter = BankFilter.ALL
                        }
                    }
                )
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                QuestionBankCard(
                    item = item,
                    isExpanded = expandedId == item.id,
                    isGeneratingAnswer = generatingAnswerForId == item.id,
                    isSpeaking = speechPlayer.speakingMessageId == (2000L + item.id),
                    onToggleExpand = {
                        expandedId = if (expandedId == item.id) null else item.id
                    },
                    onToggleMastered = { onToggleMastered(item.id, !item.isMastered) },
                    onGenerateAnswer = { onGenerateAnswerForItem(item) },
                    onToggleSpeak = {
                        val content = item.answerMarkdown.ifBlank { item.question }
                        speechPlayer.toggle(2000L + item.id, content)
                    },
                    onEdit = { editingItem = item },
                    onCopy = {
                        val formatted = "${item.question}\n\n${item.answerMarkdown}".trim()
                        onCopy(formatted)
                    },
                    onShare = {
                        val formatted = "${item.question}\n\n${item.answerMarkdown}".trim()
                        onShare(formatted, "${item.subject} (${item.marksLabel})")
                    },
                    onDelete = { onDeleteItem(item.id) }
                )
            }
        }
    }
}

@Composable
private fun QuestionBankCard(
    item: QuestionBankItem,
    isExpanded: Boolean,
    isGeneratingAnswer: Boolean,
    isSpeaking: Boolean,
    onToggleExpand: () -> Unit,
    onToggleMastered: () -> Unit,
    onGenerateAnswer: () -> Unit,
    onToggleSpeak: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    BaluSurfaceCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bank_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(
                onClick = onToggleMastered,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("bank_mastered_toggle_${item.id}")
            ) {
                Icon(
                    imageVector = if (item.isMastered) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (item.isMastered) "Mark as unmastered" else "Mark as mastered",
                    tint = if (item.isMastered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallTagBadge(text = item.marksLabel, isPrimary = true)
                    SmallTagBadge(text = item.difficulty, isPrimary = false)
                    Text(
                        text = item.subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.question,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleExpand, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse answer" else "Expand answer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))

                if (isGeneratingAnswer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Writing structured ${item.marksLabel} answer…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (item.answerMarkdown.isNotBlank()) {
                    MarkdownText(markdown = item.answerMarkdown)
                } else {
                    Text(
                        text = "No model answer saved yet. Tap AI Answer below to generate one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onGenerateAnswer,
                        enabled = !isGeneratingAnswer,
                        modifier = Modifier.testTag("bank_ai_answer_${item.id}")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (item.answerMarkdown.isBlank()) "AI Answer" else "Refresh AI")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleSpeak, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Outlined.StopCircle else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop speaking" else "Listen",
                                tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit", modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallTagBadge(text: String, isPrimary: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isPrimary) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isPrimary) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionEditorDialog(
    initialItem: QuestionBankItem?,
    defaultDepartment: String,
    defaultSubject: String,
    onDismiss: () -> Unit,
    onSave: (QuestionBankItem) -> Unit
) {
    var subject by remember { mutableStateOf(initialItem?.subject ?: defaultSubject) }
    var question by remember { mutableStateOf(initialItem?.question ?: "") }
    var answer by remember { mutableStateOf(initialItem?.answerMarkdown ?: "") }
    var marksLabel by remember { mutableStateOf(initialItem?.marksLabel ?: MarksFormat.FIVE_MARKS.label) }
    var difficulty by remember { mutableStateOf(initialItem?.difficulty ?: "Medium") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialItem == null) "Add Question" else "Edit Question") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject / Unit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Exam Question") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_dialog_question_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarksFormat.entries.forEach { mf ->
                        FilterChip(
                            selected = marksLabel == mf.label,
                            onClick = { marksLabel = mf.label },
                            label = { Text(mf.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Easy", "Medium", "Hard").forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            label = { Text(level, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    label = { Text("Structured Answer (Optional)") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedQ = question.trim()
                    if (trimmedQ.isNotEmpty()) {
                        onSave(
                            QuestionBankItem(
                                id = initialItem?.id ?: 0L,
                                department = initialItem?.department ?: defaultDepartment,
                                subject = subject.trim().ifBlank { defaultSubject },
                                question = trimmedQ,
                                marksLabel = marksLabel,
                                difficulty = difficulty,
                                answerMarkdown = answer.trim(),
                                isMastered = initialItem?.isMastered ?: false,
                                createdAt = initialItem?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                enabled = question.isNotBlank(),
                modifier = Modifier.testTag("bank_dialog_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
