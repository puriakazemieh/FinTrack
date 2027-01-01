package com.kazemieh.composeApp.navigation

import androidx.compose.runtime.Composable

internal const val CLOUD_BACKUP_HEADER = "DarabinBackup/1\n"

internal enum class CloudBackupTarget { Document, Folder, Share }
internal enum class CloudBackupResult { Saved, Failed }

internal data class CloudBackupDocuments(
    val folderName: String?,
    val busy: Boolean,
    val connect: () -> Unit,
    val disconnect: () -> Unit,
    val save: (CloudBackupTarget, String) -> Unit,
    val decrypt: suspend (String, String) -> String
)

internal data class BackupDocuments(
    val open: () -> Unit,
    val create: () -> Unit,
    val cloud: CloudBackupDocuments? = null
)

@Composable
internal expect fun rememberBackupDocuments(
    onRead: (String, String) -> Unit,
    generate: suspend () -> String,
    generateCloud: suspend () -> String,
    onReadFailed: () -> Unit,
    onWriteCompleted: (Boolean) -> Unit,
    onCloudResult: (CloudBackupResult) -> Unit
): BackupDocuments?
