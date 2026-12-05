package com.example.features.productivity

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.FileUtils
import com.example.domain.model.ToolIds
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextCounterScreen(
    toolId: String,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val isWordFocus = toolId == ToolIds.WORD_COUNTER
    var text by rememberSaveable(toolId) { mutableStateOf("") }
    var wordGoal by rememberSaveable { mutableFloatStateOf(500f) }

    val wordsList = remember(text) {
        text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val wordCount = wordsList.size
    val charCount = text.length
    val charNoSpaces = text.count { !it.isWhitespace() }
    val sentences = remember(text) {
        text.split(Regex("[.!?]+")).count { it.isNotBlank() }
    }
    val paragraphs = remember(text) {
        text.split(Regex("\n\\s*\n")).count { it.isNotBlank() }
    }
    val lines = remember(text) {
        if (text.isEmpty()) 0 else text.lines().size
    }
    val uniqueWords = remember(wordsList) {
        wordsList.map { it.lowercase().replace(Regex("[^a-z0-9]"), "") }
            .filter { it.isNotBlank() }
            .toSet().size
    }
    val readMin = remember(wordCount) {
        if (wordCount == 0) "0 min" else "${ceil(wordCount / 220.0).toInt()} min"
    }
    val speakMin = remember(wordCount) {
        if (wordCount == 0) "0 min" else "${ceil(wordCount / 140.0).toInt()} min"
    }
    val topKeywords = remember(wordsList) {
        val stopWords = setOf("the", "and", "for", "with", "that", "this", "from", "are", "was", "have", "you", "your")
        wordsList.map { it.lowercase().replace(Regex("[^a-z0-9]"), "") }
            .filter { it.length >= 4 && it !in stopWords }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
    }

    ToolScaffold(
        title = if (isWordFocus) "Word Counter" else "Text Counter",
        subtitle = if (isWordFocus) "Word goal tracker & readability stats" else "Live character metrics & case tools",
        isFavorite = isFavorite,
        onBack = onBack,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHostState
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Metrics Grid
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricItem(
                        label = "Words",
                        value = wordCount.toString(),
                        highlight = isWordFocus,
                        modifier = Modifier.weight(1f)
                    )
                    MetricItem(
                        label = "Characters",
                        value = charCount.toString(),
                        highlight = !isWordFocus,
                        modifier = Modifier.weight(1f)
                    )
                    MetricItem(
                        label = "No Spaces",
                        value = charNoSpaces.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricItem(label = "Sentences", value = sentences.toString(), modifier = Modifier.weight(1f))
                    MetricItem(label = if (isWordFocus) "Unique" else "Lines", value = if (isWordFocus) uniqueWords.toString() else lines.toString(), modifier = Modifier.weight(1f))
                    MetricItem(label = "Read Time", value = readMin, modifier = Modifier.weight(1f))
                }

                if (isWordFocus) {
                    Spacer(Modifier.height(14.dp))
                    val goalInt = wordGoal.roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Target Word Goal", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "$wordCount / $goalInt words",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (wordCount.toFloat() / goalInt.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Slider(
                        value = wordGoal,
                        onValueChange = { wordGoal = it },
                        valueRange = 100f..3000f,
                        steps = 28
                    )
                    Text(
                        text = "Paragraphs: $paragraphs • Speaking time: $speakMin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Input Area
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Start typing or paste text here…") },
                    minLines = 6,
                    maxLines = 12,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_counter_input")
                )

                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AssistChip(onClick = { text = text.uppercase(Locale.getDefault()) }, label = { Text("UPPER") })
                    AssistChip(onClick = { text = text.lowercase(Locale.getDefault()) }, label = { Text("lower") })
                    AssistChip(
                        onClick = {
                            text = text.lowercase(Locale.getDefault())
                                .split(" ")
                                .joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
                        },
                        label = { Text("Title Case") }
                    )
                    AssistChip(
                        onClick = { text = text.trim().replace(Regex("[ \\t]+"), " ") },
                        label = { Text("Trim Spaces") }
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            FileUtils.copyToClipboard(context, "Text", text)
                            scope.launch { snackbarHostState.showSnackbar("Copied text") }
                        },
                        enabled = text.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { text = "" },
                        enabled = text.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear")
                    }
                }
            }

            if (topKeywords.isNotEmpty()) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Top Keywords", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        topKeywords.forEach { (word, count) ->
                            AssistChip(
                                onClick = {},
                                label = { Text("$word ($count)") }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
