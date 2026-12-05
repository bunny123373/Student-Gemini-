package com.example.features.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.ToolCatalog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ToolListCard

@Composable
fun FavoritesScreen(
    favoriteToolIds: Set<String>,
    onOpenTool: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onExploreClick: () -> Unit
) {
    val favoriteTools = remember(favoriteToolIds) {
        ToolCatalog.allTools.filter { it.id in favoriteToolIds }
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "fav_header") {
                Column {
                    Text(
                        text = "Favorites",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pin your daily tools for one-tap access.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (favoriteTools.isEmpty()) {
                item(key = "fav_empty") {
                    Spacer(Modifier.height(8.dp))
                    EmptyStateCard(
                        icon = Icons.Outlined.StarBorder,
                        title = "No favorites saved yet",
                        subtitle = "Tap the star icon on any tool card or inside a tool screen to keep it pinned here.",
                        actionLabel = "Browse tools",
                        onAction = onExploreClick
                    )
                }
            } else {
                item(key = "fav_count") {
                    SectionHeader(title = "Saved Tools", count = favoriteTools.size)
                }
                items(favoriteTools, key = { it.id }) { tool ->
                    ToolListCard(
                        tool = tool,
                        isFavorite = true,
                        onClick = { onOpenTool(tool.id) },
                        onToggleFavorite = { onRemoveFavorite(tool.id) }
                    )
                }
            }
        }
    }
}
