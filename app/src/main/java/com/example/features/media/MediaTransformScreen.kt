package com.example.features.media

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.FileUtils
import com.example.core.FormatUtils
import com.example.domain.model.ToolCatalog
import com.example.domain.model.ToolIds
import com.example.services.MediaProcessingService
import com.example.services.MediaTransformResult
import com.example.ui.components.BaluSurfaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.ToolScaffold
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.launch

@Composable
fun MediaTransformScreen(
    toolId: String,
    mediaService: MediaProcessingService,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRecordActivity: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val tool = remember(toolId) { ToolCatalog.findById(toolId) }
    val isVideoInput = toolId in listOf(
        ToolIds.VIDEO_COMPRESSOR,
        ToolIds.VIDEO_TRIMMER,
        ToolIds.VIDEO_TO_MP3
    )
    val isTrimmer = toolId == ToolIds.AUDIO_TRIMMER || toolId == ToolIds.VIDEO_TRIMMER
    val isAudioOutput = toolId in listOf(
        ToolIds.AUDIO_CONVERTER,
        ToolIds.MP3_CONVERTER,
        ToolIds.VIDEO_TO_MP3,
        ToolIds.AUDIO_TRIMMER
    )

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf("") }
    var originalSizeBytes by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var trimRange by remember { mutableStateOf(0f..1f) }
    var targetVideoHeight by remember { mutableIntStateOf(480) }

    var isProcessing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<MediaTransformResult?>(null) }

    // Media3 ExoPlayer for audio output preview
    val exoPlayer = remember(context) { ExoPlayer.Builder(context).build() }
    var isPlaying by remember { mutableStateOf(false) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            result = null
            errorMsg = null
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            result = null
            errorMsg = null
        }
    }

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        fileName = FileUtils.getUriDisplayName(context, uri)
        originalSizeBytes = FileUtils.getUriFileSize(context, uri)
        durationMs = mediaService.getMediaDurationMs(uri).coerceAtLeast(1000L)
        trimRange = 0f..1f
    }

    ToolScaffold(
        title = tool?.name ?: "Media Tool",
        subtitle = "On-device Media3 Transformer engine",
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
                OutlinedButton(
                    onClick = {
                        if (isVideoInput) {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        } else if (toolId == ToolIds.MP3_CONVERTER) {
                            audioPicker.launch("*/*")
                        } else {
                            audioPicker.launch("audio/*")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("media_pick_button")
                ) {
                    Icon(
                        imageVector = if (isVideoInput) Icons.Outlined.VideoFile else Icons.Outlined.AudioFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            selectedUri != null -> "Change Source File"
                            isVideoInput -> "Select Video"
                            toolId == ToolIds.MP3_CONVERTER -> "Select Audio or Video"
                            else -> "Select Audio File"
                        }
                    )
                }

                if (selectedUri != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(fileName, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Duration: ${FormatUtils.formatDurationMs(durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Size: ${FormatUtils.formatBytes(originalSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (selectedUri != null) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    when {
                        toolId == ToolIds.VIDEO_COMPRESSOR -> {
                            Text("Output Resolution Preset", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(720 to "720p HD", 480 to "480p Balanced", 360 to "360p Small").forEach { (h, lbl) ->
                                    FilterChip(
                                        selected = targetVideoHeight == h,
                                        onClick = { targetVideoHeight = h },
                                        label = { Text(lbl, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        isTrimmer -> {
                            val startMs = (trimRange.start * durationMs).toLong()
                            val endMs = (trimRange.endInclusive * durationMs).toLong()
                            Text("Trim Range", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Start: ${FormatUtils.formatDurationMs(startMs)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "End: ${FormatUtils.formatDurationMs(endMs)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            RangeSlider(
                                value = trimRange,
                                onValueChange = { range ->
                                    if (range.endInclusive - range.start >= 0.03f) {
                                        trimRange = range
                                    }
                                },
                                valueRange = 0f..1f
                            )
                        }

                        else -> {
                            Text("Audio Export Format", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Exports hardware-accelerated AAC/M4A audio (universally playable across Android, iOS, and desktop players) via Android Media3 Transformer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    PrimaryActionButton(
                        text = if (isProcessing) "Processing with Media3…" else when (toolId) {
                            ToolIds.VIDEO_COMPRESSOR -> "Compress Video"
                            ToolIds.VIDEO_TRIMMER -> "Trim Video"
                            ToolIds.AUDIO_TRIMMER -> "Trim Audio"
                            ToolIds.VIDEO_TO_MP3 -> "Extract Audio"
                            else -> "Convert Audio"
                        },
                        icon = Icons.Outlined.Transform,
                        enabled = !isProcessing,
                        onClick = {
                            val uri = selectedUri ?: return@PrimaryActionButton
                            scope.launch {
                                isProcessing = true
                                errorMsg = null
                                exoPlayer.stop()
                                runCatching {
                                    when (toolId) {
                                        ToolIds.VIDEO_COMPRESSOR ->
                                            mediaService.compressVideo(uri, targetVideoHeight)
                                        ToolIds.VIDEO_TRIMMER ->
                                            mediaService.trimVideo(
                                                uri,
                                                (trimRange.start * durationMs).toLong(),
                                                (trimRange.endInclusive * durationMs).toLong()
                                            )
                                        ToolIds.AUDIO_TRIMMER ->
                                            mediaService.trimAudio(
                                                uri,
                                                (trimRange.start * durationMs).toLong(),
                                                (trimRange.endInclusive * durationMs).toLong()
                                            )
                                        ToolIds.VIDEO_TO_MP3 ->
                                            mediaService.extractOrConvertAudio(uri, "extracted_audio")
                                        ToolIds.MP3_CONVERTER ->
                                            mediaService.extractOrConvertAudio(uri, "portable_audio")
                                        else ->
                                            mediaService.extractOrConvertAudio(uri, "converted_audio")
                                    }
                                }.onSuccess { out ->
                                    result = out
                                    onRecordActivity("${tool?.name}: ${FormatUtils.formatBytes(out.sizeBytes)}")
                                }.onFailure { err ->
                                    errorMsg = err.localizedMessage ?: "Media processing failed on this device."
                                }
                                isProcessing = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_transform_button")
                    )
                }
            }

            if (isProcessing) {
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Transcoding on device… please keep this screen open.")
                    }
                }
            }

            if (errorMsg != null) {
                ErrorBannerCard(message = errorMsg!!)
            }

            result?.let { out ->
                BaluSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Export Ready", style = MaterialTheme.typography.titleMedium, color = SuccessGreen)
                        Text(
                            FormatUtils.formatBytes(out.sizeBytes),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        out.outputFile.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isAudioOutput) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                if (isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(out.outputFile)))
                                    exoPlayer.prepare()
                                    exoPlayer.play()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isPlaying) "Pause Audio Preview" else "Play Audio Preview")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryActionButton(
                            text = "Save to Downloads",
                            icon = Icons.Outlined.Download,
                            onClick = {
                                scope.launch {
                                    val res = FileUtils.saveFileToDownloads(
                                        context,
                                        out.outputFile,
                                        out.outputFile.name,
                                        out.mimeType
                                    )
                                    snackbarHostState.showSnackbar(
                                        res.getOrElse { it.localizedMessage ?: "Failed to save" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { FileUtils.shareFile(context, out.outputFile, out.mimeType, "Share Media") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share media", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
