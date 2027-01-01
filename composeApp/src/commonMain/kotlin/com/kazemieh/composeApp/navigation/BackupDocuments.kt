package com.kazemieh.composeApp.navigation

import androidx.compose.runtime.Composable

internal data class BackupDocuments(val open: () -> Unit, val create: () -> Unit)

@Composable
internal expect fun rememberBackupDocuments(
    onRead: (String, String) -> Unit,
    generate: suspend () -> String,
    onReadFailed: () -> Unit,
    onWriteCompleted: (Boolean) -> Unit
): BackupDocuments?
