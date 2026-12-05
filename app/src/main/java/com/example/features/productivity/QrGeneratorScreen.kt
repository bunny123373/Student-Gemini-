package com.example.features.productivity

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.FileUtils
import com.example.services.ProductivityService
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class QrType(val label: String, val hint: String) {
    URL("Website", "https://balutools.app"),
    TEXT("Text", "Enter any note or message…"),
    WIFI("Wi-Fi", "Network Name (SSID)"),
    EMAIL("Email", "hello@example.com"),
    PHONE("Phone", "+1 555 010 9999")
}

private val QR_FG_COLORS = listOf(
    AndroidColor.parseColor("#111827"),
    AndroidColor.parseColor("#4F46E5"),
    AndroidColor.parseColor("#0D9488"),
    AndroidColor.parseColor("#1E293B"),
    AndroidColor.parseColor("#7C3AED")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrGeneratorScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var qrType by rememberSaveable { mutableStateOf(QrType.URL) }
    var primaryInput by rememberSaveable { mutableStateOf("https://") }
    var wifiPassword by rememberSaveable { mutableStateOf("") }
    var fgColorInt by remember { mutableIntStateOf(QR_FG_COLORS.first()) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val encodedPayload = remember(qrType, primaryInput, wifiPassword) {
        val clean = primaryInput.trim()
        if (clean.isEmpty()) "" else when (qrType) {
            QrType.URL -> clean
            QrType.TEXT -> clean
            QrType.WIFI -> "WIFI:T:WPA;S:$clean;P:$wifiPassword;;"
            QrType.EMAIL -> "mailto:$clean"
            QrType.PHONE -> "tel:$clean"
        }
    }

    LaunchedEffect(encodedPayload, fgColorInt) {
        if (encodedPayload.isBlank()) {
            qrBitmap = null
        } else {
            qrBitmap = withContext(Dispatchers.Default) {
                runCatching {
                    ProductivityService.generateQrCode(
                        content = encodedPayload,
                        sizePx = 900,
                        foregroundColor = fgColorInt
                    )
                }.getOrNull()
            }
        }
    }

    ToolScaffold(
        title = "QR Code Generator",
        subtitle = "Instant high-resolution QR codes",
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
                Text("QR Type", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QrType.entries.forEach { type ->
                        FilterChip(
                            selected = qrType == type,
                            onClick = {
                                qrType = type
                                primaryInput = if (type == QrType.URL) "https://" else ""
                            },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = primaryInput,
                    onValueChange = { primaryInput = it },
                    label = { Text(if (qrType == QrType.WIFI) "Wi-Fi Network Name (SSID)" else qrType.label) },
                    placeholder = { Text(qrType.hint) },
                    singleLine = qrType != QrType.TEXT,
                    minLines = if (qrType == QrType.TEXT) 3 else 1,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_content_input")
                )

                if (qrType == QrType.WIFI) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = wifiPassword,
                        onValueChange = { wifiPassword = it },
                        label = { Text("Wi-Fi Password") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Foreground Ink", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QR_FG_COLORS.forEach { colorInt ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(colorInt))
                                .border(
                                    width = if (fgColorInt == colorInt) 2.5.dp else 1.dp,
                                    color = if (fgColorInt == colorInt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { fgColorInt = colorInt }
                        )
                    }
                }
            }

            qrBitmap?.let { bmp ->
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(230.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Generated QR code",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PrimaryActionButton(
                                text = "Save PNG",
                                icon = Icons.Outlined.Download,
                                onClick = {
                                    scope.launch {
                                        val res = FileUtils.saveBitmapToGallery(
                                            context,
                                            bmp,
                                            "balu_qr",
                                            Bitmap.CompressFormat.PNG
                                        )
                                        onRecordActivity("Created ${qrType.label} QR code")
                                        snackbarHostState.showSnackbar(
                                            res.getOrElse { it.localizedMessage ?: "Failed to save" }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("qr_save_button")
                            )
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val file = FileUtils.writeBitmapToCache(
                                            context,
                                            bmp,
                                            "balu_qr_${System.currentTimeMillis()}.png"
                                        )
                                        FileUtils.shareFile(context, file, "image/png", "Share QR Code")
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
