package com.example.features.ai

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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.FileUtils
import com.example.domain.model.ToolCatalog
import com.example.domain.model.ToolIds
import com.example.presentation.AiTextToolViewModel
import com.example.presentation.AiTextUiState
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.MarkdownText
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch

private data class AiToolSpec(
    val inputLabel: String,
    val inputHint: String,
    val primaryOptionLabel: String,
    val primaryOptions: List<String>,
    val secondaryOptionLabel: String? = null,
    val secondaryOptions: List<String> = emptyList(),
    val actionLabel: String = "Generate",
    val systemPrompt: String,
    val buildPrompt: (input: String, opt1: String, opt2: String?) -> String
)

private fun specForTool(toolId: String): AiToolSpec = when (toolId) {
    ToolIds.AI_WRITING -> AiToolSpec(
        inputLabel = "Topic or draft text",
        inputHint = "Write a product launch email for our minimalist Android utility app…",
        primaryOptionLabel = "Format",
        primaryOptions = listOf("Email", "Blog Post", "Rewrite", "Grammar Fix", "Outline"),
        secondaryOptionLabel = "Tone",
        secondaryOptions = listOf("Professional", "Concise", "Friendly", "Persuasive"),
        actionLabel = "Generate Draft",
        systemPrompt = "You are an expert editor and minimalist SaaS writer. Produce crisp, clear, ready-to-use writing without filler.",
        buildPrompt = { input, format, tone ->
            "Format: $format\nTone: ${tone ?: "Professional"}\n\nRequest/Text:\n$input"
        }
    )
    ToolIds.AI_SUMMARIZER -> AiToolSpec(
        inputLabel = "Paste article, notes, or text",
        inputHint = "Paste long text here to condense into clean takeaways…",
        primaryOptionLabel = "Summary Style",
        primaryOptions = listOf("Key Bullets", "Executive Summary", "Action Items", "TL;DR (2 lines)"),
        actionLabel = "Summarize",
        systemPrompt = "You are a precise summarizer. Preserve facts, numbers, and key insights while removing fluff.",
        buildPrompt = { input, style, _ ->
            "Summarize the following text in '$style' format:\n\n$input"
        }
    )
    ToolIds.AI_TRANSLATOR -> AiToolSpec(
        inputLabel = "Text to translate",
        inputHint = "Enter text in any language…",
        primaryOptionLabel = "Target Language",
        primaryOptions = listOf("English", "Spanish", "French", "German", "Hindi", "Telugu", "Tamil", "Japanese", "Korean", "Arabic"),
        secondaryOptionLabel = "Style",
        secondaryOptions = listOf("Natural", "Formal", "Casual"),
        actionLabel = "Translate",
        systemPrompt = "You are a fluent native translator. Provide an accurate, natural translation first, followed by brief pronunciation or cultural notes only if helpful.",
        buildPrompt = { input, lang, style ->
            "Translate the following text into $lang using a ${style ?: "Natural"} register:\n\n$input"
        }
    )
    ToolIds.AI_CAPTION -> AiToolSpec(
        inputLabel = "What is your post about?",
        inputHint = "Minimalist desk setup photo with morning light…",
        primaryOptionLabel = "Platform",
        primaryOptions = listOf("Instagram", "LinkedIn", "X / Twitter", "YouTube Shorts", "TikTok"),
        secondaryOptionLabel = "Vibe",
        secondaryOptions = listOf("Clean & Minimal", "Witty", "Storytelling", "Direct CTA"),
        actionLabel = "Create Captions",
        systemPrompt = "You are a modern social copywriter. Output 4 distinct, ready-to-paste caption options formatted cleanly.",
        buildPrompt = { input, platform, vibe ->
            "Write 4 engaging $platform captions with a ${vibe ?: "Clean & Minimal"} vibe for:\n$input"
        }
    )
    ToolIds.AI_PROMPT -> AiToolSpec(
        inputLabel = "Simple idea or goal",
        inputHint = "Help me review my Kotlin code for memory leaks…",
        primaryOptionLabel = "Target Use Case",
        primaryOptions = listOf("Chat / LLM", "Image Generation", "Coding", "Research"),
        actionLabel = "Engineer Prompt",
        systemPrompt = "You are a senior prompt engineer. Transform rough ideas into clear, high-signal, copy-ready prompts with Role, Context, Constraints, and Output Format.",
        buildPrompt = { input, target, _ ->
            "Create an optimized, ready-to-use prompt tailored for $target based on this goal:\n$input"
        }
    )
    ToolIds.AI_CODE -> AiToolSpec(
        inputLabel = "Describe code task or paste snippet",
        inputHint = "Write a coroutine debounce function in Kotlin…",
        primaryOptionLabel = "Language",
        primaryOptions = listOf("Kotlin", "Python", "TypeScript", "Java", "SQL", "Swift", "C++"),
        secondaryOptionLabel = "Task",
        secondaryOptions = listOf("Generate", "Debug", "Explain", "Refactor"),
        actionLabel = "Run Code Assistant",
        systemPrompt = "You are a Staff Software Engineer. Deliver clean, idiomatic, bug-free code in fenced Markdown blocks followed by concise explanation.",
        buildPrompt = { input, lang, task ->
            "Language: $lang\nAction: ${task ?: "Generate"}\n\nDetails:\n$input"
        }
    )
    ToolIds.YT_TITLE -> AiToolSpec(
        inputLabel = "Video topic or rough title",
        inputHint = "How I built a clean Android productivity app in Kotlin…",
        primaryOptionLabel = "Hook Style",
        primaryOptions = listOf("High CTR", "Educational", "Listicle", "Minimalist", "Curiosity"),
        actionLabel = "Generate Titles",
        systemPrompt = "You are a YouTube growth strategist. Generate 8 punchy titles under 65 characters each with brief hook notes.",
        buildPrompt = { input, style, _ ->
            "Generate 8 YouTube video titles in '$style' style (under 65 chars each) for:\n$input"
        }
    )
    ToolIds.YT_DESCRIPTION -> AiToolSpec(
        inputLabel = "Video title & key talking points",
        inputHint = "Title: Minimalist Desk Tour 2026. Covers monitor, lighting, cable management…",
        primaryOptionLabel = "Video Type",
        primaryOptions = listOf("Tutorial", "Product Review", "Vlog", "YouTube Shorts"),
        actionLabel = "Generate Description",
        systemPrompt = "You are a YouTube SEO writer. Create a complete description with an engaging first 2 lines, chapter timestamps template, key takeaways, and CTA.",
        buildPrompt = { input, type, _ ->
            "Write an SEO-optimized YouTube description for a $type video about:\n$input"
        }
    )
    ToolIds.SEO_TAGS -> AiToolSpec(
        inputLabel = "Video or article topic",
        inputHint = "Jetpack Compose Material 3 minimalist UI tutorial…",
        primaryOptionLabel = "Target",
        primaryOptions = listOf("YouTube (500 chars)", "Blog SEO Keywords", "Shorts / Reels"),
        actionLabel = "Generate SEO Tags",
        systemPrompt = "You are an SEO specialist. Output a single comma-separated block of high-intent tags (staying under 480 characters for YouTube) followed by top 5 focus keywords.",
        buildPrompt = { input, target, _ ->
            "Generate high-relevance SEO tags for $target on the topic:\n$input"
        }
    )
    ToolIds.HASHTAG_GEN -> AiToolSpec(
        inputLabel = "Post topic or niche",
        inputHint = "Indie Android app developer sharing UI updates…",
        primaryOptionLabel = "Platform",
        primaryOptions = listOf("Instagram", "YouTube Shorts", "TikTok", "LinkedIn"),
        actionLabel = "Generate Hashtags",
        systemPrompt = "Organize hashtags into Broad Reach, Niche Targeted, and Community sets plus a ready-to-copy combined block.",
        buildPrompt = { input, platform, _ ->
            "Generate a balanced hashtag set for $platform about:\n$input"
        }
    )
    ToolIds.VOICEOVER_SCRIPT -> AiToolSpec(
        inputLabel = "Video topic & key message",
        inputHint = "Why minimalist apps help you get twice as much done…",
        primaryOptionLabel = "Duration",
        primaryOptions = listOf("30 sec", "60 sec", "2 min", "5 min"),
        secondaryOptionLabel = "Delivery",
        secondaryOptions = listOf("Calm", "Energetic", "Documentary", "Conversational"),
        actionLabel = "Write Script",
        systemPrompt = "You are a broadcast scriptwriter. Write a natural spoken voice-over script with [PAUSE] and [EMPHASIS] cues, hook in first 3 seconds, and estimated read time.",
        buildPrompt = { input, duration, delivery ->
            "Write a $duration voice-over script with a ${delivery ?: "Conversational"} delivery for:\n$input"
        }
    )
    ToolIds.ESSAY_HELPER -> AiToolSpec(
        inputLabel = "Essay topic, prompt, or draft",
        inputHint = "The impact of renewable energy microgrids on rural communities…",
        primaryOptionLabel = "Assistance Type",
        primaryOptions = listOf("Structured Outline", "Thesis & Intro", "Academic Polish", "Lab Report", "Citation Guide"),
        secondaryOptionLabel = "Level",
        secondaryOptions = listOf("High School", "Undergraduate", "Graduate"),
        actionLabel = "Generate Study Draft",
        systemPrompt = "You are a supportive academic writing coach. Provide well-structured outlines, clear thesis statements, strong topic sentences, and constructive academic polish without fluff.",
        buildPrompt = { input, mode, level ->
            "Academic Level: ${level ?: "Undergraduate"}\nMode: $mode\n\nTopic / Draft:\n$input"
        }
    )
    ToolIds.CONCEPT_SHEET -> AiToolSpec(
        inputLabel = "Subject & chapter or concept",
        inputHint = "Thermodynamics laws and entropy equations, or Cell Mitosis vs Meiosis…",
        primaryOptionLabel = "Sheet Format",
        primaryOptions = listOf("Formula Sheet", "Exam Cheat Sheet", "Explain Like I'm 15", "Mnemonics & Tricks"),
        secondaryOptionLabel = "Subject",
        secondaryOptions = listOf("Math", "Physics", "Chemistry", "Biology", "Computer Science", "History"),
        actionLabel = "Build Study Sheet",
        systemPrompt = "You are an award-winning tutor. Create crisp, exam-ready revision sheets with key definitions, formulas with units, common exam mistakes to avoid, and quick worked examples.",
        buildPrompt = { input, format, subject ->
            "Subject: ${subject ?: "General"}\nFormat: $format\n\nTopic:\n$input"
        }
    )
    else -> AiToolSpec( // THUMBNAIL_TEXT
        inputLabel = "Video topic",
        inputHint = "Comparing 5 minimalist note-taking apps on Android…",
        primaryOptionLabel = "Hook Style",
        primaryOptions = listOf("Bold 2-Word", "Contrast Hook", "Numbered", "Curiosity"),
        actionLabel = "Generate Thumbnail Text",
        systemPrompt = "You are a YouTube thumbnail strategist. Provide 8 ultra-short (2 to 4 words max) high-impact thumbnail text overlays paired with quick visual pairing tips.",
        buildPrompt = { input, style, _ ->
            "Generate 8 ultra-short (2–4 words max) thumbnail text hooks in '$style' style for:\n$input"
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTextToolScreen(
    toolId: String,
    viewModel: AiTextToolViewModel,
    isFavorite: Boolean,
    providerLabel: String,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenThumbnailMaker: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val tool = remember(toolId) { ToolCatalog.findById(toolId) }
    val spec = remember(toolId) { specForTool(toolId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var input by rememberSaveable(toolId) { mutableStateOf("") }
    var selectedPrimary by rememberSaveable(toolId) { mutableStateOf(spec.primaryOptions.first()) }
    var selectedSecondary by rememberSaveable(toolId) { mutableStateOf(spec.secondaryOptions.firstOrNull()) }

    DisposableEffect(toolId) {
        viewModel.reset()
        onDispose { viewModel.reset() }
    }

    fun triggerGenerate() {
        val builtPrompt = spec.buildPrompt(input.trim(), selectedPrimary, selectedSecondary)
        viewModel.generate(
            toolId = toolId,
            toolName = tool?.name ?: "AI Tool",
            prompt = builtPrompt,
            systemInstruction = spec.systemPrompt,
            historySummary = input.trim().take(60)
        )
    }

    ToolScaffold(
        title = tool?.name ?: "AI Tool",
        subtitle = providerLabel,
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
                Text(spec.inputLabel, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(spec.inputHint) },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_tool_input")
                )

                Spacer(Modifier.height(14.dp))
                Text(spec.primaryOptionLabel, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    spec.primaryOptions.forEach { opt ->
                        FilterChip(
                            selected = selectedPrimary == opt,
                            onClick = { selectedPrimary = opt },
                            label = { Text(opt) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                if (spec.secondaryOptionLabel != null && spec.secondaryOptions.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(spec.secondaryOptionLabel, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        spec.secondaryOptions.forEach { opt ->
                            FilterChip(
                                selected = selectedSecondary == opt,
                                onClick = { selectedSecondary = opt },
                                label = { Text(opt) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                PrimaryActionButton(
                    text = if (uiState is AiTextUiState.Loading || uiState is AiTextUiState.Streaming) {
                        "Generating…"
                    } else {
                        spec.actionLabel
                    },
                    icon = Icons.Outlined.AutoAwesome,
                    enabled = input.isNotBlank() && uiState !is AiTextUiState.Loading && uiState !is AiTextUiState.Streaming,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        triggerGenerate()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_tool_generate_button")
                )
            }

            when (val state = uiState) {
                is AiTextUiState.Idle -> Unit
                is AiTextUiState.Loading -> {
                    ShimmerSkeletonCard(lines = 5)
                }
                is AiTextUiState.Streaming -> {
                    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Generating…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        MarkdownText(markdown = state.text)
                    }
                }
                is AiTextUiState.Success -> {
                    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Result", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${state.text.length} chars",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        MarkdownText(markdown = state.text)
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    FileUtils.copyToClipboard(context, tool?.name ?: "Result", state.text)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                            OutlinedButton(
                                onClick = { FileUtils.shareText(context, state.text) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                            OutlinedButton(
                                onClick = { viewModel.retry() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Regenerate", modifier = Modifier.size(16.dp))
                            }
                        }

                        if (toolId == ToolIds.THUMBNAIL_TEXT && onOpenThumbnailMaker != null) {
                            Spacer(Modifier.height(10.dp))
                            PrimaryActionButton(
                                text = "Open in Thumbnail Maker",
                                icon = Icons.Outlined.ViewCarousel,
                                onClick = onOpenThumbnailMaker,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                is AiTextUiState.Error -> {
                    ErrorBannerCard(
                        message = state.message,
                        onRetry = { viewModel.retry() }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
