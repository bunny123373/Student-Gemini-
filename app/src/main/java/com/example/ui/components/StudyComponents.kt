package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.catalog.AuAcademicCatalog
import com.example.domain.model.GlobalSearchResult
import com.example.domain.model.RegulationYear
import com.example.domain.model.StudyLanguageMode
import com.example.presentation.ActivePdfState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageModeToggle(
    selectedMode: StudyLanguageMode,
    onSelect: (StudyLanguageMode) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("language_mode_toggle")
    ) {
        StudyLanguageMode.entries.forEachIndexed { idx, mode ->
            SegmentedButton(
                selected = selectedMode == mode,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = StudyLanguageMode.entries.size),
                label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
        }
    }
}

@Composable
fun RegulationBadge(
    regulation: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = "R$regulation Isolated",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AcademicSelectorBottomSheet(
    currentUniversity: String,
    currentCourseId: String,
    currentRegulation: String,
    currentSemester: Int,
    onDismiss: () -> Unit,
    onApply: (university: String, courseId: String, regulation: String, semester: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedUniversity by remember(currentUniversity) { mutableStateOf(currentUniversity) }
    var customUniversity by remember { mutableStateOf("") }
    var useCustomUniversity by remember {
        mutableStateOf(AuAcademicCatalog.universities.none { it.name.equals(currentUniversity, ignoreCase = true) })
    }
    var selectedCourseId by remember(currentCourseId) { mutableStateOf(currentCourseId) }
    var selectedRegulation by remember(currentRegulation) { mutableStateOf(currentRegulation) }
    var selectedSemester by remember(currentSemester) { mutableIntStateOf(currentSemester) }

    LaunchedEffect(Unit) {
        if (useCustomUniversity) {
            customUniversity = currentUniversity
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Academic Profile & University",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Andhra University (AU) default • Select any university & isolated regulation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close selector")
                }
            }

            // 1. All-University Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Select University",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AuAcademicCatalog.universities.forEach { uni ->
                        val isSelected = !useCustomUniversity && selectedUniversity == uni.name
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                useCustomUniversity = false
                                selectedUniversity = uni.name
                            },
                            label = { Text(uni.name, maxLines = 1) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                    FilterChip(
                        selected = useCustomUniversity,
                        onClick = { useCustomUniversity = true },
                        label = { Text("Other / Custom University") },
                        leadingIcon = if (useCustomUniversity) {
                            { Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
                if (useCustomUniversity) {
                    OutlinedTextField(
                        value = customUniversity,
                        onValueChange = { customUniversity = it },
                        label = { Text("Enter University Name") },
                        placeholder = { Text("e.g., JNTU, Dr. B.R. Ambedkar University") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_university_input")
                    )
                }
            }

            // 2. Strictly Isolated Regulation Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "2. Syllabus Regulation (Strictly Isolated — Never Mixed)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RegulationYear.entries.forEach { reg ->
                        val isSelected = selectedRegulation == reg.code
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedRegulation = reg.code },
                            label = { Text("R${reg.code}") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("regulation_chip_${reg.code}")
                        )
                    }
                }
                Text(
                    text = RegulationYear.fromCode(selectedRegulation).summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // 3. Degree Course Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "3. Degree Course",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AuAcademicCatalog.courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourseId == course.id,
                            onClick = { selectedCourseId = course.id },
                            label = { Text(course.name) }
                        )
                    }
                }
            }

            // 4. Year & Semester Selector (Sem 1–6)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "4. Year & Semester",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..6).forEach { sem ->
                        val yr = ((sem - 1) / 2) + 1
                        FilterChip(
                            selected = selectedSemester == sem,
                            onClick = { selectedSemester = sem },
                            label = { Text("Y$yr • Sem $sem") }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val finalUni = if (useCustomUniversity && customUniversity.isNotBlank()) {
                        customUniversity.trim()
                    } else {
                        selectedUniversity
                    }
                    onApply(finalUni, selectedCourseId, selectedRegulation, selectedSemester)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("apply_academic_selection_button")
            ) {
                Text("Save Academic Profile", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchDialog(
    query: String,
    activeRegulation: String,
    courseFilterId: String?,
    semesterFilter: Int?,
    examYearFilter: Int?,
    results: List<GlobalSearchResult>,
    onQueryChange: (String) -> Unit,
    onRegulationChange: (String) -> Unit,
    onFiltersChange: (courseId: String?, semester: Int?, examYear: Int?) -> Unit,
    onResultClick: (GlobalSearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Global Search & Filters", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close search")
                        }
                    },
                    actions = {
                        if (query.isNotEmpty() || courseFilterId != null || semesterFilter != null || examYearFilter != null) {
                            TextButton(onClick = {
                                onQueryChange("")
                                onFiltersChange(null, null, null)
                            }) {
                                Text("Reset")
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search course, subject, chapter, topic, paper…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )

                // Regulation filter strip (strict isolation)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reg:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RegulationYear.entries.forEach { reg ->
                        FilterChip(
                            selected = activeRegulation == reg.code,
                            onClick = { onRegulationChange(reg.code) },
                            label = { Text("R${reg.code}") }
                        )
                    }
                }

                // Course & Semester & Exam Year filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = courseFilterId == null,
                        onClick = { onFiltersChange(null, semesterFilter, examYearFilter) },
                        label = { Text("All Courses") }
                    )
                    AuAcademicCatalog.courses.forEach { c ->
                        FilterChip(
                            selected = courseFilterId == c.id,
                            onClick = {
                                onFiltersChange(if (courseFilterId == c.id) null else c.id, semesterFilter, examYearFilter)
                            },
                            label = { Text(c.shortCode) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..6).forEach { sem ->
                        FilterChip(
                            selected = semesterFilter == sem,
                            onClick = {
                                onFiltersChange(courseFilterId, if (semesterFilter == sem) null else sem, examYearFilter)
                            },
                            label = { Text("Sem $sem") }
                        )
                    }
                    listOf(2026, 2025, 2024, 2023).forEach { yr ->
                        FilterChip(
                            selected = examYearFilter == yr,
                            onClick = {
                                onFiltersChange(courseFilterId, semesterFilter, if (examYearFilter == yr) null else yr)
                            },
                            label = { Text("Paper $yr") }
                        )
                    }
                }

                Text(
                    text = "${results.size} results in isolated Regulation R$activeRegulation",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (results.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("No matching study materials found", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Try adjusting the course, semester, exam year, or regulation filter.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(results, key = { "${it.type}_${it.id}" }) { item ->
                            val icon = when (item.type) {
                                "COURSE" -> Icons.Rounded.School
                                "PAPER" -> Icons.Rounded.PictureAsPdf
                                "CHAPTER", "TOPIC" -> Icons.Rounded.Description
                                else -> Icons.AutoMirrored.Rounded.MenuBook
                            }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onResultClick(item) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = item.type,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

/**
 * Built-in In-App PDF Viewer powered by Android's native PdfRenderer with page navigation,
 * zoom controls, offline status indicator, and Share PDF button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppPdfViewerDialog(
    pdfState: ActivePdfState,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    var pageIndex by remember(pdfState.file.absolutePath) { mutableIntStateOf(0) }
    var pageCount by remember(pdfState.file.absolutePath) { mutableIntStateOf(0) }
    var zoomScale by remember(pdfState.file.absolutePath) { mutableFloatStateOf(1f) }
    var renderedBitmap by remember(pdfState.file.absolutePath) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(pdfState.file.absolutePath) { mutableStateOf<String?>(null) }

    val rendererHolder = remember(pdfState.file.absolutePath) {
        try {
            val fd = ParcelFileDescriptor.open(pdfState.file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fd)
            Pair(fd, renderer)
        } catch (e: Exception) {
            loadError = e.localizedMessage ?: "Could not open PDF file."
            null
        }
    }

    DisposableEffect(rendererHolder) {
        pageCount = rendererHolder?.second?.pageCount ?: 0
        onDispose {
            try {
                rendererHolder?.second?.close()
                rendererHolder?.first?.close()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(rendererHolder, pageIndex) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        if (renderer.pageCount <= 0) return@LaunchedEffect
        val safeIdx = pageIndex.coerceIn(0, renderer.pageCount - 1)
        val bmp = withContext(Dispatchers.IO) {
            renderer.openPage(safeIdx).use { page ->
                val width = (page.width * 2).coerceAtMost(1400)
                val height = (page.height * 2).coerceAtMost(2000)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
        renderedBitmap = bmp
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = pdfState.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pdfState.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close PDF viewer")
                        }
                    },
                    actions = {
                        IconButton(onClick = onShare, modifier = Modifier.testTag("pdf_share_button")) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share PDF")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(tonalElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { zoomScale = (zoomScale - 0.2f).coerceAtLeast(0.8f) }
                            ) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                            }
                            Text("${(zoomScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                            IconButton(
                                onClick = { zoomScale = (zoomScale + 0.2f).coerceAtMost(2.2f) }
                            ) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (pageIndex > 0) pageIndex-- },
                                enabled = pageIndex > 0
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page")
                            }
                            Text(
                                text = "Page ${if (pageCount == 0) 0 else pageIndex + 1} / $pageCount",
                                style = MaterialTheme.typography.labelLarge
                            )
                            IconButton(
                                onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                                enabled = pageIndex < pageCount - 1
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page")
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(innerPadding)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    loadError != null -> {
                        Text(loadError!!, color = MaterialTheme.colorScheme.error)
                    }
                    renderedBitmap == null -> {
                        CircularProgressIndicator()
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState()),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Image(
                                bitmap = renderedBitmap!!.asImageBitmap(),
                                contentDescription = "PDF Page ${pageIndex + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.Gray.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}
