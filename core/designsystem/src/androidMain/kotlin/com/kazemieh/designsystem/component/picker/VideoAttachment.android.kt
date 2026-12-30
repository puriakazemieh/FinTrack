package com.kazemieh.designsystem.component.picker

import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import com.kazemieh.common.isReceiptVideo
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.io.File
import java.io.IOException

private const val MAX_VIDEO_BYTES = 20 * 1024 * 1024

@Composable
actual fun VideoAttachment(bytes: ByteArray?, onChange: ((ByteArray?) -> Unit)?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var failed by remember(bytes) { mutableStateOf(false) }
    var playing by remember(bytes) { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null || onChange == null) return@rememberLauncherForActivityResult
        scope.launch {
            loading = true
            val video = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { file ->
                        if (file.length !in 12L..MAX_VIDEO_BYTES.toLong()) return@use null
                        val data = ByteArray(file.length.toInt())
                        java.io.DataInputStream(file.createInputStream()).use { it.readFully(data) }
                        data.takeIf { it.isReceiptVideo() }
                    }
                } catch (_: IOException) {
                    null
                } catch (_: SecurityException) {
                    null
                }
            }
            loading = false
            failed = video == null
            if (video != null) onChange(video)
        }
    }
    Column {
        if (bytes == null && onChange != null) {
            RecordRow(stringResource(Res.string.entry_video_label), onClick = if (loading) null else ({
                failed = false
                picker.launch("video/mp4")
            })) {
                Text(stringResource(Res.string.entry_video), fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold, color = LocalFintrackColors.current.text)
            }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    failed = false
                    if (bytes == null) picker.launch("video/mp4") else playing = true
                },
                enabled = !loading,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.VideoLibrary, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (bytes == null) Res.string.entry_video else Res.string.entry_play_video))
            }
            if (bytes != null && onChange != null) {
                TextButton(onClick = { onChange(null) }) {
                    Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (failed) Text(
            stringResource(if (bytes == null) Res.string.entry_video_error else Res.string.entry_video_unavailable),
            color = MaterialTheme.colorScheme.error
        )
    }
    if (playing && bytes != null) {
        val bringIntoView = remember { BringIntoViewRequester() }
        Column(Modifier.fillMaxWidth().bringIntoViewRequester(bringIntoView)) {
            var path by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(bytes) {
                var temp: File? = null
                try {
                    withContext(Dispatchers.IO) {
                        temp = File.createTempFile("receipt-", ".mp4", context.cacheDir)
                        temp?.writeBytes(bytes)
                    }
                    path = temp?.absolutePath
                    withFrameNanos { }
                    bringIntoView.bringIntoView()
                    kotlinx.coroutines.awaitCancellation()
                } catch (_: IOException) {
                    playing = false
                    failed = true
                } finally {
                    temp?.delete()
                }
            }
            path?.let { videoPath ->
                AndroidView(
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setMediaController(MediaController(ctx))
                            setOnErrorListener { _, _, _ ->
                                failed = true
                                playing = false
                                true
                            }
                            setVideoPath(videoPath)
                            start()
                        }
                    },
                    onRelease = { it.stopPlayback() }
                )
            }
            TextButton(onClick = { playing = false }) { Text(stringResource(Res.string.a11y_close)) }
        }
    }
}
