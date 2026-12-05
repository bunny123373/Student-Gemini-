package com.example.features.home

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ToolCatalog
import com.example.domain.model.ToolCategory
import com.example.domain.model.ToolIds
import com.example.presentation.StudentTab
import com.example.ui.components.BaluSearchBar
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GeminiSparkleMark
import com.example.ui.components.QuickActionTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.ToolListCard
import com.example.ui.components.geminiAccentBrush

@Composable
fun HomeScreen(
    favoriteToolIds: Set<String>,
    modelBadgeLabel: String,
    studentModeEnabled: Boolean,
    studentDepartmentLabel: String,
    questionBankCount: Int,
    onToggleStudentMode: (Boolean) -> Unit,
    onChangeStudentDepartment: () -> Unit,
    onOpenStudentTab: (StudentTab) -> Unit,
    onOpenTool: (String) -> Unit,
    onAskAiPrompt: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExploreCategory: (ToolCategory) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<ToolCategory?>(null) }

    val filteredTools = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList() else ToolCatalog.search(searchQuery)
    }

    val visibleCategories = remember(selectedCategory) {
        if (selectedCategory == null) ToolCategory.entries else listOf(selectedCategory!!)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Gemini-style Minimal Top Bar (Wordmark + Model Pill + Settings Circle)
            item(key = "gemini_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GeminiSparkleMark(size = 22.dp)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.3).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onOpenSettings)
                                .testTag("home_model_pill")
                        ) {
                            Text(
                                text = modelBadgeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Open Settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Signature Gemini Two-Tone Editorial Greeting
            item(key = "gemini_hero_greeting") {
                Column(modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)) {
                    Text(
                        text = "Hello",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 34.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.SemiBold,
                            brush = geminiAccentBrush()
                        )
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_greeting),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Normal,
                            lineHeight = 32.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
            }

            // 3. Gemini Floating Pill Prompt & Search Bar
            item(key = "gemini_search_pill") {
                BaluSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Ask Balu Tools or search tools…",
                    trailingExtra = if (searchQuery.isNotBlank()) {
                        {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val q = searchQuery.trim()
                                        searchQuery = ""
                                        onAskAiPrompt(q)
                                    }
                                    .testTag("home_ask_ai_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Ask AI",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else null
                )
            }

            if (searchQuery.isNotBlank()) {
                // Direct Gemini Ask AI banner for any typed query
                item(key = "ask_ai_shortcut") {
                    BaluSurfaceCard(
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        onClick = {
                            val q = searchQuery.trim()
                            searchQuery = ""
                            onAskAiPrompt(q)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GeminiSparkleMark(size = 20.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ask AI Chat",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "\"${searchQuery.trim()}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                item(key = "search_header") {
                    SectionHeader(
                        title = "Matching Tools",
                        count = filteredTools.size,
                        actionLabel = "Clear",
                        onActionClick = { searchQuery = "" }
                    )
                }

                if (filteredTools.isEmpty()) {
                    item(key = "search_empty") {
                        EmptyStateCard(
                            icon = Icons.Outlined.SearchOff,
                            title = "No matching tools",
                            subtitle = "Tap Ask AI Chat above to ask xKiro AI directly, or clear your search.",
                            actionLabel = "Clear search",
                            onAction = { searchQuery = "" }
                        )
                    }
                } else {
                    items(filteredTools, key = { "search_${it.id}" }) { tool ->
                        ToolListCard(
                            tool = tool,
                            isFavorite = tool.id in favoriteToolIds,
                            onClick = { onOpenTool(tool.id) },
                            onToggleFavorite = { onToggleFavorite(tool.id) }
                        )
                    }
                }
            } else {
                // 4. Gemini Signature Horizontal Quick Suggestion Pills
                item(key = "gemini_quick_chips") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(ToolCatalog.quickActions, key = { "pill_${it.id}" }) { tool ->
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onOpenTool(tool.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = tool.name.removePrefix("AI "),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Featured Student Mode Workspace Card (Gemini tonal card)
                item(key = "student_mode_hub_card") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (studentModeEnabled) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onOpenTool(ToolIds.STUDENT_MODE) }
                            .testTag("home_student_mode_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Student Mode",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (studentModeEnabled) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(onClick = onChangeStudentDepartment)
                                                .testTag("home_student_department_badge")
                                        ) {
                                            Text(
                                                text = "$studentDepartmentLabel ▾",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (questionBankCount > 0) {
                                            "$questionBankCount saved Qs • Study analyzer & exam answers"
                                        } else {
                                            "Analyze notes, build question banks & structured answers"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (studentModeEnabled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                Switch(
                                    checked = studentModeEnabled,
                                    onCheckedChange = { enabled ->
                                        onToggleStudentMode(enabled)
                                    },
                                    modifier = Modifier.testTag("home_student_mode_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudentQuickShortcutPill(
                                    icon = Icons.Outlined.MenuBook,
                                    label = "Analyze",
                                    onClick = { onOpenStudentTab(StudentTab.MATERIALS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_student_shortcut_analyze")
                                )
                                StudentQuickShortcutPill(
                                    icon = Icons.Outlined.LibraryBooks,
                                    label = if (questionBankCount > 0) "Bank ($questionBankCount)" else "Bank",
                                    onClick = { onOpenStudentTab(StudentTab.QUESTION_BANK) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_student_shortcut_bank")
                                )
                                StudentQuickShortcutPill(
                                    icon = Icons.Outlined.AutoAwesome,
                                    label = "Answers",
                                    onClick = { onOpenStudentTab(StudentTab.ANSWERS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_student_shortcut_answers")
                                )
                            }
                        }
                    }
                }

                // 5. Quick Actions Tonal Cards (2x2 Gemini Suggestion Grid)
                item(key = "quick_actions_header") {
                    Spacer(Modifier.height(4.dp))
                    SectionHeader(title = stringResource(R.string.section_quick_actions))
                }
                item(key = "quick_actions_grid") {
                    val quick = ToolCatalog.quickActions
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                tool = quick[0],
                                onClick = { onOpenTool(quick[0].id) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                tool = quick[1],
                                onClick = { onOpenTool(quick[1].id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                tool = quick[2],
                                onClick = { onOpenTool(quick[2].id) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                tool = quick[3],
                                onClick = { onOpenTool(quick[3].id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 6. Calm Category Filter Row
                item(key = "home_category_pills") {
                    Spacer(Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All Tools") },
                                shape = RoundedCornerShape(20.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                        items(ToolCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.shortLabel) },
                                shape = RoundedCornerShape(20.dp),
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

                // 7. Categorized Tonal Tool Sections
                visibleCategories.forEach { category ->
                    val categoryTools = ToolCatalog.byCategory(category)
                    item(key = "section_${category.name}") {
                        Spacer(Modifier.height(4.dp))
                        SectionHeader(
                            title = category.title,
                            count = categoryTools.size,
                            actionLabel = "Explore",
                            onActionClick = { onOpenExploreCategory(category) }
                        )
                    }
                    items(categoryTools, key = { "${category.name}_${it.id}" }) { tool ->
                        ToolListCard(
                            tool = tool,
                            isFavorite = tool.id in favoriteToolIds,
                            onClick = { onOpenTool(tool.id) },
                            onToggleFavorite = { onToggleFavorite(tool.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentQuickShortcutPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
