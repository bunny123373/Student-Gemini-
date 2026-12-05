package com.example.ui.papers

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AuAcademicCatalog
import com.example.data.firebase.AiTutorService
import com.example.data.firebase.SolvedPaperQa
import com.example.domain.model.BookmarkDoc
import com.example.domain.model.QuestionPaperDoc
import com.example.domain.model.RegulationYear
import com.example.domain.model.SolvedPaperDoc
import com.example.domain.model.UserProfileDoc
import com.example.presentation.PaperSolveUiState

@Composable
fun QuestionPapersScreen(
    profile: UserProfileDoc,
    bookmarks: List<BookmarkDoc>,
    solvedPapers: List<SolvedPaperDoc>,
    paperSolveState: PaperSolveUiState,
    isPaperDownloaded: (String) -> Boolean,
    onSelectRegulation: (String) -> Unit,
    onViewPaperPdf: (QuestionPaperDoc) -> Unit,
    onDownloadPaperPdf: (QuestionPaperDoc) -> Unit,
    onSolvePaperWithAi: (QuestionPaperDoc, onSolved: (List<SolvedPaperQa>) -> Unit) -> Unit,
    onExportSolvedPaperPdf: (QuestionPaperDoc, List<SolvedPaperQa>) -> Unit,
    onSpeak: (title: String, english: String, telugu: String) -> Unit,
    onAskAi: (subjectId: String, subjectName: String, regulation: String, semester: Int, question: String) -> Unit,
    onToggleBookmark: (QuestionPaperDoc) -> Unit
) {
    var selectedCourseId by remember(profile.selectedCourseId) { mutableStateOf<String?>(profile.selectedCourseId) }
    var selectedSemester by remember { mutableIntStateOf(0) } // 0 = All
    var selectedExamYear by remember { mutableStateOf<Int?>(null) }

    var viewerPaper by remember { mutableStateOf<QuestionPaperDoc?>(null) }
    var viewerSolutions by remember { mutableStateOf<List<SolvedPaperQa>>(emptyList()) }

    val solvedByPaperId = remember(solvedPapers) {
        solvedPapers.associateBy { it.paperId }
    }

    val papers = remember(profile.selectedRegulation, selectedCourseId, selectedSemester, selectedExamYear) {
        AuAcademicCatalog.getQuestionPapers(
            regulation = profile.selectedRegulation,
            courseId = selectedCourseId,
            semester = if (selectedSemester == 0) null else selectedSemester,
            examYear = selectedExamYear
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Previous & AI-Solved Papers",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${profile.selectedUniversity} • Regulation R${profile.selectedRegulation} • Solve any PYQ paper live with Gemini & export PDF",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Regulation Isolation Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RegulationYear.entries.forEach { reg ->
                    FilterChip(
                        selected = profile.selectedRegulation == reg.code,
                        onClick = {
                            selectedExamYear = null
                            onSelectRegulation(reg.code)
                        },
                        label = { Text("R${reg.code}") },
                        modifier = Modifier.testTag("papers_reg_${reg.code}")
                    )
                }
            }
        }

        // Course Filter Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCourseId == null,
                    onClick = { selectedCourseId = null },
                    label = { Text("All Courses") }
                )
                AuAcademicCatalog.courses.forEach { course ->
                    FilterChip(
                        selected = selectedCourseId == course.id,
                        onClick = { selectedCourseId = course.id },
                        label = { Text(course.shortCode) }
                    )
                }
            }
        }

        // Semester & Exam Year Filter Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedSemester == 0,
                        onClick = { selectedSemester = 0 },
                        label = { Text("All Sems") }
                    )
                    (1..6).forEach { sem ->
                        FilterChip(
                            selected = selectedSemester == sem,
                            onClick = { selectedSemester = sem },
                            label = { Text("Sem $sem") }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedExamYear == null,
                        onClick = { selectedExamYear = null },
                        label = { Text("All Years") }
                    )
                    listOf(2026, 2025, 2024, 2023).forEach { yr ->
                        FilterChip(
                            selected = selectedExamYear == yr,
                            onClick = { selectedExamYear = if (selectedExamYear == yr) null else yr },
                            label = { Text("$yr Exam") }
                        )
                    }
                }
            }
        }

        if (papers.isEmpty()) {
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
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(34.dp))
                        Text("No question papers match this exact year filter", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Note: Regulation R${profile.selectedRegulation} only lists papers from ${profile.selectedRegulation} onwards so regulations are never mixed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(papers, key = { it.id }) { paper ->
                val isSavedOffline = isPaperDownloaded(paper.id)
                val isBookmarked = bookmarks.any { it.itemType == "PAPER" && it.itemId == paper.id }
                val cloudSolved = solvedByPaperId[paper.id]
                val isSolvingThis = paperSolveState is PaperSolveUiState.Solving && paperSolveState.paperId == paper.id
                val errorForThis = (paperSolveState as? PaperSolveUiState.Error)?.takeIf { it.paperId == paper.id }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paper_card_${paper.id}")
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
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${paper.sessionLabel} ${paper.examYear} • Sem ${paper.semester}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (cloudSolved != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "AI Solved",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else if (isSavedOffline) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DownloadDone,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Offline",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(onClick = { onToggleBookmark(paper) }) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Bookmark paper",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = paper.subjectName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${paper.courseName} • Paper Code: ${paper.paperCode} • ${paper.maxMarks} Marks • ${paper.durationMinutes / 60} Hours",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onViewPaperPdf(paper) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("view_paper_${paper.id}")
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("View PDF")
                            }
                            OutlinedButton(
                                onClick = { onDownloadPaperPdf(paper) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_paper_${paper.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSavedOffline) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(if (isSavedOffline) "Saved" else "Download")
                            }
                        }

                        // SIA Live AI-Solved Paper CTA
                        FilledTonalButton(
                            onClick = {
                                if (cloudSolved != null) {
                                    val parsed = AiTutorService.deserializeSolvedPaper(cloudSolved.solutionsJson)
                                    if (parsed.isNotEmpty()) {
                                        viewerPaper = paper
                                        viewerSolutions = parsed
                                        return@FilledTonalButton
                                    }
                                }
                                onSolvePaperWithAi(paper) { freshSolutions ->
                                    viewerPaper = paper
                                    viewerSolutions = freshSolutions
                                }
                            },
                            enabled = paperSolveState !is PaperSolveUiState.Solving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("solve_paper_ai_${paper.id}")
                        ) {
                            if (isSolvingThis) {
                                CircularProgressIndicator(modifier = Modifier.size(17.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Solving Full Paper via Gemini…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (cloudSolved != null) {
                                        "View AI-Solved Answers (Saved in Cloud)"
                                    } else {
                                        "Solve Paper with Live AI (EN + తెలుగు)"
                                    }
                                )
                            }
                        }

                        if (errorForThis != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = errorForThis.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            onSolvePaperWithAi(paper) { fresh ->
                                                viewerPaper = paper
                                                viewerSolutions = fresh
                                            }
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

        item { Spacer(Modifier.height(76.dp)) }
    }

    val openPaper = viewerPaper
    if (openPaper != null && viewerSolutions.isNotEmpty()) {
        SolvedPaperViewerDialog(
            paper = openPaper,
            solutions = viewerSolutions,
            isResolving = paperSolveState is PaperSolveUiState.Solving,
            onExportSolvedPdf = { onExportSolvedPaperPdf(openPaper, viewerSolutions) },
            onResolveAgain = {
                onSolvePaperWithAi(openPaper) { refreshed ->
                    viewerSolutions = refreshed
                }
            },
            onSpeak = onSpeak,
            onAskAi = { q ->
                onAskAi(openPaper.subjectId, openPaper.subjectName, openPaper.regulation, openPaper.semester, q)
            },
            onDismiss = { viewerPaper = null }
        )
    }
}
