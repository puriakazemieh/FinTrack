package com.kazemieh.composeApp.navigation

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal actual fun rememberBackupDocuments(
    onRead: (String, String) -> Unit,
    generate: suspend () -> String,
    onReadFailed: () -> Unit,
    onWriteCompleted: (Boolean) -> Unit
): BackupDocuments? {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val read = rememberUpdatedState(onRead)
    val generateContent = rememberUpdatedState(generate)
    val readFailed = rememberUpdatedState(onReadFailed)
    val writeCompleted = rememberUpdatedState(onWriteCompleted)
    val openDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val document = withContext(Dispatchers.IO) {
                    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else "" }.orEmpty()
                    val content = checkNotNull(resolver.openInputStream(uri)).bufferedReader().use { reader ->
                        val buffer = CharArray(8_192)
                        buildString {
                            while (true) {
                                val count = reader.read(buffer)
                                if (count < 0) break
                                require(length <= MAX_BACKUP_CHARS - count)
                                appendRange(buffer, 0, count)
                            }
                        }
                    }
                    name to content
                }
                read.value(document.first, document.second)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                readFailed.value()
            }
        }
    }
    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            try {
                val content = withContext(Dispatchers.Default) { generateContent.value() }
                withContext(Dispatchers.IO) {
                    checkNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(content) }
                }
                writeCompleted.value(true)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                writeCompleted.value(false)
            }
        }
    }
    return BackupDocuments(
        open = { openDocument.launch(arrayOf("*/*")) },
        create = { createDocument.launch("Darabin-${System.currentTimeMillis()}.backup") }
    )
}

private const val MAX_BACKUP_CHARS = 64 * 1024 * 1024
