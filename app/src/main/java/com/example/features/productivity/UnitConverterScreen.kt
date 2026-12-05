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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FileUtils
import com.example.services.ProductivityService
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ToolScaffold
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitConverterScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var category by rememberSaveable { mutableStateOf(ProductivityService.UnitCategory.LENGTH) }
    var fromIndex by rememberSaveable { mutableIntStateOf(0) }
    var toIndex by rememberSaveable { mutableIntStateOf(1) }
    var inputText by rememberSaveable { mutableStateOf("1") }

    val units = category.units
    val safeFrom = units[fromIndex.coerceIn(0, units.lastIndex)]
    val safeTo = units[toIndex.coerceIn(0, units.lastIndex)]

    val convertedFormatted = remember(category, inputText, safeFrom, safeTo) {
        val number = inputText.trim().toDoubleOrNull() ?: return@remember "—"
        val raw = ProductivityService.convertUnit(category, number, safeFrom, safeTo)
        if (raw.isNaN() || raw.isInfinite()) "—" else {
            BigDecimal.valueOf(raw)
                .setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        }
    }

    ToolScaffold(
        title = "Unit Converter",
        subtitle = "7 measurement categories",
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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ProductivityService.UnitCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            fromIndex = 0
                            toIndex = if (cat.units.size > 1) 1 else 0
                        },
                        label = { Text(cat.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("From (${safeFrom.label})", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    singleLine = true,
                    suffix = { Text(safeFrom.symbol) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unit_converter_input")
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    units.forEachIndexed { idx, unit ->
                        FilterChip(
                            selected = idx == fromIndex,
                            onClick = { fromIndex = idx },
                            label = { Text(unit.symbol) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    OutlinedButton(
                        onClick = {
                            val tmp = fromIndex
                            fromIndex = toIndex
                            toIndex = tmp
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("unit_swap_button")
                    ) {
                        Icon(Icons.Outlined.SwapVert, contentDescription = "Swap units", modifier = Modifier.size(18.dp))
                        Text("  Swap")
                    }
                }
                Spacer(Modifier.height(10.dp))

                Text("To (${safeTo.label})", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$convertedFormatted ${safeTo.symbol}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("unit_converter_output")
                        )
                        IconButton(
                            onClick = {
                                FileUtils.copyToClipboard(
                                    context,
                                    "Converted Value",
                                    "$convertedFormatted ${safeTo.symbol}"
                                )
                                scope.launch { snackbarHostState.showSnackbar("Copied result") }
                            }
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy result", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    units.forEachIndexed { idx, unit ->
                        FilterChip(
                            selected = idx == toIndex,
                            onClick = { toIndex = idx },
                            label = { Text(unit.symbol) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
