package com.example.features.productivity

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.FileUtils
import com.example.core.FormatUtils
import com.example.services.ProductivityService
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import java.io.File

private enum class PdfToolTab(val label: String) {
    IMAGES_TO_PDF("Images to PDF"),
    TEXT_TO_PDF("Text to PDF"),
    VIEW_PDF("PDF Viewer")
}

@Composable
fun PdfToolsScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableStateOf(PdfToolTab.IMAGES_TO_PDF) }
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var docTitle by rememberSaveable { mutableStateOf("") }
    var docBody by rememberSaveable { mutableStateOf("") }
    var generatedPdf by remember { mutableStateOf<File?>(null) }

    var viewerPdfUri by remember { mutableStateOf<Uri?>(null) }
    var viewerPageIndex by remember { mutableIntStateOf(0) }
    var renderedPage by remember { mutableStateOf<ProductivityService.PdfPreviewPage?>(null) }

    var isProcessing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val multiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedImageUris = uris
            generatedPdf = null
            errorMsg = null
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewerPdfUri = uri
            viewerPageIndex = 0
            errorMsg = null
        }
    }

    LaunchedEffect(viewerPdfUri, viewerPageIndex) {
        val uri = viewerPdfUri ?: return@LaunchedEffect
        isProcessing = true
        runCatching { ProductivityService.renderPdfPage(context, uri, viewerPageIndex) }
            .onSuccess { renderedPage = it }
            .onFailure { errorMsg = it.localizedMessage ?: "Failed to render PDF page" }
        isProcessing = false
    }

    ToolScaffold(
        title = "PDF Tools",
        subtitle = "Create & inspect PDFs natively on-device",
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PdfToolTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = {
                            activeTab = tab
                            errorMsg = null
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (activeTab) {
                PdfToolTab.IMAGES_TO_PDF -> {
                    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Convert Photos to A4 PDF", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Select up to 20 images to combine into a single crisp PDF document.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                multiImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pdf_pick_images")
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (selectedImageUris.isEmpty()) "Select Images" else "${selectedImageUris.size} Images Selected"
                            )
                        }
                        if (selectedImageUris.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            PrimaryActionButton(
                                text = if (isProcessing) "Creating PDF…" else "Create PDF (${selectedImageUris.size} pages)",
                                icon = Icons.Outlined.PictureAsPdf,
                                enabled = !isProcessing,
                                onClick = {
                                    scope.launch {
                                        isProcessing = true
                                        errorMsg = null
                                        runCatching {
                                            ProductivityService.createPdfFromImages(context, selectedImageUris)
                                        }.onSuccess { file ->
                                            generatedPdf = file
                                            onRecordActivity("Created PDF from ${selectedImageUris.size} images")
                                        }.onFailure { err ->
                                            errorMsg = err.localizedMessage ?: "PDF export failed"
                                        }
                                        isProcessing = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                PdfToolTab.TEXT_TO_PDF -> {
                    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Text to Clean A4 PDF", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = docTitle,
                            onValueChange = { docTitle = it },
                            label = { Text("Document Title") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = docBody,
                            onValueChange = { docBody = it },
                            label = { Text("Content") },
                            placeholder = { Text("Write or paste your document text here…") },
                            minLines = 6,
                            maxLines = 12,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_text_body_input")
                        )
                        Spacer(Modifier.height(14.dp))
                        PrimaryActionButton(
                            text = if (isProcessing) "Generating PDF…" else "Export to PDF",
                            icon = Icons.Outlined.PictureAsPdf,
                            enabled = (docTitle.isNotBlank() || docBody.isNotBlank()) && !isProcessing,
                            onClick = {
                                scope.launch {
                                    isProcessing = true
                                    errorMsg = null
                                    runCatching {
                                        ProductivityService.createPdfFromText(context, docTitle, docBody)
                                    }.onSuccess { file ->
                                        generatedPdf = file
                                        onRecordActivity("Exported text PDF: ${docTitle.ifBlank { "Untitled" }}")
                                    }.onFailure { err ->
                                        errorMsg = err.localizedMessage ?: "Failed to create PDF"
                                    }
                                    isProcessing = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_export_text_button")
                        )
                    }
                }

                PdfToolTab.VIEW_PDF -> {
                    BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pdf_open_viewer_button")
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (viewerPdfUri == null) "Open PDF File" else "Change PDF File")
                        }

                        renderedPage?.let { page ->
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { if (viewerPageIndex > 0) viewerPageIndex-- },
                                    enabled = viewerPageIndex > 0
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = "Previous page")
                                }
                                Text(
                                    text = "Page ${page.pageIndex + 1} of ${page.pageCount}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                IconButton(
                                    onClick = { if (viewerPageIndex < page.pageCount - 1) viewerPageIndex++ },
                                    enabled = viewerPageIndex < page.pageCount - 1
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.NavigateNext, contentDescription = "Next page")
                                }
                            }
                            Image(
                                bitmap = page.bitmap.asImageBitmap(),
                                contentDescription = "PDF page ${page.pageIndex + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(Modifier.height(12.dp))
                            PrimaryActionButton(
                                text = "Save Page as PNG",
                                icon = Icons.Outlined.Download,
                                onClick = {
                                    scope.launch {
                                        val res = FileUtils.saveBitmapToGallery(
                                            context,
                                            page.bitmap,
                                            "pdf_page_${page.pageIndex + 1}",
                                            Bitmap.CompressFormat.PNG
                                        )
                                        onRecordActivity("Exported PDF page ${page.pageIndex + 1} as PNG")
                                        snackbarHostState.showSnackbar(
                                            res.getOrElse { it.localizedMessage ?: "Export failed" }
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (isProcessing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp)
                }
            }

            if (errorMsg != null) {
                ErrorBannerCard(message = errorMsg!!)
            }

            if (activeTab != PdfToolTab.VIEW_PDF && generatedPdf != null) {
                val pdfFile = generatedPdf!!
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("PDF Ready", style = MaterialTheme.typography.titleMedium, color = SuccessGreen)
                        Text(FormatUtils.formatBytes(pdfFile.length()), style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(pdfFile.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryActionButton(
                            text = "Save to Downloads",
                            icon = Icons.Outlined.Download,
                            onClick = {
                                scope.launch {
                                    val res = FileUtils.saveFileToDownloads(
                                        context,
                                        pdfFile,
                                        pdfFile.name,
                                        "application/pdf"
                                    )
                                    snackbarHostState.showSnackbar(
                                        res.getOrElse { it.localizedMessage ?: "Save failed" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { FileUtils.shareFile(context, pdfFile, "application/pdf", "Share PDF") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share PDF", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
