package com.example.features.productivity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FileUtils
import com.example.services.ProductivityService
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ToolScaffold
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.math.BigDecimal

@Composable
fun CalculatorScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var expression by rememberSaveable { mutableStateOf("") }
    var scientificMode by rememberSaveable { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var tape by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    val livePreview = remember(expression) {
        if (expression.isBlank()) "" else {
            runCatching { formatCalcNumber(ProductivityService.evaluateExpression(expression)) }
                .getOrDefault("")
        }
    }

    fun appendToken(token: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorText = null
        expression += token
    }

    fun evaluateNow() {
        if (expression.isBlank()) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        runCatching { ProductivityService.evaluateExpression(expression) }
            .onSuccess { value ->
                val formatted = formatCalcNumber(value)
                tape = (listOf(expression to formatted) + tape).take(8)
                expression = formatted
                errorText = null
            }
            .onFailure {
                errorText = it.localizedMessage ?: "Invalid expression"
            }
    }

    ToolScaffold(
        title = "Calculator",
        subtitle = if (scientificMode) "Scientific mode" else "Standard mode",
        isFavorite = isFavorite,
        onBack = onBack,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHostState
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Display Card
            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = scientificMode,
                        onClick = { scientificMode = !scientificMode },
                        label = { Text(if (scientificMode) "Scientific On" else "Scientific") }
                    )
                    IconButton(
                        onClick = {
                            val toCopy = livePreview.ifBlank { expression }
                            if (toCopy.isNotBlank()) {
                                FileUtils.copyToClipboard(context, "Calculator Result", toCopy)
                                scope.launch { snackbarHostState.showSnackbar("Copied $toCopy") }
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy result", modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = expression.ifBlank { "0" },
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 32.sp
                    ),
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calculator_display")
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = errorText ?: livePreview.ifBlank { " " },
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (scientificMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("sin(" to "sin", "cos(" to "cos", "tan(" to "tan", "sqrt(" to "√", "^" to "xʸ").forEach { (tok, lbl) ->
                        CalcKey(
                            label = lbl,
                            isAccent = false,
                            isSubtle = true,
                            onClick = { appendToken(tok) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("log(" to "log", "ln(" to "ln", "(" to "(", ")" to ")", "π" to "π").forEach { (tok, lbl) ->
                        CalcKey(
                            label = lbl,
                            isAccent = false,
                            isSubtle = true,
                            onClick = { appendToken(tok) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            val rows = listOf(
                listOf("AC", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("00", "0", ".", "=")
            )

            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        val isEquals = key == "="
                        val isOp = key in listOf("÷", "×", "−", "+", "%", "AC", "⌫")
                        CalcKey(
                            label = key,
                            isAccent = isEquals,
                            isSubtle = isOp,
                            onClick = {
                                when (key) {
                                    "AC" -> {
                                        expression = ""
                                        errorText = null
                                    }
                                    "⌫" -> {
                                        if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                    }
                                    "=" -> evaluateNow()
                                    else -> appendToken(key)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_key_$key")
                        )
                    }
                }
            }

            if (tape.isNotEmpty()) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Calculation Tape", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { tape = emptyList() }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    tape.forEach { (expr, res) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expression = res }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = expr,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "= $res",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    isAccent: Boolean,
    isSubtle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = when {
        isAccent -> MaterialTheme.colorScheme.primary
        isSubtle -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }
    val content = when {
        isAccent -> MaterialTheme.colorScheme.onPrimary
        isSubtle -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = if (isAccent) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                ),
                color = content
            )
        }
    }
}

private fun formatCalcNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "Error"
    return BigDecimal.valueOf(value)
        .stripTrailingZeros()
        .toPlainString()
}
