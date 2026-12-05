package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.TtsLanguage
import com.example.core.TtsPlaybackState
import com.example.domain.model.AcademicSubject
import com.example.presentation.ActiveDoubtSession
import java.util.concurrent.TimeUnit

/**
 * Floating Read-Aloud Audio Revision bar (real Android TextToSpeech in English & Telugu).
 */
@Composable
fun FloatingTtsAudioBar(
    ttsState: TtsPlaybackState,
    onTogglePlayStop: () -> Unit,
    onSwitchLanguage: (TtsLanguage) -> Unit,
    onCycleSpeed: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = ttsState.activeTitle != null,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("floating_tts_bar")
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Read aloud active",
                        tint = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ttsState.activeTitle.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val statusText = if (ttsState.isSpeaking) {
                            "Speaking ${ttsState.language.label} • Part ${ttsState.currentChunk}/${ttsState.totalChunks.coerceAtLeast(1)}"
                        } else {
                            "Paused • Tap play to resume ${ttsState.language.label}"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                    Surface(
                        onClick = onCycleSpeed,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${ttsState.speechRate}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        onClick = {
                            val next = if (ttsState.language == TtsLanguage.ENGLISH) TtsLanguage.TELUGU else TtsLanguage.ENGLISH
                            onSwitchLanguage(next)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = if (ttsState.language == TtsLanguage.ENGLISH) "EN" else "తె",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = onTogglePlayStop,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (ttsState.isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (ttsState.isSpeaking) "Stop audio" else "Play audio",
                            tint = MaterialTheme.colorScheme.inverseOnSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close audio player",
                            tint = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
                        )
                    }
                }
                if (!ttsState.statusNotice.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = ttsState.statusNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    )
                }
            }
        }
    }
}

/**
 * Exam Countdown & LMR Mastery Card synced to Firestore /users/{uid}.
 */
@Composable
fun ExamCountdownCard(
    examTitle: String?,
    examDateMillis: Long?,
    masteredCount: Int,
    totalStarCount: Int,
    onEditCountdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = System.currentTimeMillis()
    val daysRemaining = if (examDateMillis != null && examDateMillis > now) {
        TimeUnit.MILLISECONDS.toDays(examDateMillis - now).coerceAtLeast(1L)
    } else if (examDateMillis != null && examDateMillis > 0L) {
        0L
    } else {
        null
    }
    val masteryRatio = if (totalStarCount > 0) (masteredCount.toFloat() / totalStarCount).coerceIn(0f, 1f) else 0f

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        if (daysRemaining != null) {
                            Text(
                                text = "${daysRemaining}d",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = examTitle?.takeIf { it.isNotBlank() } ?: "Set Your Next Semester Exam Date",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                daysRemaining == null -> "Tap calendar to track exam countdown & LMR readiness"
                                daysRemaining == 0L -> "Exam Day is here — focus on 5★ Star Qs!"
                                else -> "$daysRemaining days remaining • Keep drilling 5★ Star Qs"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                IconButton(
                    onClick = onEditCountdown,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_exam_countdown_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditCalendar,
                        contentDescription = "Edit exam countdown",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "LMR Star Qs Mastery",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$masteredCount / $totalStarCount mastered (${(masteryRatio * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { masteryRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                )
            }
        }
    }
}

@Composable
fun ExamCountdownEditorDialog(
    currentTitle: String?,
    currentDateMillis: Long?,
    onSave: (String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultDays = remember(currentDateMillis) {
        val now = System.currentTimeMillis()
        if (currentDateMillis != null && currentDateMillis > now) {
            TimeUnit.MILLISECONDS.toDays(currentDateMillis - now).coerceIn(1L, 365L).toInt()
        } else 14
    }
    var title by remember { mutableStateOf(currentTitle?.ifBlank { null } ?: "AU Semester Regular Exams") }
    var daysText by remember { mutableStateOf(defaultDays.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Exam Countdown", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("Exam Name (e.g., AU Sem 3 Exams)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { raw -> daysText = raw.filter { it.isDigit() }.take(3) },
                    label = { Text("Days Until Exam") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7, 14, 30, 45, 60).forEach { preset ->
                        FilterChip(
                            selected = daysText.toIntOrNull() == preset,
                            onClick = { daysText = preset.toString() },
                            label = { Text("${preset}d") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = (daysText.toIntOrNull() ?: 14).coerceIn(1, 365)
                    val targetMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days.toLong())
                    onSave(title, targetMillis)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_countdown_button")
            ) {
                Text("Save Countdown")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Multi-turn streaming "Ask AI" Doubt Solver sheet anchored to any Star Q, Paper question, or Note.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskAiDoubtBottomSheet(
    session: ActiveDoubtSession,
    onSendPrompt: (String, String) -> Unit,
    onSpeakReply: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    var langPref by remember { mutableStateOf("English + Telugu (Bilingual)") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Ask AI Doubt Solver", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${session.subjectName} • R${session.regulation} • Sem ${session.semester}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Ask AI")
                }
            }

            // Anchored question context chip
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Topic: ${session.anchorQuestion}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Language mode row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("English + Telugu (Bilingual)", "English Only", "Simple Telugu (తెలుగు)").forEach { opt ->
                    FilterChip(
                        selected = langPref == opt,
                        onClick = { langPref = opt },
                        label = { Text(opt) }
                    )
                }
            }

            // Quick SIA exam follow-up chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickPrompts = listOf(
                    "Explain simply with Telugu",
                    "Give 5-mark bullet points",
                    "Write 10-mark structured essay",
                    "Give a real exam example"
                )
                quickPrompts.forEach { qp ->
                    AssistChip(
                        onClick = { onSendPrompt(qp, langPref) },
                        enabled = !session.isLoading,
                        label = { Text(qp) }
                    )
                }
            }

            // Chat transcript
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (session.messages.isEmpty() && !session.isLoading) {
                    item {
                        Text(
                            text = "Tap any quick chip above or ask your exact exam doubt below. Powered live by Firebase AI Logic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                items(session.messages) { msg ->
                    Surface(
                        color = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = if (!msg.isUser) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (msg.isUser) "You" else "AI Exam Mentor",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                                )
                                if (!msg.isUser) {
                                    TextButton(onClick = { onSpeakReply("Ask AI Answer", msg.text) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Listen", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (session.isLoading) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("Generating live answer…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (!session.streamingReply.isNullOrBlank()) {
                                    Text(text = session.streamingReply, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                if (!session.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = session.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Input bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask any doubt about this question…") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ask_ai_doubt_input"),
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp)
                )
                Surface(
                    onClick = {
                        if (inputText.isNotBlank() && !session.isLoading) {
                            val toSend = inputText
                            inputText = ""
                            onSendPrompt(toSend, langPref)
                        }
                    },
                    enabled = inputText.isNotBlank() && !session.isLoading,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("ask_ai_doubt_send")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send doubt to AI",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * Real Student-Contributed Peer Note Composer synced to Firestore /community_notes.
 */
@Composable
fun ContributeCommunityNoteDialog(
    subject: AcademicSubject,
    onPublish: (unitNumber: Int, title: String, englishContent: String, teluguContent: String, examTip: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedUnit by remember { mutableIntStateOf(1) }
    var title by remember { mutableStateOf("") }
    var englishContent by remember { mutableStateOf("") }
    var teluguContent by remember { mutableStateOf("") }
    var examTip by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Contribute Real Peer Note", fontWeight = FontWeight.Bold)
                Text(
                    text = "${subject.title} • Sem ${subject.semester} • R${subject.regulation}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Unit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..5).forEach { unit ->
                        FilterChip(
                            selected = selectedUnit == unit,
                            onClick = { selectedUnit = unit },
                            label = { Text("Unit $unit") }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(200); validationError = null },
                    label = { Text("Note / Topic Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = englishContent,
                    onValueChange = { englishContent = it.take(12000); validationError = null },
                    label = { Text("English Exam Notes / Key Points *") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = teluguContent,
                    onValueChange = { teluguContent = it.take(12000) },
                    label = { Text("Telugu Explanation (Optional)") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = examTip,
                    onValueChange = { examTip = it.take(1000) },
                    label = { Text("Exam Tip / Formula / Repeated Year (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        title.trim().length < 2 -> validationError = "Please enter a clear topic title."
                        englishContent.trim().length < 10 -> validationError = "Write at least 10 characters of real study notes."
                        else -> {
                            onPublish(selectedUnit, title.trim(), englishContent.trim(), teluguContent.trim(), examTip.trim())
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("publish_peer_note_button")
            ) {
                Text("Publish to Peers")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
