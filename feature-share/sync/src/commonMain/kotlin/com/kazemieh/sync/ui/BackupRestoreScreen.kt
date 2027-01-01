package com.kazemieh.sync.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.rotate
import com.kazemieh.designsystem.component.surface.DesignEffects
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.localizedInteger
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.HeaderIcon
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.RecordSwitch
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.common.model.SyncHistory
import com.kazemieh.common.model.SyncResultStatus
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.model.UiText
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    viewModel: SyncViewModel = koinViewModel(),
    onBackClick: () -> Unit,
    exportSheet: @Composable (onDismiss: () -> Unit) -> Unit = {},
    localBackup: (() -> Unit)? = null,
    localRestore: (() -> Unit)? = null,
    lastLocalBackup: String? = null,
    localFileBusy: Boolean = false
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val spacing = LocalSpacing.current
    val colors = LocalFintrackColors.current
    var pendingRestore by remember { mutableStateOf(false) }
    var historyRecord by remember { mutableStateOf<SyncHistory?>(null) }
    var showActions by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    val openServer = { viewModel.onIntent(SyncIntent.ToggleServerSettings) }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is SyncEffect.ShowMessage -> {
                    SnackbarController.showMessage(UiText.DynamicString(effect.message))
                }
            }
        }
    }

    FintrackScreen(
        title = stringResource(Res.string.settings_backup_title),
        onBack = onBackClick,
        trailingContent = {
            Box {
                HeaderIcon(DesignIcons.Ellipsis, stringResource(Res.string.settings_more)) { showActions = true }
                DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                    DropdownMenuItem(text = { Text(stringResource(Res.string.plan_export)) }, onClick = {
                        showActions = false
                        showExport = true
                    })
                    if (localRestore != null) {
                        DropdownMenuItem(text = { Text(stringResource(Res.string.restore_server_action)) }, onClick = {
                            showActions = false
                            pendingRestore = true
                        })
                        DropdownMenuItem(text = { Text(stringResource(Res.string.sync_server_enable)) }, onClick = {
                            showActions = false
                            viewModel.onIntent(SyncIntent.BackupNow)
                        })
                    }
                    DropdownMenuItem(text = { Text(stringResource(Res.string.plan_server)) }, onClick = {
                        showActions = false
                        openServer()
                    })
                }
            }
        }
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = spacing.pageInset)) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item { BackupStatus(state, lastLocalBackup) }
                item {
                    RecordGroup(inset = false) {
                        RecordSwitch(stringResource(Res.string.settings_backup_google), state.isGoogleDriveEnabled) {
                            viewModel.onIntent(SyncIntent.ToggleGoogleDrive(it))
                        }
                        RecordSwitch(stringResource(Res.string.sync_server_enable), state.isServerSyncEnabled) { openServer() }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(Res.string.settings_backup_history), Modifier.weight(1f),
                            fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.text)
                        TextButton(onClick = openServer) { Text(stringResource(Res.string.plan_server)) }
                    }
                }
                item {
                    RecordGroup {
                        if (state.history.isEmpty()) {
                            Text(stringResource(Res.string.settings_backup_empty), Modifier.padding(vertical = 14.dp),
                                color = colors.text2, style = MaterialTheme.typography.bodyMedium)
                        }
                        state.history.forEach { record ->
                            BackupHistoryRow(record) { historyRecord = record }
                        }
                    }
                }
                item {
                    Button(
                        onClick = localRestore ?: { pendingRestore = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                        enabled = !state.isLoading && !localFileBusy,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentSoft, contentColor = colors.accentDeep)
                    ) { Text(stringResource(if (localRestore != null) Res.string.settings_restore_file
                        else Res.string.restore_server_action), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                }
            }
            FintrackButton(
                stringResource(Res.string.settings_backup_create),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).heightIn(min = 54.dp),
                enabled = !state.isLoading && !localFileBusy,
                onClick = localBackup ?: { viewModel.onIntent(SyncIntent.BackupNow) }
            )
        }
    }

    if (pendingRestore) {
        SheetFrame(
            title = stringResource(Res.string.settings_restore_title),
            onDismiss = { pendingRestore = false },
            closeAtEnd = true
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RecordGroup {
                    RecordRow(stringResource(Res.string.settings_backup_latest)) {
                        FintrackBodyMediumText(state.lastBackup)
                    }
                    state.stats?.let { stats ->
                        RecordRow(stringResource(Res.string.backup_stats_transactions)) {
                            FintrackBodyMediumText(localizedInteger(stats.transactionCount))
                        }
                    }
                }
                FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Error) {
                    Text(stringResource(Res.string.restore_server_warning), color = MaterialTheme.colorScheme.onErrorContainer)
                }
                Button(
                    onClick = { pendingRestore = false },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cardSurface, contentColor = colors.text)
                ) { Text(stringResource(Res.string.dp_cancel)) }
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.destructiveAction,
                        contentColor = Color.White),
                    onClick = {
                        pendingRestore = false
                        viewModel.onIntent(SyncIntent.RestoreBackup(0L))
                    }
                ) { Text(stringResource(Res.string.backup_restore_btn)) }
            }
        }
    }

    historyRecord?.let { record ->
        SheetFrame(
            title = stringResource(Res.string.settings_backup_history),
            sub = localizedDigits(DateUtils.formatTimestamp(record.timestamp)),
            onDismiss = { historyRecord = null },
            closeAtEnd = true
        ) {
            RecordGroup {
                RecordRow(stringResource(Res.string.backup_stats_transactions)) {
                    FintrackBodyMediumText(localizedInteger(record.recordCount))
                }
                RecordRow(stringResource(Res.string.settings_backup_status)) {
                    FintrackBodyMediumText(stringResource(
                        if (record.status == SyncResultStatus.SUCCESS) Res.string.settings_backup_success
                        else Res.string.settings_backup_failed))
                }
            }
        }
    }

    if (showExport) {
        exportSheet { showExport = false }
    }

    if (state.showServerSettings) {
        ServerConfigSheet(
            initialUrl = state.serverUrl,
            initialToken = state.serverToken,
            testing = state.testing, connectionOk = state.connectionOk,
            onTest = { url, token -> viewModel.onIntent(SyncIntent.TestConnection(url, token)) },
            initialEnabled = state.isServerSyncEnabled,
            onSave = { url, token, enabled ->
                viewModel.onIntent(SyncIntent.SaveServerConfig(url, token, enabled))
            },
            onDismiss = { viewModel.onIntent(SyncIntent.ToggleServerSettings) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerConfigSheet(
    initialUrl: String,
    initialToken: String,
    testing: Boolean, connectionOk: Boolean?, onTest: (String, String) -> Unit,
    initialEnabled: Boolean,
    onSave: (String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFintrackColors.current
    var url by remember { mutableStateOf(initialUrl) }
    var token by remember { mutableStateOf(initialToken) }
    var enabled by remember { mutableStateOf(initialEnabled) }

    var tested by remember { mutableStateOf(false) }
    val valid = url.trim().startsWith("https://", ignoreCase = true) && token.isNotBlank()
    SheetFrame(title = stringResource(Res.string.plan_server), onDismiss = onDismiss,
        closeAtEnd = true,
        trailingContent = {
            TextButton(onClick = { onSave(url.trim(), token.trim(), enabled) },
                enabled = !testing && (!enabled || (url.isNotBlank() && token.isNotBlank()))) {
                Text(stringResource(Res.string.action_save))
            }
        },
        primaryButtonText = stringResource(Res.string.plan_test),
        primaryEnabled = valid && !testing,
        onPrimaryClick = { tested = true; onTest(url, token) }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RecordGroup {
                ServerField(stringResource(Res.string.sync_server_url), url, !testing) {
                    url = it
                    tested = false
                }
                ServerField(stringResource(Res.string.sync_server_token), token, !testing, secret = true) {
                    token = it
                    tested = false
                }
            }
            RecordGroup(inset = false) {
                RecordSwitch(stringResource(Res.string.sync_server_enable), enabled) { enabled = it }
            }
            if (testing) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (tested && connectionOk != null) Text(stringResource(
                if (connectionOk) Res.string.plan_connected else Res.string.plan_unavailable))
            if (!valid && (url.isNotBlank() || token.isNotBlank())) Text(stringResource(Res.string.sync_server_hint), style = MaterialTheme.typography.bodySmall, color = colors.text2)
        }
    }
}

@Composable
private fun ServerField(label: String, value: String, editable: Boolean, secret: Boolean = false,
    onEdit: (String) -> Unit) {
    val colors = LocalFintrackColors.current
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    RecordRow(label, onClick = if (editable) { { focus.requestFocus(); keyboard?.show() } } else null) {
        androidx.compose.foundation.text.BasicTextField(
            value = value, onValueChange = onEdit, enabled = editable, singleLine = true,
            modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.text,
                textDirection = androidx.compose.ui.text.style.TextDirection.Ltr,
                textAlign = androidx.compose.ui.text.style.TextAlign.Left),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
            visualTransformation = if (secret) PasswordVisualTransformation()
                else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = if (secret) androidx.compose.ui.text.input.KeyboardType.Password
                    else androidx.compose.ui.text.input.KeyboardType.Uri),
        )
    }
}

@Composable
private fun BackupStatus(state: SyncState, lastLocalBackup: String?) {
    val colors = LocalFintrackColors.current
    Column(
        Modifier.fillMaxWidth().background(colors.balanceSurface, RoundedCornerShape(22.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(if (lastLocalBackup != null) Res.string.settings_backup_latest_local
                else Res.string.settings_backup_latest), Modifier.weight(1f),
                fontSize = 14.sp, color = colors.onBalance)
            Icon(DesignIcons.Database, null, Modifier.size(22.dp), tint = colors.onBalance)
        }
        val backupDate = lastLocalBackup ?: if (state.lastSyncTimestamp > 0L) {
            localizedDigits(DateUtils.formatTimestamp(state.lastSyncTimestamp))
        } else state.lastBackup
        Text(backupDate, style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold, color = colors.onBalance)
        val count = state.stats?.transactionCount ?: 0
        Text(localizedInteger(count) + " " + stringResource(Res.string.backup_stats_transactions),
            style = MaterialTheme.typography.bodyMedium, color = colors.onBalance)
    }
}

@Composable
private fun BackupHistoryRow(record: SyncHistory, onOpen: () -> Unit) {
    val colors = LocalFintrackColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 62.dp).clickable(onClick = onOpen),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).background(colors.accentSoft, RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center) {
            Icon(DesignIcons.FileText, null, Modifier.size(19.dp), tint = colors.accent)
        }
        Column(Modifier.weight(1f)) {
            Text(localizedDigits(DateUtils.formatTimestamp(record.timestamp)),
                fontWeight = FontWeight.SemiBold, color = colors.text)
            Text(stringResource(if (record.status == SyncResultStatus.SUCCESS)
                Res.string.settings_backup_success else Res.string.settings_backup_failed),
                style = MaterialTheme.typography.bodySmall, color = colors.text2)
        }
        Icon(DesignIcons.ChevronRight, null, Modifier.size(17.dp), tint = colors.text2)
    }
}
