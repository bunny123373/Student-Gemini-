package com.example.ui.courses

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AuAcademicCatalog
import com.example.domain.model.AcademicSubject
import com.example.domain.model.BookmarkDoc
import com.example.domain.model.ChapterNote
import com.example.domain.model.CommunityNoteDoc
import com.example.domain.model.ExamQaItem
import com.example.domain.model.StudyLanguageMode
import com.example.domain.model.StudentNoteDoc
import com.example.presentation.AiNoteGenState
import com.example.presentation.AiTutorUiState
import com.example.ui.components.LanguageModeToggle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subject: AcademicSubject,
    currentUserId: String,
    universityName: String,
    languageMode: StudyLanguageMode,
    completedTopicIds: List<String>,
    bookmarks: List<BookmarkDoc>,
    savedAiNotes: List<StudentNoteDoc>,
    communityNotes: List<CommunityNoteDoc>,
    tutorState: AiTutorUiState,
    noteGenState: AiNoteGenState,
    onLanguageChange: (StudyLanguageMode) -> Unit,
    onToggleTopicCompleted: (String) -> Unit,
    onToggleBookmark: (itemType: String, itemId: String, title: String, subtitle: String) -> Unit,
    onShareText: (title: String, body: String) -> Unit,
    onDownloadSyllabusPdf: (openImmediately: Boolean) -> Unit,
    onAskAiTutor: (question: String, languagePref: String) -> Unit,
    onGenerateAiNote: (topic: String) -> Unit,
    onSaveGeneratedNote: (title: String, en: String, te: String, shortA: String, longA: String) -> Unit,
    onDeleteSavedNote: (String) -> Unit,
    onPublishCommunityNote: (unitNumber: Int, title: String, englishContent: String, teluguContent: String, examTip: String) -> Unit,
    onDeleteCommunityNote: (String) -> Unit,
    onSpeak: (title: String, english: String, telugu: String) -> Unit,
    onAskContextualAi: (question: String) -> Unit,
    onRecordOpened: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(subject.id) {
        onRecordOpened()
    }

    val courseName = remember(subject.courseId) {
        AuAcademicCatalog.getCourseById(subject.courseId).name
    }
    var selectedTab by remember(subject.id) { mutableIntStateOf(0) }
    val tabs = listOf("Notes", "Q&A & Defs", "Peer Notes", "Syllabus PDF", "AI Tutor")

    val subjectBookmarked = bookmarks.any { it.itemType == "MATERIAL" && it.itemId == subject.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = subject.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${subject.code} • Sem ${subject.semester} • R${subject.regulation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subject_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onToggleBookmark(
                                "MATERIAL",
                                subject.id,
                                subject.title,
                                "$courseName • Sem ${subject.semester} • R${subject.regulation}"
                            )
                        },
                        modifier = Modifier.testTag("subject_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (subjectBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark subject",
                            tint = if (subjectBookmarked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("${subject.title} (${subject.code} • R${subject.regulation})")
                                appendLine(subject.overview)
                                subject.chapters.forEach { ch ->
                                    appendLine("\nUnit ${ch.unitNumber}: ${ch.title}")
                                    appendLine(ch.englishExplanation)
                                    appendLine("తెలుగు: ${ch.teluguExplanation}")
                                }
                            }
                            onShareText(subject.title, summary)
                        },
                        modifier = Modifier.testTag("subject_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share subject notes")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("subject_tab_$idx")
                    )
                }
            }

            if (selectedTab == 0 || selectedTab == 1 || selectedTab == 2) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    LanguageModeToggle(
                        selectedMode = languageMode,
                        onSelect = onLanguageChange
                    )
                }
            }

            when (selectedTab) {
                0 -> SubjectNotesTab(
                    subject = subject,
                    courseName = courseName,
                    languageMode = languageMode,
                    completedTopicIds = completedTopicIds,
                    bookmarks = bookmarks,
                    savedAiNotes = savedAiNotes.filter { it.subjectId == subject.id },
                    noteGenState = noteGenState,
                    onToggleTopicCompleted = onToggleTopicCompleted,
                    onToggleBookmark = onToggleBookmark,
                    onShareText = onShareText,
                    onGenerateAiNote = onGenerateAiNote,
                    onSaveGeneratedNote = onSaveGeneratedNote,
                    onDeleteSavedNote = onDeleteSavedNote,
                    onSpeak = onSpeak,
                    onAskContextualAi = onAskContextualAi
                )
                1 -> SubjectQaTab(
                    subject = subject,
                    languageMode = languageMode,
                    onShareText = onShareText,
                    onSpeak = onSpeak,
                    onAskContextualAi = onAskContextualAi
                )
                2 -> SubjectPeerNotesTab(
                    subject = subject,
                    currentUserId = currentUserId,
                    languageMode = languageMode,
                    communityNotes = communityNotes,
                    onPublishNote = onPublishCommunityNote,
                    onDeleteNote = onDeleteCommunityNote,
                    onSpeak = onSpeak,
                    onAskAi = onAskContextualAi
                )
                3 -> SubjectSyllabusTab(
                    subject = subject,
                    courseName = courseName,
                    universityName = universityName,
                    onDownloadSyllabusPdf = onDownloadSyllabusPdf
                )
                4 -> SubjectAiTutorTab(
                    subject = subject,
                    universityName = universityName,
                    languageMode = languageMode,
                    tutorState = tutorState,
                    onAskAiTutor = onAskAiTutor,
                    onShareText = onShareText
                )
            }
        }
    }
}

@Composable
private fun SubjectNotesTab(
    subject: AcademicSubject,
    courseName: String,
    languageMode: StudyLanguageMode,
    completedTopicIds: List<String>,
    bookmarks: List<BookmarkDoc>,
    savedAiNotes: List<StudentNoteDoc>,
    noteGenState: AiNoteGenState,
    onToggleTopicCompleted: (String) -> Unit,
    onToggleBookmark: (itemType: String, itemId: String, title: String, subtitle: String) -> Unit,
    onShareText: (title: String, body: String) -> Unit,
    onGenerateAiNote: (topic: String) -> Unit,
    onSaveGeneratedNote: (title: String, en: String, te: String, shortA: String, longA: String) -> Unit,
    onDeleteSavedNote: (String) -> Unit,
    onSpeak: (title: String, english: String, telugu: String) -> Unit,
    onAskContextualAi: (question: String) -> Unit
) {
    var aiTopicInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(subject.chapters, key = { it.id }) { chapter ->
            val isCompleted = chapter.id in completedTopicIds
            val isBookmarked = bookmarks.any { it.itemType == "NOTE" && it.itemId == chapter.id }
            ChapterNoteCard(
                chapter = chapter,
                languageMode = languageMode,
                isCompleted = isCompleted,
                isBookmarked = isBookmarked,
                onToggleCompleted = { onToggleTopicCompleted(chapter.id) },
                onToggleBookmark = {
                    onToggleBookmark(
                        "NOTE",
                        chapter.id,
                        "Unit ${chapter.unitNumber}: ${chapter.title}",
                        "${subject.title} • $courseName • R${subject.regulation}"
                    )
                },
                onShare = {
                    onShareText(
                        "${subject.title} — Unit ${chapter.unitNumber}: ${chapter.title}",
                        "English:\n${chapter.englishExplanation}\n\nతెలుగు:\n${chapter.teluguExplanation}\n\nExam Guide:\n${chapter.examPrepGuide}"
                    )
                },
                onSpeak = {
                    onSpeak(
                        "Unit ${chapter.unitNumber} • ${chapter.title}",
                        "${chapter.title}. ${chapter.englishExplanation}",
                        chapter.teluguExplanation
                    )
                },
                onAskAi = {
                    onAskContextualAi("Unit ${chapter.unitNumber}: ${chapter.title}")
                }
            )
        }

        // On-Demand Bilingual AI Study Notes Generator
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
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
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Generate Extra Bilingual AI Notes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Need notes on any specific sub-topic in ${subject.title}? Generate English + తెలుగు explanations plus 5M & 10M answers and save them to your cloud account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = aiTopicInput,
                        onValueChange = { aiTopicInput = it },
                        label = { Text("Enter chapter or topic") },
                        placeholder = { Text("e.g., Unit 4 or any specific concept") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_note_topic_input")
                    )
                    Button(
                        onClick = { onGenerateAiNote(aiTopicInput) },
                        enabled = aiTopicInput.isNotBlank() && noteGenState !is AiNoteGenState.Generating,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_ai_note_button")
                    ) {
                        if (noteGenState is AiNoteGenState.Generating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.size(8.dp))
                            Text("Generating Bilingual Notes…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Generate English + తెలుగు Note")
                        }
                    }

                    when (noteGenState) {
                        is AiNoteGenState.Error -> {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = noteGenState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        is AiNoteGenState.Ready -> {
                            val generated = noteGenState.note
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(generated.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("English Explanation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(generated.englishExplanation, style = MaterialTheme.typography.bodySmall)
                                    if (generated.teluguExplanation.isNotBlank()) {
                                        Text("తెలుగు వివరణ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        Text(generated.teluguExplanation, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (generated.shortAnswer.isNotBlank()) {
                                        Text("5M Short Answer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                                        Text(generated.shortAnswer, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (generated.longAnswer.isNotBlank()) {
                                        Text("10M Long Answer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(generated.longAnswer, style = MaterialTheme.typography.bodySmall)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            onSaveGeneratedNote(
                                                generated.title,
                                                generated.englishExplanation,
                                                generated.teluguExplanation,
                                                generated.shortAnswer,
                                                generated.longAnswer
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("save_generated_ai_note_button")
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("Save to My Cloud Notes")
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Student's Saved Cloud AI Notes for this Subject
        if (savedAiNotes.isNotEmpty()) {
            item {
                Text(
                    text = "My Saved Cloud Notes (${savedAiNotes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(savedAiNotes, key = { it.docId }) { note ->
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteSavedNote(note.docId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note")
                            }
                        }
                        if (languageMode != StudyLanguageMode.TELUGU) {
                            Text(note.englishExplanation, style = MaterialTheme.typography.bodySmall)
                        }
                        if (languageMode != StudyLanguageMode.ENGLISH && note.teluguExplanation.isNotBlank()) {
                            Text(
                                text = note.teluguExplanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSpeak(note.title, note.englishExplanation, note.teluguExplanation) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Listen")
                            }
                            FilledTonalButton(
                                onClick = { onAskContextualAi(note.title) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ask AI")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun ChapterNoteCard(
    chapter: ChapterNote,
    languageMode: StudyLanguageMode,
    isCompleted: Boolean,
    isBookmarked: Boolean,
    onToggleCompleted: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onSpeak: () -> Unit,
    onAskAi: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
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
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Unit ${chapter.unitNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Row {
                    IconButton(onClick = onToggleCompleted) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Mark topic complete",
                            tint = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark unit",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share chapter")
                    }
                }
            }

            Text(
                text = chapter.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (languageMode == StudyLanguageMode.ENGLISH || languageMode == StudyLanguageMode.BOTH) {
                Text(
                    text = "English Explanation",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = chapter.englishExplanation,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (languageMode == StudyLanguageMode.TELUGU || languageMode == StudyLanguageMode.BOTH) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "తెలుగు వివరణ (Telugu Explanation)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = chapter.teluguExplanation,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Exam Prep Guide Callout
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Exam Preparation Guide",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = chapter.examPrepGuide,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSpeak,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Listen")
                }
                FilledTonalButton(
                    onClick = onAskAi,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask AI")
                }
            }
        }
    }
}

@Composable
private fun SubjectQaTab(
    subject: AcademicSubject,
    languageMode: StudyLanguageMode,
    onShareText: (title: String, body: String) -> Unit,
    onSpeak: (title: String, english: String, telugu: String) -> Unit,
    onAskContextualAi: (question: String) -> Unit
) {
    val allShort = remember(subject) { subject.chapters.flatMap { it.shortAnswers } }
    val allLong = remember(subject) { subject.chapters.flatMap { it.longAnswers } }
    val allDefs = remember(subject) { subject.chapters.flatMap { it.definitions } }
    val allImportant = remember(subject) { subject.chapters.flatMap { it.importantQuestions } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Short Answers (5 Marks)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(allShort, key = { it.id }) { qa ->
            QaCard(
                qa = qa,
                languageMode = languageMode,
                onShareText = onShareText,
                onSpeak = { onSpeak("5M Answer • ${subject.title}", "${qa.question}. ${qa.answerEnglish}", qa.answerTelugu) },
                onAskAi = { onAskContextualAi(qa.question) }
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Long Essay Answers (10 Marks)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(allLong, key = { it.id }) { qa ->
            QaCard(
                qa = qa,
                languageMode = languageMode,
                onShareText = onShareText,
                onSpeak = { onSpeak("10M Essay • ${subject.title}", "${qa.question}. ${qa.answerEnglish}", qa.answerTelugu) },
                onAskAi = { onAskContextualAi(qa.question) }
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Important Definitions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(allDefs, key = { it.term }) { def ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(def.term, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    if (languageMode != StudyLanguageMode.TELUGU) {
                        Text(def.englishMeaning, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (languageMode != StudyLanguageMode.ENGLISH) {
                        Text(def.teluguMeaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Repeated Important Questions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allImportant.forEachIndexed { idx, q ->
                        Text("${idx + 1}. $q", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QaCard(
    qa: ExamQaItem,
    languageMode: StudyLanguageMode,
    onShareText: (title: String, body: String) -> Unit,
    onSpeak: () -> Unit,
    onAskAi: () -> Unit
) {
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (qa.marks >= 10) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${qa.marks} Marks • ${qa.repeatedYears}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(
                    onClick = {
                        onShareText(qa.question, "English:\n${qa.answerEnglish}\n\nతెలుగు:\n${qa.answerTelugu}")
                    }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Q&A", modifier = Modifier.size(18.dp))
                }
            }
            Text(qa.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (languageMode != StudyLanguageMode.TELUGU) {
                Text(qa.answerEnglish, style = MaterialTheme.typography.bodyMedium)
            }
            if (languageMode != StudyLanguageMode.ENGLISH) {
                HorizontalDivider()
                Text(
                    text = qa.answerTelugu,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSpeak,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Listen")
                }
                FilledTonalButton(
                    onClick = onAskAi,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask AI")
                }
            }
        }
    }
}

@Composable
private fun SubjectSyllabusTab(
    subject: AcademicSubject,
    courseName: String,
    universityName: String,
    onDownloadSyllabusPdf: (openImmediately: Boolean) -> Unit
) {
    val syl = subject.syllabus
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$universityName — Official Syllabus",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$courseName • Year ${subject.yearNumber} Sem ${subject.semester} • Paper ${syl.paperCode} • Regulation R${syl.regulation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Credits: ${syl.credits}  |  Internal: ${syl.internalMarks}M  |  External: ${syl.externalMarks}M",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onDownloadSyllabusPdf(true) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("view_syllabus_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("View PDF")
                        }
                        OutlinedButton(
                            onClick = { onDownloadSyllabusPdf(false) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_syllabus_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Save Offline")
                        }
                    }
                }
            }
        }

        items(syl.units, key = { it.unitNumber }) { unit ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Unit ${unit.unitNumber}: ${unit.title} (${unit.hours} Hrs)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    unit.topics.forEach { topic ->
                        Text("• $topic", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Prescribed Textbooks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    syl.textbooks.forEachIndexed { idx, b -> Text("${idx + 1}. $b", style = MaterialTheme.typography.bodySmall) }
                    Spacer(Modifier.height(6.dp))
                    Text("Reference Books", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    syl.referenceBooks.forEachIndexed { idx, b -> Text("${idx + 1}. $b", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@Composable
private fun SubjectAiTutorTab(
    subject: AcademicSubject,
    universityName: String,
    languageMode: StudyLanguageMode,
    tutorState: AiTutorUiState,
    onAskAiTutor: (question: String, languagePref: String) -> Unit,
    onShareText: (title: String, body: String) -> Unit
) {
    var questionText by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Explain Unit 1 simply in Telugu & English",
        "Give top 5 repeated exam questions for ${subject.title}",
        "Write a 10-mark exam answer format for Unit 2"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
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
                        Text(
                            text = "Optional Bilingual AI Study Helper",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Ask any doubt for ${subject.title} ($universityName • R${subject.regulation}). Get instant English & తెలుగు exam explanations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    quickPrompts.forEach { preset ->
                        AssistChip(
                            onClick = {
                                questionText = preset
                                onAskAiTutor(preset, languageMode.label)
                            },
                            label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }

                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        label = { Text("Ask your exam doubt") },
                        placeholder = { Text("Type in English or Telugu…") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_tutor_input")
                    )

                    Button(
                        onClick = { onAskAiTutor(questionText, languageMode.label) },
                        enabled = questionText.isNotBlank() && tutorState !is AiTutorUiState.Loading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_tutor_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Ask AI Tutor (${languageMode.label})")
                    }
                }
            }
        }

        item {
            when (tutorState) {
                AiTutorUiState.Idle -> Unit
                AiTutorUiState.Loading -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("Preparing bilingual exam explanation…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiTutorUiState.Streaming -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("AI Tutor (Streaming…)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(tutorState.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiTutorUiState.Success -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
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
                                Text("AI Tutor Explanation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                IconButton(onClick = { onShareText("AI Tutor: ${subject.title}", tutorState.text) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share AI answer")
                                }
                            }
                            Text(tutorState.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiTutorUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(tutorState.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onAskAiTutor(questionText, languageMode.label) }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}
