package com.example.features.creator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.sp
import com.example.core.FileUtils
import com.example.domain.model.ToolIds
import com.example.services.AiServiceManager
import com.example.services.ProductivityService
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LyricsFormatterScreen(
    aiService: AiServiceManager,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var rawLyrics by rememberSaveable { mutableStateOf("") }
    var capitalize by rememberSaveable { mutableStateOf(true) }
    var autoSections by rememberSaveable { mutableStateOf(true) }
    var lineNumbers by rememberSaveable { mutableStateOf(false) }
    var formattedOutput by rememberSaveable { mutableStateOf("") }
    var isAiLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ToolScaffold(
        title = "Lyrics Formatter",
        subtitle = "Clean structure & optional AI polish",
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
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Raw Lyrics", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = rawLyrics,
                    onValueChange = { rawLyrics = it },
                    placeholder = { Text("Paste song lyrics here… separate stanzas with blank lines") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lyrics_input")
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = capitalize,
                        onClick = { capitalize = !capitalize },
                        label = { Text("Capitalize") }
                    )
                    FilterChip(
                        selected = autoSections,
                        onClick = { autoSections = !autoSections },
                        label = { Text("[Verse/Chorus]") }
                    )
                    FilterChip(
                        selected = lineNumbers,
                        onClick = { lineNumbers = !lineNumbers },
                        label = { Text("Numbered") }
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryActionButton(
                        text = "Format",
                        icon = Icons.Outlined.FormatAlignLeft,
                        enabled = rawLyrics.isNotBlank(),
                        onClick = {
                            errorMsg = null
                            formattedOutput = ProductivityService.formatLyricsLocal(
                                raw = rawLyrics,
                                capitalizeLines = capitalize,
                                autoSectionHeaders = autoSections,
                                addLineNumbers = lineNumbers
                            )
                            onRecordActivity("Formatted ${rawLyrics.lines().size} lines")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lyrics_format_button")
                    )
                    OutlinedButton(
                        onClick = {
                            if (rawLyrics.isBlank() || isAiLoading) return@OutlinedButton
                            scope.launch {
                                isAiLoading = true
                                errorMsg = null
                                try {
                                    val result = aiService.streamSinglePrompt(
                                        prompt = "Cleanly format and structure these lyrics with accurate [Verse], [Pre-Chorus], [Chorus], [Bridge] headers and balanced line breaks without changing the meaning:\n\n$rawLyrics",
                                        systemInstruction = "Return only the cleanly formatted lyrics.",
                                        onChunk = { formattedOutput = it }
                                    )
                                    formattedOutput = result
                                    onRecordActivity("AI structured lyrics")
                                } catch (e: Exception) {
                                    errorMsg = e.localizedMessage ?: "AI formatting failed"
                                } finally {
                                    isAiLoading = false
                                }
                            }
                        },
                        enabled = rawLyrics.isNotBlank() && !isAiLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAiLoading) "Polishing…" else "AI Structure")
                    }
                }
            }

            if (errorMsg != null) {
                ErrorBannerCard(message = errorMsg!!)
            }

            if (formattedOutput.isNotBlank()) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Formatted Lyrics", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = formattedOutput,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                FileUtils.copyToClipboard(context, "Formatted Lyrics", formattedOutput)
                                scope.launch { snackbarHostState.showSnackbar("Copied lyrics") }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                        OutlinedButton(
                            onClick = { FileUtils.shareText(context, formattedOutput) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun SrtSubtitleGeneratorScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var script by rememberSaveable { mutableStateOf("") }
    var wordsPerCue by rememberSaveable { mutableFloatStateOf(7f) }
    var wpm by rememberSaveable { mutableFloatStateOf(145f) }
    var srtOutput by rememberSaveable { mutableStateOf("") }

    ToolScaffold(
        title = "SRT Subtitle Generator",
        subtitle = "Generate timed .srt subtitle files",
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
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Spoken Script or Transcript", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = script,
                    onValueChange = { script = it },
                    placeholder = { Text("Paste your voice-over or video transcript here…") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("srt_script_input")
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Words per caption", style = MaterialTheme.typography.titleSmall)
                    Text("${wordsPerCue.roundToInt()} words", color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = wordsPerCue,
                    onValueChange = { wordsPerCue = it },
                    valueRange = 4f..14f,
                    steps = 9
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Reading speed", style = MaterialTheme.typography.titleSmall)
                    Text("${wpm.roundToInt()} WPM", color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = wpm,
                    onValueChange = { wpm = it },
                    valueRange = 100f..210f
                )

                Spacer(Modifier.height(10.dp))
                PrimaryActionButton(
                    text = "Generate SRT Subtitles",
                    icon = Icons.Outlined.Subtitles,
                    enabled = script.isNotBlank(),
                    onClick = {
                        srtOutput = ProductivityService.generateSrtSubtitles(
                            script = script,
                            wordsPerCue = wordsPerCue.roundToInt(),
                            wordsPerMinute = wpm.roundToInt()
                        )
                        onRecordActivity("Generated SRT (${wordsPerCue.roundToInt()} words/cue)")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("srt_generate_button")
                )
            }

            if (srtOutput.isNotBlank()) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("SRT Preview", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = srtOutput,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = MonoFontFamily,
                                lineHeight = 19.sp
                            ),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                FileUtils.copyToClipboard(context, "SRT Subtitles", srtOutput)
                                scope.launch { snackbarHostState.showSnackbar("Copied SRT text") }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val cacheFile = FileUtils.writeTextToCache(
                                        context,
                                        srtOutput,
                                        "subtitles_${System.currentTimeMillis()}.srt"
                                    )
                                    val saved = FileUtils.saveFileToDownloads(
                                        context,
                                        cacheFile,
                                        cacheFile.name,
                                        "application/x-subrip"
                                    )
                                    snackbarHostState.showSnackbar(
                                        saved.getOrElse { it.localizedMessage ?: "Export failed" }
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save .srt")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = FileUtils.writeTextToCache(
                                        context,
                                        srtOutput,
                                        "subtitles_${System.currentTimeMillis()}.srt"
                                    )
                                    FileUtils.shareFile(context, file, "text/plain", "Share SRT File")
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share SRT", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
