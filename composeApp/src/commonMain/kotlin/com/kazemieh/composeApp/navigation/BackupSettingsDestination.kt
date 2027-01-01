@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kazemieh.composeApp.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.backup_export.BackupFileInfo
import com.kazemieh.backup_export.BackupManager
import com.kazemieh.backup_export.ui.ExportSheet
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.sync.ui.BackupRestoreScreen
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock

private data class BackupPreview(val name: String, val content: String, val info: BackupFileInfo, val encrypted: Boolean)
private const val LAST_LOCAL_BACKUP = "pref_last_local_backup_timestamp"

@Composable
internal fun BackupSettingsDestination(onBack: () -> Unit) {
    val backup = koinInject<BackupManager>()
    val preferences = koinInject<PreferenceUseCases>()
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<BackupPreview?>(null) }
    var cloudFile by remember { mutableStateOf<Pair<String, String>?>(null) }
    var cloudTarget by remember { mutableStateOf<CloudBackupTarget?>(null) }
    var cloudPasswordError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var lastBackup by remember { mutableStateOf(preferences.getStringPreference(LAST_LOCAL_BACKUP, "").toLongOrNull()) }
    val documents = rememberBackupDocuments(
        onRead = { name, content ->
            if (content.startsWith(CLOUD_BACKUP_HEADER)) {
                cloudPasswordError = false
                cloudFile = name to content
            } else scope.launch {
                busy = true
                try {
                    val info = withContext(Dispatchers.Default) { backup.preview(content) }
                    pending = BackupPreview(name, content, info, encrypted = true)
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    SnackbarController.showMessage(UiText.StringResourceText(Res.string.backup_restore_failed))
                } finally {
                    busy = false
                }
            }
        },
        generate = { backup.exportToJson() },
        generateCloud = { backup.exportToJson(encrypt = false) },
        onReadFailed = {
            scope.launch { SnackbarController.showMessage(UiText.StringResourceText(Res.string.backup_restore_failed)) }
        },
        onWriteCompleted = { success ->
            scope.launch {
                if (success) {
                    val savedTime = Clock.System.now().toEpochMilliseconds()
                    preferences.setStringPreference(LAST_LOCAL_BACKUP, savedTime.toString())
                    lastBackup = savedTime
                }
                SnackbarController.showMessage(
                    if (success) UiText.StringResourceText(Res.string.settings_backup_saved)
                    else UiText.StringResourceText(Res.string.backup_export_failed, listOf("JSON"))
                )
            }
        },
        onCloudResult = { result ->
            scope.launch {
                SnackbarController.showMessage(UiText.StringResourceText(
                    if (result == CloudBackupResult.Saved) Res.string.cloud_backup_written
                    else Res.string.cloud_backup_failed
                ))
            }
        }
    )
    val cloud = documents?.cloud
    BackupRestoreScreen(
        onBackClick = onBack,
        exportSheet = { onDismiss -> ExportSheet(onClose = onDismiss) },
        localBackup = documents?.create,
        localRestore = documents?.open,
        lastLocalBackup = lastBackup?.let { localizedDigits(DateUtils.formatTimestamp(it)) },
        localFileBusy = busy || cloud?.busy == true,
        cloudBackup = {
            if (cloud != null) CloudBackupActions(cloud, busy) { cloudTarget = it }
        }
    )
    if (cloud != null) {
        cloudTarget?.let { target ->
            CloudBackupPassword(
                creating = true,
                busy = false,
                error = false,
                onDismiss = { cloudTarget = null },
                onConfirm = { password ->
                    cloudTarget = null
                    cloud.save(target, password)
                }
            )
        }
        cloudFile?.let { (name, content) ->
            CloudBackupPassword(
                creating = false,
                busy = busy,
                error = cloudPasswordError,
                onDismiss = { if (!busy) cloudFile = null },
                onConfirm = { password ->
                    if (!busy) {
                        busy = true
                        cloudPasswordError = false
                        scope.launch {
                            try {
                                val plain = cloud.decrypt(content, password)
                                val info = withContext(Dispatchers.Default) { backup.preview(plain, encrypted = false) }
                                pending = BackupPreview(name, plain, info, encrypted = false)
                                cloudFile = null
                            } catch (cancel: CancellationException) {
                                throw cancel
                            } catch (_: Exception) {
                                cloudPasswordError = true
                            } finally {
                                busy = false
                            }
                        }
                    }
                }
            )
        }
    } else if (cloudFile != null) {
        LaunchedEffect(cloudFile) {
            cloudFile = null
            SnackbarController.showMessage(UiText.StringResourceText(Res.string.cloud_backup_unavailable))
        }
    }
    pending?.let { preview ->
        SheetFrame(
            title = stringResource(Res.string.settings_restore_title),
            sub = preview.name,
            onDismiss = { pending = null },
            closeAtEnd = true,
            primaryButtonText = stringResource(Res.string.settings_restore_replace),
            destructivePrimary = true,
            onPrimaryClick = {
                if (!busy) {
                    pending = null
                    busy = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.Default) { backup.importFromJson(preview.content, encrypted = preview.encrypted) }
                            SnackbarController.showMessage(UiText.StringResourceText(Res.string.backup_restore_success))
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (_: Exception) {
                            SnackbarController.showMessage(UiText.StringResourceText(Res.string.backup_restore_failed))
                        } finally {
                            busy = false
                        }
                    }
                }
            },
            secondaryButtonText = stringResource(Res.string.dp_cancel),
            onSecondaryClick = { pending = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RecordGroup {
                    RecordRow(stringResource(Res.string.settings_restore_version)) {
                        FintrackBodyMediumText(localizedDigits(DateUtils.formatTimestamp(preview.info.timestamp)), maxLines = 2)
                    }
                    RecordRow(stringResource(Res.string.backup_stats_transactions)) {
                        FintrackBodyMediumText(localizedInteger(preview.info.transactionCount))
                    }
                }
                FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Error) {
                    FintrackBodyMediumText(stringResource(Res.string.settings_restore_file_warning),
                        color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
    }
}
