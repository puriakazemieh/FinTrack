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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.kazemieh.designsystem.component.surface.ScreenHeader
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
    exportSheet: @Composable (onDismiss: () -> Unit) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val spacing = LocalSpacing.current
    val colors = LocalFintrackColors.current
    var pendingRestore by remember { mutableStateOf<Long?>(null) }
    var showExport by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is SyncEffect.ShowMessage -> {
                    SnackbarController.showMessage(UiText.DynamicString(effect.message))
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ScreenHeader(
                title = stringResource(Res.string.backup_restore_title),
                sub = stringResource(Res.string.backup_restore_subtitle),
                onBack = onBackClick
            )
        },
        containerColor = colors.bg0
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = spacing.pageInset),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            item { Spacer(modifier = Modifier.height(spacing.extraSmall)) }

            // Active Status Card
            item {
                ActiveStatusCard(
                    lastBackup = state.lastBackup,
                    txCount = state.stats?.transactionCount ?: 0,
                    sourceCount = state.stats?.sourceCount ?: 0,
                    assetCount = state.stats?.assetCount ?: 0,
                    onBackupNow = { viewModel.onIntent(SyncIntent.BackupNow) }
                )
            }

            // Backup Destinations
            item {
                SectionHeader(text = stringResource(Res.string.backup_destinations))
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackupDestinationItem(
                        title = stringResource(Res.string.backup_drive_title),
                        subtitle = stringResource(Res.string.backup_drive_desc),
                        icon = Icons.Default.Language,
                        color = FintrackGreen,
                        isActive = state.isGoogleDriveEnabled,
                        onToggle = { viewModel.onIntent(SyncIntent.ToggleGoogleDrive(it)) }
                    )
                    BackupDestinationItem(
                        title = stringResource(Res.string.backup_server_title),
                        subtitle = stringResource(Res.string.backup_server_desc),
                        icon = Icons.Outlined.Cloud,
                        color = FintrackBlue,
                        isActive = state.isServerSyncEnabled,
                        onToggle = { viewModel.onIntent(SyncIntent.ToggleServerSettings) }
                    )
                    BackupDestinationItem(
                        title = stringResource(Res.string.backup_local_title),
                        subtitle = stringResource(Res.string.backup_local_desc),
                        icon = Icons.Outlined.Description,
                        color = FintrackAmber,
                        isActive = false,
                        onToggle = null
                    )
                }
            }

            // Saved Backups
            item {
                SectionHeader(text = stringResource(Res.string.backup_saved_list))
            }

            items(state.history) { historyItem ->
                SavedBackupItem(
                    data = BackupItemData(
                        time = DateUtils.formatTimestamp(historyItem.timestamp),
                        type = historyItem.type.name,
                        size = "—",
                        records = historyItem.recordCount,
                        inserted = historyItem.insertedCount,
                        updated = historyItem.updatedCount
                    ),
                    onRestore = { pendingRestore = historyItem.timestamp }
                )
            }
            
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = spacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    ManualActionButton(
                        text = stringResource(Res.string.plan_export),
                        icon = Icons.Default.Backup,
                        modifier = Modifier.weight(1f),
                        onClick = { showExport = true }
                    )
                    ManualActionButton(
                        text = stringResource(Res.string.restore_server_action),
                        icon = Icons.Outlined.Restore,
                        modifier = Modifier.weight(1f),
                        onClick = { pendingRestore = 0L }
                    )
                }
            }
            
            item { Spacer(modifier = Modifier.height(spacing.large)) }
        }
    }

    pendingRestore?.let { timestamp ->
        SheetFrame(
            title = stringResource(Res.string.restore_server_action),
            onDismiss = { pendingRestore = null }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.medium)
            ) {
                FintrackCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                        Text(
                            stringResource(Res.string.backup_last_time, state.lastBackup),
                            color = colors.text
                        )
                        state.stats?.let { stats ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(Res.string.backup_stats_transactions), color = colors.text3)
                                Text(localizedInteger(stats.transactionCount), color = colors.text)
                            }
                        }
                    }
                }
                FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Error) {
                    Text(
                        stringResource(Res.string.restore_server_warning),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedButton(
                    onClick = { pendingRestore = null },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                ) { Text(stringResource(Res.string.dp_cancel)) }
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    enabled = !state.isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        if (pendingRestore != null) {
                            pendingRestore = null
                            viewModel.onIntent(SyncIntent.RestoreBackup(timestamp))
                        }
                    }
                ) { Text(stringResource(Res.string.backup_restore_btn)) }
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
            FintrackCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                Column {
                    ServerField(stringResource(Res.string.sync_server_url), url, !testing) {
                        url = it
                        tested = false
                    }
                    ServerField(stringResource(Res.string.sync_server_token), token, !testing, secret = true) {
                        token = it
                        tested = false
                    }
                }
            }
            FintrackCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.sync_server_enable), Modifier.weight(1f), color = colors.text)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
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
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.text2)
        androidx.compose.foundation.text.BasicTextField(
            value = value, onValueChange = onEdit, enabled = editable, singleLine = true,
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.text,
                textDirection = androidx.compose.ui.text.style.TextDirection.Ltr),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.text),
            visualTransformation = if (secret) PasswordVisualTransformation()
                else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = if (secret) androidx.compose.ui.text.input.KeyboardType.Password
                    else androidx.compose.ui.text.input.KeyboardType.Uri),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Icon(DesignIcons.ChevronRight, contentDescription = null,
                        modifier = Modifier.rotate(180f), tint = colors.text2)
                    field()
                }
            }
        )
    }
}

@Composable
fun ActiveStatusCard(
    lastBackup: String,
    txCount: Int,
    sourceCount: Int,
    assetCount: Int,
    onBackupNow: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    
    Column(
        Modifier.fillMaxWidth().background(surfaceColors.balanceSurface, MaterialTheme.shapes.large)
            .padding(LocalSpacing.current.pageInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(Res.string.backup_last_time, lastBackup),
            style = MaterialTheme.typography.titleLarge, color = surfaceColors.onBalance)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                txCount to Res.string.backup_stats_transactions,
                sourceCount to Res.string.backup_stats_sources,
                assetCount to Res.string.backup_stats_assets
            ).forEach { (count, label) ->
                Column(Modifier.weight(1f)) {
                    Text(localizedInteger(count), style = MaterialTheme.typography.headlineMedium,
                        color = surfaceColors.onBalance)
                    Text(stringResource(label), style = MaterialTheme.typography.bodySmall,
                        color = surfaceColors.onBalance)
                }
            }
        }
        Button(
            onClick = onBackupNow,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = surfaceColors.highlight, contentColor = surfaceColors.balanceSurface
            ),
            shape = MaterialTheme.shapes.medium
        ) { Text(stringResource(Res.string.backup_now)) }
    }
}

@Composable
fun BackupDestinationItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    isActive: Boolean,
    onToggle: ((Boolean) -> Unit)?
) {
    val surfaceColors = LocalFintrackColors.current
    FintrackCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(11.dp))
                    .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(15.dp))
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (isActive) {
                        Box(modifier = Modifier.size(6.dp).background(FintrackGreen, RoundedCornerShape(99.dp)))
                    }
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = surfaceColors.text3, fontSize = 13.sp)
            }
            
            if (onToggle != null) Switch(
                checked = isActive,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = surfaceColors.onAction,
                    checkedTrackColor = surfaceColors.action,
                    uncheckedThumbColor = surfaceColors.text2,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.scale(0.8f)
            )
        }
    }
}

@Composable
fun SavedBackupItem(data: BackupItemData, onRestore: () -> Unit) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(surfaceColors.cardSurface, RoundedCornerShape(11.dp))
            .border(1.dp, surfaceColors.border, RoundedCornerShape(11.dp))
            .padding(10.dp, 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(surfaceColors.cardSurface, RoundedCornerShape(10.dp))
                .border(1.dp, MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Backup, null, tint = FintrackGreen, modifier = Modifier.size(13.dp))
        }
        
        Column(modifier = Modifier.weight(1f)) {
            Text(data.time, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "${data.type} · ${data.size} · " + stringResource(Res.string.backup_records_count, data.records, data.inserted, data.updated),
                style = MaterialTheme.typography.bodySmall,
                color = surfaceColors.text3,
                fontSize = 12.sp
            )
        }
        
        TextButton(
            onClick = onRestore,
            modifier = Modifier.heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = surfaceColors.text)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.Restore, null, modifier = Modifier.size(11.dp))
                Text(stringResource(Res.string.backup_restore_btn), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ManualActionButton(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val surfaceColors = LocalFintrackColors.current
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = surfaceColors.cardSurface, contentColor = surfaceColors.text),
        border = androidx.compose.foundation.BorderStroke(1.dp, surfaceColors.strongBorder),
        shape = RoundedCornerShape(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, modifier = Modifier.size(15.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SectionHeader(text: String) {
    val surfaceColors = LocalFintrackColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = surfaceColors.text2,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
    )
}

data class BackupItemData(val time: String, val type: String, val size: String, val records: Int, val inserted: Int, val updated: Int)
