package com.kazemieh.composeApp.navigation

import androidx.compose.runtime.Composable

@Composable
internal actual fun rememberBackupDocuments(
    onRead: (String, String) -> Unit,
    generate: suspend () -> String,
    onReadFailed: () -> Unit,
    onWriteCompleted: (Boolean) -> Unit
): BackupDocuments? = null
