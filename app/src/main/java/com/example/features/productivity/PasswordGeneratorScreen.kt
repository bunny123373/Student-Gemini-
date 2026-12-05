package com.example.features.productivity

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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FileUtils
import com.example.services.ProductivityService
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PasswordGeneratorScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var length by rememberSaveable { mutableFloatStateOf(18f) }
    var upper by rememberSaveable { mutableStateOf(true) }
    var lower by rememberSaveable { mutableStateOf(true) }
    var numbers by rememberSaveable { mutableStateOf(true) }
    var symbols by rememberSaveable { mutableStateOf(true) }
    var excludeAmbiguous by rememberSaveable { mutableStateOf(false) }

    var result by remember {
        mutableStateOf(
            ProductivityService.generatePassword(18, true, true, true, true, false)
        )
    }

    fun regenerate() {
        result = ProductivityService.generatePassword(
            length = length.roundToInt(),
            includeUpper = upper,
            includeLower = lower,
            includeNumbers = numbers,
            includeSymbols = symbols,
            excludeAmbiguous = excludeAmbiguous
        )
    }

    val strengthColor = when (result.strengthLabel) {
        "Weak" -> ErrorRed
        "Fair" -> WarningAmber
        else -> SuccessGreen
    }

    ToolScaffold(
        title = "Password Generator",
        subtitle = "Cryptographic SecureRandom engine",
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
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.password,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MonoFontFamily,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(16.dp)
                            .testTag("generated_password_text")
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = result.strengthLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = strengthColor
                    )
                    Text(
                        text = "${result.entropyBits.roundToInt()} bits entropy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (result.entropyBits / 128.0).toFloat().coerceIn(0.1f, 1f) },
                    color = strengthColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryActionButton(
                        text = "Copy Password",
                        icon = Icons.Outlined.ContentCopy,
                        onClick = {
                            FileUtils.copyToClipboard(context, "Password", result.password)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRecordActivity("Generated ${length.roundToInt()}-char ${result.strengthLabel} password")
                            scope.launch { snackbarHostState.showSnackbar("Password copied") }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("password_copy_button")
                    )
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            regenerate()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("password_refresh_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Regenerate password", modifier = Modifier.size(18.dp))
                    }
                }
            }

            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Length", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${length.roundToInt()} characters",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = length,
                    onValueChange = {
                        length = it
                        regenerate()
                    },
                    valueRange = 8f..48f
                )

                OptionSwitchRow("Uppercase (A–Z)", upper) { upper = it; regenerate() }
                OptionSwitchRow("Lowercase (a–z)", lower) { lower = it; regenerate() }
                OptionSwitchRow("Numbers (0–9)", numbers) { numbers = it; regenerate() }
                OptionSwitchRow("Symbols (!@#\$%)", symbols) { symbols = it; regenerate() }
                OptionSwitchRow("Exclude Ambiguous (0, O, 1, l)", excludeAmbiguous) {
                    excludeAmbiguous = it
                    regenerate()
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OptionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
