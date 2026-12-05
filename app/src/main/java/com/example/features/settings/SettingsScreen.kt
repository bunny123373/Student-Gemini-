package com.example.features.settings

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.FileUtils
import com.example.core.FormatUtils
import com.example.domain.model.AppSettings
import com.example.domain.model.ThemeMode
import com.example.services.AiServiceManager
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.SectionHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SUPPORTED_LANGUAGES = listOf(
    "English", "Hindi", "Telugu", "Spanish", "French", "German", "Japanese"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onLoadFreeModels: suspend (Boolean) -> List<String>,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetXkiroModel: (String) -> Unit,
    onSetXkiroApiKey: (String) -> Unit,
    onSetRequestTimeout: (Int) -> Unit,
    onSetDefaultImageQuality: (Int) -> Unit,
    onResetDailyUsage: () -> Unit,
    onSetStudentModeEnabled: (Boolean) -> Unit,
    onChangeStudentDepartment: () -> Unit,
    onOpenStudentMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val hasBuiltInKey = remember { AiServiceManager.hasBuiltInXkiroKey() }
    var cacheSizeBytes by remember { mutableStateOf(0L) }
    var showApiKey by remember { mutableStateOf(false) }
    var freeModels by remember { mutableStateOf(AiServiceManager.FALLBACK_FREE_XKIRO_MODELS) }
    var isLoadingModels by remember { mutableStateOf(false) }
    var apiKeyInput by remember(settings.xkiroApiKey) { mutableStateOf(settings.xkiroApiKey) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    fun readClipboardKey(): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        return text.takeIf { it.isNotBlank() }
    }

    LaunchedEffect(Unit) {
        cacheSizeBytes = FileUtils.getCacheSizeBytes(context)
        if (settings.xkiroApiKey.isBlank() && !hasBuiltInKey) {
            val copied = readClipboardKey()
            if (copied != null && copied.startsWith("sk-") && copied.length >= 20 && !copied.any { it.isWhitespace() }) {
                apiKeyInput = copied
                onSetXkiroApiKey(copied)
                snackbarHostState.showSnackbar("Auto-filled & saved xKiro API key from clipboard")
            }
        }
        isLoadingModels = true
        freeModels = onLoadFreeModels(false)
        isLoadingModels = false
    }

    // Automatically persist any typed or pasted API key changes to DataStore after a brief debounce.
    LaunchedEffect(apiKeyInput) {
        val trimmed = apiKeyInput.trim()
        if (trimmed != settings.xkiroApiKey) {
            delay(350L)
            onSetXkiroApiKey(trimmed)
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "Balu Tools processes images, PDFs, audio, videos, QR codes, passwords, and notes directly on your device whenever possible. " +
                        "Favorites, history, notes, and chat transcripts are stored locally using Room Database. " +
                        "When you use cloud AI tools, your prompts are sent directly to the xKiro API endpoint (api.xkiro.com/v1). " +
                        "Any API key you enter remains in device-local DataStore preferences and is never shared."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About Balu Tools") },
            text = {
                Text(
                    "Balu Tools is a minimalist all-in-one AI, media, creator, and productivity utility suite engineered with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Media3, and xKiro API.\n\nVersion ${stringResource(R.string.app_version_label)}"
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Done") }
            }
        )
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_title") {
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Appearance, xKiro AI engine, media defaults & storage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Appearance & Language
            item(key = "appearance_card") {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Appearance")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(14.dp))

                    SectionHeader(title = "Language")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SUPPORTED_LANGUAGES.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onSetLanguage(lang) },
                                label = { Text(lang) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            // 1b. Student Mode Profile
            item(key = "student_mode_card") {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Student Mode", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = buildString {
                                        append("Dept: ${settings.studentDepartment}")
                                        if (settings.studentSemester.isNotBlank()) {
                                            append(" • ${settings.studentSemester}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.studentModeEnabled,
                            onCheckedChange = onSetStudentModeEnabled,
                            modifier = Modifier.testTag("settings_student_mode_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onChangeStudentDepartment,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("settings_change_department_button")
                        ) {
                            Text("Select Department")
                        }
                        OutlinedButton(
                            onClick = onOpenStudentMode,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("settings_open_student_mode_button")
                        ) {
                            Text("Open Workspace")
                        }
                    }
                }
            }

            // 2. xKiro Free-Only AI Configuration
            item(key = "ai_config_card") {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SectionHeader(title = "xKiro Free AI Engine")
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Free models only (\$0) • Image: sensenova-u1.5-lite",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!isLoadingModels) {
                                    scope.launch {
                                        isLoadingModels = true
                                        freeModels = onLoadFreeModels(true)
                                        isLoadingModels = false
                                        snackbarHostState.showSnackbar("Loaded ${freeModels.size} free xKiro models")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("refresh_free_models_button")
                        ) {
                            if (isLoadingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Refresh free xKiro models"
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Select Free Model (${freeModels.size} available)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        freeModels.forEach { model ->
                            FilterChip(
                                selected = settings.xkiroModel == model,
                                onClick = { onSetXkiroModel(model) },
                                label = { Text(model.substringAfterLast('/')) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    val statusBadgeText = when {
                        settings.xkiroApiKey.isNotBlank() -> "API key auto-saved on device (Active)"
                        hasBuiltInKey -> "API key auto-filled from Secrets (Active)"
                        else -> null
                    }
                    if (statusBadgeText != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = statusBadgeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { updated ->
                            apiKeyInput = updated
                        },
                        label = { Text("xKiro API Key (Auto-Save)") },
                        placeholder = {
                            Text(
                                if (hasBuiltInKey && settings.xkiroApiKey.isBlank()) {
                                    "Auto-filled from Secrets"
                                } else {
                                    "sk-xt-..."
                                }
                            )
                        },
                        supportingText = {
                            Text(
                                if (hasBuiltInKey && settings.xkiroApiKey.isBlank()) {
                                    "Active via Secrets. Any key typed or pasted here auto-saves automatically."
                                } else {
                                    "Changes save automatically. Tap Paste to auto-fill from clipboard."
                                }
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val pasted = readClipboardKey()
                                        if (!pasted.isNullOrBlank()) {
                                            apiKeyInput = pasted
                                            onSetXkiroApiKey(pasted)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("xKiro API key auto-filled & saved")
                                            }
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Clipboard is empty")
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("paste_xkiro_key_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentPaste,
                                        contentDescription = "Paste and auto-fill API key"
                                    )
                                }
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle API key visibility"
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("xkiro_api_key_input")
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val pasted = readClipboardKey()
                                if (!pasted.isNullOrBlank()) {
                                    apiKeyInput = pasted
                                    onSetXkiroApiKey(pasted)
                                    scope.launch { snackbarHostState.showSnackbar("xKiro API key auto-filled & saved") }
                                } else {
                                    scope.launch { snackbarHostState.showSnackbar("Copy your sk-xt-... key first, then tap Paste") }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("save_xkiro_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Paste & Auto-Save")
                        }
                        if (settings.xkiroApiKey.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    apiKeyInput = ""
                                    onSetXkiroApiKey("")
                                    scope.launch { snackbarHostState.showSnackbar("Saved API key cleared") }
                                }
                            ) {
                                Text("Clear Key", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Request Timeout", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${settings.requestTimeoutSeconds}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.requestTimeoutSeconds.toFloat(),
                        onValueChange = { onSetRequestTimeout(it.roundToInt()) },
                        valueRange = 15f..90f,
                        steps = 14
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily AI Requests: ${settings.dailyAiRequestsUsed} / ${settings.dailyAiRequestLimit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = {
                            onResetDailyUsage()
                            scope.launch { snackbarHostState.showSnackbar("Daily counter reset") }
                        }) {
                            Text("Reset")
                        }
                    }
                    LinearProgressIndicator(
                        progress = {
                            (settings.dailyAiRequestsUsed.toFloat() / settings.dailyAiRequestLimit.toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            // 3. Default Image Quality & Storage
            item(key = "storage_card") {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Media & Storage")
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Default Image Quality", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${settings.defaultImageQuality}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.defaultImageQuality.toFloat(),
                        onValueChange = { onSetDefaultImageQuality(it.roundToInt()) },
                        valueRange = 20f..100f
                    )

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Temporary Export Cache", style = MaterialTheme.typography.titleSmall)
                            Text(
                                FormatUtils.formatBytes(cacheSizeBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val cleared = FileUtils.clearAppCache(context)
                                    cacheSizeBytes = FileUtils.getCacheSizeBytes(context)
                                    snackbarHostState.showSnackbar(
                                        "Cleared ${FormatUtils.formatBytes(cleared)} of cache"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("clear_cache_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Cache")
                        }
                    }
                }
            }

            // 4. Privacy & About
            item(key = "about_card") {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.PrivacyTip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text("Privacy Policy", style = MaterialTheme.typography.titleSmall)
                        }
                        TextButton(onClick = { showPrivacyDialog = true }) { Text("View") }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("About BALU TOOLS", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Version ${stringResource(R.string.app_version_label)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = { showAboutDialog = true }) { Text("Info") }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}
