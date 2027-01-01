package com.kazemieh.composeApp.navigation

import android.content.ClipData
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MIME = "application/octet-stream"
private const val URI_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
private const val FOLDER_URI = "folder_uri"
private const val FOLDER_NAME = "folder_name"

@Composable
internal fun rememberCloudBackupDocuments(
    generate: suspend () -> String,
    onResult: (CloudBackupResult) -> Unit
): CloudBackupDocuments {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val prefs = remember(context) { context.getSharedPreferences("cloud_backup", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val generateContent by rememberUpdatedState(generate)
    val result by rememberUpdatedState(onResult)
    var folder by remember(prefs) {
        mutableStateOf(prefs.getString(FOLDER_URI, null)?.let(Uri::parse)?.takeIf { uri ->
            resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission && it.isWritePermission }
        })
    }
    var folderName by remember(prefs) { mutableStateOf(folder?.let { prefs.getString(FOLDER_NAME, null) }) }
    var pendingContent by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun changeFolder(uri: Uri?, name: String?) {
        val old = folder
        prefs.edit().putString(FOLDER_URI, uri?.toString()).putString(FOLDER_NAME, name).apply()
        folder = uri
        folderName = name
        if (old != null && old != uri) {
            runCatching { resolver.releasePersistableUriPermission(old, URI_FLAGS) }
        }
    }

    val connect = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val name = withContext(Dispatchers.IO) {
                    val document = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
                    val columns = arrayOf(OpenableColumns.DISPLAY_NAME, DocumentsContract.Document.COLUMN_FLAGS)
                    val label = checkNotNull(resolver.query(document, columns, null, null, null)).use { cursor ->
                        check(cursor.moveToFirst() && cursor.getInt(1) and DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE != 0)
                        checkNotNull(cursor.getString(0))
                    }
                    resolver.takePersistableUriPermission(uri, URI_FLAGS)
                    label
                }
                changeFolder(uri, name)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                result(CloudBackupResult.Failed)
            } finally {
                busy = false
            }
        }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME)) { uri ->
        val content = pendingContent
        pendingContent = null
        if (uri == null) {
            busy = false
        } else scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (content == null) {
                        runCatching { DocumentsContract.deleteDocument(resolver, uri) }
                        error("Pending backup unavailable")
                    }
                    resolver.writeNewBackup(uri, content)
                }
                result(CloudBackupResult.Saved)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                result(CloudBackupResult.Failed)
            } finally {
                busy = false
            }
        }
    }

    return CloudBackupDocuments(
        folderName = folderName,
        busy = busy,
        connect = {
            if (!busy) runCatching { connect.launch(folder) }.onFailure { result(CloudBackupResult.Failed) }
        },
        disconnect = { if (!busy) changeFolder(null, null) },
        save = { target, password ->
            if (!busy) {
                busy = true
                scope.launch {
                    var waitingForPicker = false
                    try {
                        val content = withContext(Dispatchers.Default) {
                            CloudBackupCipher.encrypt(generateContent(), password)
                        }
                        val fileName = "Darabin-" + System.currentTimeMillis() + ".backup"
                        when (target) {
                            CloudBackupTarget.Document -> {
                                pendingContent = content
                                create.launch(fileName)
                                waitingForPicker = true
                            }
                            CloudBackupTarget.Folder -> {
                                val uri = checkNotNull(folder)
                                withContext(Dispatchers.IO) {
                                    val parent = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
                                    val created = checkNotNull(DocumentsContract.createDocument(resolver, parent, MIME, fileName))
                                    resolver.writeNewBackup(created, content)
                                }
                                result(CloudBackupResult.Saved)
                            }
                            CloudBackupTarget.Share -> {
                                val uri = withContext(Dispatchers.IO) { createSharedBackup(context, fileName, content) }
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = MIME
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    clipData = ClipData.newRawUri(fileName, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(send, null))
                            }
                        }
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        result(CloudBackupResult.Failed)
                    } finally {
                        if (!waitingForPicker) {
                            pendingContent = null
                            busy = false
                        }
                    }
                }
            }
        },
        decrypt = { content, password ->
            withContext(Dispatchers.Default) { CloudBackupCipher.decrypt(content, password) }
        }
    )
}

private fun ContentResolver.writeNewBackup(uri: Uri, content: String) {
    try {
        checkNotNull(openOutputStream(uri, "wt")).bufferedWriter().use { it.write(content) }
    } catch (failure: Exception) {
        runCatching { DocumentsContract.deleteDocument(this, uri) }
        throw failure
    }
}

private fun createSharedBackup(context: Context, name: String, content: String): Uri {
    val directory = File(context.cacheDir, "cloud_backups").apply { mkdirs() }
    val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000
    directory.listFiles()?.filter { it.isFile && it.lastModified() < cutoff }?.forEach { it.delete() }
    val file = File(directory, name)
    file.writeText(content)
    return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
}
