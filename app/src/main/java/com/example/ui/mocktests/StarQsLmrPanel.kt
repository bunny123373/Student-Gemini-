package com.example.ui.mocktests

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.domain.model.AcademicSubject
import com.example.domain.model.StarQuestionDoc
import com.example.domain.model.UserProfileDoc
import com.example.presentation.StarGenUiState
import com.example.ui.components.ExamCountdownCard

private data class LmrStarDisplayItem(
    val id: String,
    val cloudDocId: String?,
    val subjectId: String,
    val subjectName: String,
    val regulation: String,
    val semester: Int,
    val unitNumber: Int,
    val starRating: Int,
    val marks: Int,
    val question: String,
    val answerEnglish: String,
    val answerTelugu: String,
    val examTip: String,
    val sourceBadge: String
)

/**
 * SIA Exam Ready — Star Qs Last Minute Revision (LMR) Panel.
 * Combines live Firebase AI Logic Star Qs saved in Firestore with high-yield syllabus bank Q&As,
 * Exam Countdown, LMR mastery checklist, Read-Aloud TTS, and contextual Ask AI.
 */
@Composable
fun StarQsLmrPanel(
    profile: UserProfileDoc,
    subjects: List<AcademicSubject>,
    cloudStarQuestions: List<StarQuestionDoc>,
    starGenState: StarGenUiState,
    onEditCountdown: () -> Unit,
    onGenerateLiveStarQs: (subject: AcademicSubject, focusUnit: Int?) -> Unit,
    onClearStarGenError: () -> Unit,
    onToggleMastered: (questionId: String) -> Unit,
    onDeleteStarQuestion: (docId: String) -> Unit,
    onSpeak: (title: String, english: String, telugu: String) -> Unit,
    onAskAi: (subjectId: String, subjectName: String, regulation: String, semester: Int, question: String) -> Unit,
    headerContent: @Composable () -> Unit = {}
) {
    val defaultSubject = remember(subjects, profile.selectedSemester) {
        subjects.firstOrNull { it.semester == profile.selectedSemester } ?: subjects.firstOrNull()
    }
    var selectedSubjectId by remember(defaultSubject?.id) { mutableStateOf(defaultSubject?.id) }
    val activeSubject = subjects.firstOrNull { it.id == selectedSubjectId } ?: defaultSubject

    var selectedUnitFilter by remember { mutableStateOf<Int?>(null) } // null = All Units
    var selectedStarFilter by remember { mutableIntStateOf(0) } // 0 = All, 5, 4, 3
    var selectedMarksFilter by remember { mutableIntStateOf(0) } // 0 = All, 5, 10

    // Merge user's live AI cloud Star Qs (regulation-isolated) + active course catalog exam Q&As
    val allStarItems = remember(cloudStarQuestions, subjects, profile.selectedRegulation) {
        val cloudItems = cloudStarQuestions
            .filter { it.regulation == profile.selectedRegulation }
            .map { doc ->
                LmrStarDisplayItem(
                    id = "cloud_${doc.docId}",
                    cloudDocId = doc.docId,
                    subjectId = doc.subjectId,
                    subjectName = doc.subjectName,
                    regulation = doc.regulation,
                    semester = doc.semester,
                    unitNumber = doc.unitNumber,
                    starRating = doc.starRating.coerceIn(3, 5),
                    marks = doc.marks,
                    question = doc.question,
                    answerEnglish = doc.answerEnglish,
                    answerTelugu = doc.answerTelugu,
                    examTip = doc.examTip,
                    sourceBadge = "Live AI • Saved"
                )
            }

        val catalogItems = subjects.flatMap { sub ->
            sub.chapters.flatMap { ch ->
                val longs = ch.longAnswers.map { qa ->
                    LmrStarDisplayItem(
                        id = "cat_${qa.id}",
                        cloudDocId = null,
                        subjectId = sub.id,
                        subjectName = sub.title,
                        regulation = sub.regulation,
                        semester = sub.semester,
                        unitNumber = ch.unitNumber,
                        starRating = if (qa.repeatedYears.count { it == ',' } >= 1) 5 else 4,
                        marks = qa.marks,
                        question = qa.question,
                        answerEnglish = qa.answerEnglish,
                        answerTelugu = qa.answerTelugu,
                        examTip = "Repeated in ${qa.repeatedYears}. ${ch.examPrepGuide}",
                        sourceBadge = "R${sub.regulation} Syllabus"
                    )
                }
                val shorts = ch.shortAnswers.map { qa ->
                    LmrStarDisplayItem(
                        id = "cat_${qa.id}",
                        cloudDocId = null,
                        subjectId = sub.id,
                        subjectName = sub.title,
                        regulation = sub.regulation,
                        semester = sub.semester,
                        unitNumber = ch.unitNumber,
                        starRating = if (qa.repeatedYears.count { it == ',' } >= 1) 4 else 3,
                        marks = qa.marks,
                        question = qa.question,
                        answerEnglish = qa.answerEnglish,
                        answerTelugu = qa.answerTelugu,
                        examTip = "Repeated in ${qa.repeatedYears}. Write concise bullet points with headings.",
                        sourceBadge = "R${sub.regulation} Syllabus"
                    )
                }
                longs + shorts
            }
        }
        cloudItems + catalogItems
    }

    val filteredItems = remember(allStarItems, selectedSubjectId, selectedUnitFilter, selectedStarFilter, selectedMarksFilter) {
        allStarItems.filter { item ->
            val subjectMatch = selectedSubjectId == null || item.subjectId == selectedSubjectId
            val unitMatch = selectedUnitFilter == null || item.unitNumber == selectedUnitFilter
            val starMatch = selectedStarFilter == 0 || item.starRating == selectedStarFilter
            val marksMatch = selectedMarksFilter == 0 || item.marks == selectedMarksFilter
            subjectMatch && unitMatch && starMatch && marksMatch
        }.sortedWith(compareByDescending<LmrStarDisplayItem> { it.cloudDocId != null }.thenByDescending { it.starRating })
    }

    val masteredInScope = remember(allStarItems, profile.masteredQuestionIds) {
        val validIds = allStarItems.map { it.id }.toSet()
        profile.masteredQuestionIds.count { it in validIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { headerContent() }

        // Exam Countdown & LMR Mastery Card
        item {
            ExamCountdownCard(
                examTitle = profile.nextExamTitle,
                examDateMillis = profile.nextExamDateMillis,
                masteredCount = masteredInScope,
                totalStarCount = allStarItems.size,
                onEditCountdown = onEditCountdown
            )
        }

        // Live Firebase AI Logic Star Qs Generator Card
        if (activeSubject != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Live AI Star Qs Generator (LMR)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Generates real 5★/4★ high-probability exam answers in EN + తెలుగు and saves to cloud",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Subject picker strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            subjects.forEach { sub ->
                                FilterChip(
                                    selected = selectedSubjectId == sub.id,
                                    onClick = {
                                        selectedSubjectId = sub.id
                                        onClearStarGenError()
                                    },
                                    label = { Text("S${sub.semester}: ${sub.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }

                        // Unit picker strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedUnitFilter == null,
                                onClick = { selectedUnitFilter = null },
                                label = { Text("All Units") }
                            )
                            (1..5).forEach { unit ->
                                FilterChip(
                                    selected = selectedUnitFilter == unit,
                                    onClick = { selectedUnitFilter = if (selectedUnitFilter == unit) null else unit },
                                    label = { Text("Unit $unit") }
                                )
                            }
                        }

                        Button(
                            onClick = { onGenerateLiveStarQs(activeSubject, selectedUnitFilter) },
                            enabled = starGenState !is StarGenUiState.Generating,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_star_qs_button")
                        ) {
                            if (starGenState is StarGenUiState.Generating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Generating Live Star Qs via Gemini…")
                            } else {
                                Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (selectedUnitFilter != null) {
                                        "Generate Live Unit $selectedUnitFilter Star Qs"
                                    } else {
                                        "Generate Live 5★ Star Qs for ${activeSubject.code}"
                                    }
                                )
                            }
                        }

                        if (starGenState is StarGenUiState.Error) {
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
                                        text = starGenState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onGenerateLiveStarQs(activeSubject, selectedUnitFilter) }) {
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

        // Priority Star Rating & Marks Filter Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to "All Priority",
                        5 to "5★ Must-Study",
                        4 to "4★ High-Yield",
                        3 to "3★ Important"
                    ).forEach { (rating, label) ->
                        FilterChip(
                            selected = selectedStarFilter == rating,
                            onClick = { selectedStarFilter = rating },
                            label = { Text(label) },
                            modifier = Modifier.testTag("star_filter_$rating")
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "All Marks", 10 to "10M Essay", 5 to "5M Short").forEach { (m, label) ->
                        FilterChip(
                            selected = selectedMarksFilter == m,
                            onClick = { selectedMarksFilter = m },
                            label = { Text(label) }
                        )
                    }
                    FilterChip(
                        selected = selectedSubjectId == null,
                        onClick = {
                            selectedSubjectId = if (selectedSubjectId == null) defaultSubject?.id else null
                        },
                        label = { Text("All Course Subjects") }
                    )
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(32.dp))
                        Text("No Star Qs match these filters yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Tap 'Generate Live 5★ Star Qs' above to create real exam-ready answers for this subject & unit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val isMastered = item.id in profile.masteredQuestionIds
                StarQuestionLmrCard(
                    item = item,
                    isMastered = isMastered,
                    onToggleMastered = { onToggleMastered(item.id) },
                    onSpeak = {
                        onSpeak(
                            "${item.marks}M Star Q • ${item.subjectName}",
                            "${item.question}. ${item.answerEnglish}",
                            item.answerTelugu
                        )
                    },
                    onAskAi = {
                        onAskAi(
                            item.subjectId,
                            item.subjectName,
                            item.regulation,
                            item.semester,
                            item.question
                        )
                    },
                    onDelete = item.cloudDocId?.let { docId -> { onDeleteStarQuestion(docId) } }
                )
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun StarQuestionLmrCard(
    item: LmrStarDisplayItem,
    isMastered: Boolean,
    onToggleMastered: () -> Unit,
    onSpeak: () -> Unit,
    onAskAi: () -> Unit,
    onDelete: (() -> Unit)?
) {
    var expanded by remember(item.id) { mutableStateOf(item.cloudDocId != null) }
    val starsText = "★".repeat(item.starRating.coerceIn(3, 5))

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isMastered) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isMastered) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("star_q_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = starsText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${item.marks}M • U${item.unitNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = item.sourceBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleMastered,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("master_star_q_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (isMastered) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isMastered) "Mastered" else "Mark as mastered",
                            tint = if (isMastered) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete AI Star Q",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.question,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.subjectName} • Sem ${item.semester}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse answer" else "Expand answer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    Text(
                        text = "Model Exam Answer (English)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = item.answerEnglish, style = MaterialTheme.typography.bodyMedium)

                    if (item.answerTelugu.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "తెలుగు వివరణ (Telugu LMR Revision)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(text = item.answerTelugu, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    if (item.examTip.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = item.examTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Action row: Listen (TTS) + Ask AI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSpeak,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Listen", style = MaterialTheme.typography.labelLarge)
                }
                FilledTonalButton(
                    onClick = onAskAi,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask AI", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
