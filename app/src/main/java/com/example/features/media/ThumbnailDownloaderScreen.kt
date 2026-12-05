package com.example.features.media

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.FileUtils
import com.example.core.FormatUtils
import com.example.services.MediaProcessingService
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import kotlinx.coroutines.launch

private enum class ThumbQuality(val label: String, val path: String) {
    MAX_HD("HD 1280p", "maxresdefault.jpg"),
    SD("SD 640p", "sddefault.jpg"),
    HQ("HQ 480p", "hqdefault.jpg"),
    MQ("MQ 320p", "mqdefault.jpg")
}

@Composable
fun ThumbnailDownloaderScreen(
    mediaService: MediaProcessingService,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var urlInput by rememberSaveable { mutableStateOf("") }
    var selectedQuality by rememberSaveable { mutableStateOf(ThumbQuality.MAX_HD) }
    var isLoading by remember { mutableStateOf(false) }
    var fetchedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var resolvedVideoId by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun fetchThumbnail(quality: ThumbQuality) {
        val videoId = FormatUtils.extractYouTubeVideoId(urlInput)
        if (videoId == null) {
            errorMsg = "Enter a valid YouTube video URL, Shorts link, or 11-character video ID."
            return
        }
        scope.launch {
            isLoading = true
            errorMsg = null
            resolvedVideoId = videoId
            val primaryUrl = "https://img.youtube.com/vi/$videoId/${quality.path}"
            runCatching { mediaService.downloadImageFromUrl(primaryUrl) }
                .recoverCatching {
                    // Fallback to hqdefault if maxresdefault isn't available for this video
                    if (quality == ThumbQuality.MAX_HD || quality == ThumbQuality.SD) {
                        mediaService.downloadImageFromUrl("https://img.youtube.com/vi/$videoId/hqdefault.jpg")
                    } else {
                        throw it
                    }
                }
                .onSuccess { bmp ->
                    fetchedBitmap = bmp
                    onRecordActivity("Fetched thumbnail for $videoId (${bmp.width}×${bmp.height})")
                }
                .onFailure { err ->
                    errorMsg = err.localizedMessage ?: "Unable to fetch thumbnail. Check URL & network."
                }
            isLoading = false
        }
    }

    ToolScaffold(
        title = "Thumbnail Downloader",
        subtitle = "Fetch HD thumbnails from any YouTube link",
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
                Text("YouTube URL or Video ID", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("https://youtu.be/dQw4w9WgXcQ") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("thumb_url_input")
                )

                Spacer(Modifier.height(12.dp))
                Text("Preferred Resolution", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThumbQuality.entries.forEach { q ->
                        FilterChip(
                            selected = selectedQuality == q,
                            onClick = {
                                selectedQuality = q
                                if (resolvedVideoId != null) fetchThumbnail(q)
                            },
                            label = { Text(q.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                PrimaryActionButton(
                    text = if (isLoading) "Fetching…" else "Fetch Thumbnail",
                    icon = Icons.Outlined.Search,
                    enabled = urlInput.isNotBlank() && !isLoading,
                    onClick = { fetchThumbnail(selectedQuality) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("thumb_fetch_button")
                )
            }

            if (isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Loading thumbnail…")
                }
            }

            if (errorMsg != null) {
                ErrorBannerCard(message = errorMsg!!)
            }

            fetchedBitmap?.let { bmp ->
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Preview", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${bmp.width} × ${bmp.height}px",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Downloaded YouTube thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryActionButton(
                            text = "Save to Gallery",
                            icon = Icons.Outlined.Download,
                            onClick = {
                                scope.launch {
                                    val saved = FileUtils.saveBitmapToGallery(
                                        context,
                                        bmp,
                                        "yt_thumb_${resolvedVideoId ?: "hd"}",
                                        Bitmap.CompressFormat.JPEG,
                                        95
                                    )
                                    snackbarHostState.showSnackbar(
                                        saved.getOrElse { it.localizedMessage ?: "Failed to save" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = FileUtils.writeBitmapToCache(
                                        context,
                                        bmp,
                                        "yt_thumb_${System.currentTimeMillis()}.jpg",
                                        Bitmap.CompressFormat.JPEG
                                    )
                                    FileUtils.shareFile(context, file, "image/jpeg", "Share Thumbnail")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
