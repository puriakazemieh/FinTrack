@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kazemieh.composeApp.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackInlineFeedback
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CloudBackupActions(
    cloud: CloudBackupDocuments,
    busy: Boolean,
    onSave: (CloudBackupTarget) -> Unit
) {
    val enabled = !busy && !cloud.busy
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column {
        RecordRow(
            stringResource(Res.string.cloud_backup_title),
            onClick = if (enabled) ({ expanded = !expanded }) else null
        ) {
            cloud.folderName?.let { FintrackBodyMediumText(it, maxLines = 1) }
        }
        if (expanded) {
            FintrackBodyMediumText(
                stringResource(Res.string.cloud_backup_providers),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            RecordRow(stringResource(Res.string.cloud_backup_connect), onClick = cloud.connect.takeIf { enabled }) {
                cloud.folderName?.let { FintrackBodyMediumText(it, maxLines = 1) }
            }
            if (cloud.folderName != null) {
                RecordRow(stringResource(Res.string.cloud_backup_save_folder),
                    onClick = if (enabled) ({ onSave(CloudBackupTarget.Folder) }) else null) {}
                RecordRow(stringResource(Res.string.cloud_backup_disconnect),
                    onClick = cloud.disconnect.takeIf { enabled }) {}
            }
            RecordRow(stringResource(Res.string.cloud_backup_choose), onClick =
                if (enabled) ({ onSave(CloudBackupTarget.Document) }) else null) {}
            RecordRow(stringResource(Res.string.cloud_backup_share), onClick =
                if (enabled) ({ onSave(CloudBackupTarget.Share) }) else null) {}
        }
    }
}

@Composable
internal fun CloudBackupPassword(
    creating: Boolean,
    busy: Boolean,
    error: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var repeatedPassword by remember { mutableStateOf("") }
    SheetFrame(
        title = stringResource(if (creating) Res.string.cloud_backup_password_title else Res.string.cloud_backup_unlock),
        onDismiss = onDismiss,
        closeAtEnd = true,
        primaryButtonText = stringResource(if (creating) Res.string.cloud_backup_continue else Res.string.cloud_backup_preview),
        primaryEnabled = !busy && password.length >= 12 && (!creating || password == repeatedPassword),
        onPrimaryClick = { onConfirm(password) },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (creating) FintrackBodyMediumText(stringResource(Res.string.cloud_backup_password_hint))
            CloudPasswordField(Res.string.cloud_backup_password, password, busy) {
                password = it
            }
            if (creating) CloudPasswordField(Res.string.cloud_backup_repeat, repeatedPassword, busy) {
                repeatedPassword = it
            }
            if (creating && repeatedPassword.isNotEmpty() && repeatedPassword != password) {
                FintrackInlineFeedback(stringResource(Res.string.cloud_backup_mismatch), isError = true)
            }
            if (error) FintrackInlineFeedback(stringResource(Res.string.cloud_backup_invalid), isError = true)
        }
    }
}

@Composable
private fun CloudPasswordField(
    label: org.jetbrains.compose.resources.StringResource,
    value: String,
    busy: Boolean,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 256) onChange(it) },
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = !busy,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
    )
}
