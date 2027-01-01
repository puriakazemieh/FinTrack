package com.kazemieh.notes.ui.edit

import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.domain.usecase.ObserveMostUsedTagsUseCase
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.model.Tag
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.PlatformBackHandler
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NoteEditScreen(
    viewModel: NoteEditViewModel = koinViewModel(),
    noteId: Long,
    onBack: () -> Unit
) {
    LaunchedEffect(noteId) {
        viewModel.onIntent(NoteEditIntent.LoadNote(noteId))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                NoteEditEffect.SaveSuccess, NoteEditEffect.DeleteSuccess -> onBack()
                is NoteEditEffect.ShowError -> {}
            }
        }
    }

    FintrackScreen(
        onBack = onBack
    ) {
        NoteEditContent(
            viewModel = viewModel,
            onBack = onBack,
            noteId = noteId
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NoteEditContent(
    viewModel: NoteEditViewModel,
    onBack: () -> Unit,
    noteId: Long
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val observeMostUsedTags = koinInject<ObserveMostUsedTagsUseCase>()
    val mostUsedTags by remember(observeMostUsedTags) { observeMostUsedTags() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showTagSheet by remember { mutableStateOf(false) }
    val showDatePicker = remember { mutableStateOf(false) }
    val showTimePicker = remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember(noteId) { mutableStateOf(false) }
    var pendingReminderDate by remember { mutableStateOf<Long?>(null) }

    val canSave = !state.isUnavailable && !state.isUnlockRequired && (noteId == 0L || state.id == noteId)
    val requestClose: () -> Unit = {
        if (viewModel.hasUnsavedChanges()) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    PlatformBackHandler(
        enabled = !showDiscardDialog && !showDeleteDialog && !showTagSheet && !showDatePicker.value && !showTimePicker.value,
        onBack = requestClose
    )

    val pickerColors = FinTrackPickerColors.rainbow()
    val swatchColors = pickerColors.map { it.color }
    val optional = stringResource(Res.string.label_optional)
    val tz = TimeZone.currentSystemDefault()

    AddFrame(
        title = if (noteId == 0L) stringResource(Res.string.add_note) else stringResource(Res.string.edit_note),
        primaryLabel = stringResource(Res.string.save_),
        primaryEnabled = canSave,
        isLoading = state.isLoading,
        feedbackText = state.loadError?.asString(),
        trailingContent = {
            if (noteId > 0L && canSave && !state.isLoading) {
                RecordActionsMenu(
                    name = state.title.ifBlank { stringResource(Res.string.edit_note) },
                    onDelete = { showDeleteDialog = true }
                )
            }
        },
        onPrimaryClick = { viewModel.onIntent(NoteEditIntent.OnSave) },
        onClose = requestClose,
        showHero = false,
        showBottomBar = true,
        preventSwipeDismiss = false,
        horizontalPadding = 12.dp
    ) {
        if (state.isUnavailable) return@AddFrame
        if (state.isUnlockRequired) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = LocalFintrackColors.current.text2,
                    modifier = Modifier.size(48.dp)
                )
                FintrackBodyMediumText(
                    text = stringResource(Res.string.note_locked_gate_message),
                    color = LocalFintrackColors.current.text2
                )
                FintrackButton(
                    text = stringResource(Res.string.note_unlock_action),
                    onClick = { viewModel.onIntent(NoteEditIntent.UnlockNote) }
                )
            }
            return@AddFrame
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick-action header keeping pin, lock, and color immediately reachable beside Save.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToggleButton(
                    icon = Icons.Default.PushPin,
                    active = state.isPinned,
                    onClick = { viewModel.onIntent(NoteEditIntent.OnTogglePin) },
                    text = if (state.isPinned) stringResource(Res.string.label_pin_active) else stringResource(Res.string.label_pin_inactive),
                    modifier = Modifier.weight(1f)
                )
                ToggleButton(
                    icon = if (state.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    active = state.isLocked,
                    onClick = { viewModel.onIntent(NoteEditIntent.OnToggleLock) },
                    text = if (state.isLocked) stringResource(Res.string.label_lock_active) else stringResource(Res.string.label_lock_inactive),
                    modifier = Modifier.weight(1f)
                )
                ToggleButton(
                    icon = Icons.Default.Palette,
                    active = showColorPicker,
                    onClick = { showColorPicker = !showColorPicker },
                    text = stringResource(Res.string.note_sort_color),
                    modifier = Modifier.weight(0.8f)
                )
            }

            if (showColorPicker) {
                ColorSwatches(
                    colors = swatchColors,
                    pickedIndex = swatchColors.indexOfFirst { it.value.toLong() == state.color },
                    onColorPick = {
                        viewModel.onIntent(NoteEditIntent.OnColorChanged(swatchColors[it].value.toLong()))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            TitledField(
                label = stringResource(Res.string.label_title),
                value = state.title,
                onValueChange = { viewModel.onIntent(NoteEditIntent.OnTitleChanged(it)) },
                placeholder = stringResource(Res.string.note_title_hint)
            )

            MarkdownNoteField(
                value = state.content,
                onValueChange = { viewModel.onIntent(NoteEditIntent.OnContentChanged(it)) },
                placeholder = stringResource(Res.string.note_content_hint),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionContainer(
                    title = stringResource(Res.string.tags),
                    onAddClick = { showTagSheet = true },
                    addLabel = stringResource(Res.string.btn_add_tag)
                ) {
                    state.selectedTags.forEach { tag ->
                        val color = pickerColors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue
                        RemovableChip(
                            label = stringResource(Res.string.label_tag_prefix, tag.name),
                            color = color,
                            onRemove = {
                                viewModel.onIntent(NoteEditIntent.OnTagsChanged(state.selectedTags.filter { it.id != tag.id }))
                            }
                        )
                    }
                }

                RecordQuickChoices(
                    items = mostUsedTags,
                    name = { it.name },
                    selected = { choice -> state.selectedTags.any { it.id == choice.id } }
                ) { tag ->
                    val current = state.selectedTags
                    val next = if (current.any { it.id == tag.id }) current.filterNot { it.id == tag.id } else current + tag
                    viewModel.onIntent(NoteEditIntent.OnTagsChanged(next))
                }
            }

            Field(
                label = stringResource(Res.string.reminder),
                onClick = { showDatePicker.value = true }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (state.reminderTime != null) FintrackGreen else LocalFintrackColors.current.text2
                    )
                    FintrackBodyMediumText(
                        text = state.reminderTime?.let { DateUtils.formatTimestamp(it) } ?: stringResource(Res.string.reminder),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDeleteDialog) {
        DeleteBottomSheet(
            itemName = state.title,
            dismissClicked = { showDeleteDialog = false },
            confirmClicked = {
                showDeleteDialog = false
                viewModel.onIntent(NoteEditIntent.OnDelete)
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { FintrackBodyMediumText(text = stringResource(Res.string.note_unsaved_title), fontWeight = FontWeight.Bold) },
            text = { FintrackBodyMediumText(text = stringResource(Res.string.note_unsaved_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onBack()
                }) {
                    FintrackLabelMediumText(text = stringResource(Res.string.note_discard_action), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    FintrackLabelMediumText(text = stringResource(Res.string.note_keep_editing))
                }
            }
        )
    }

    if (showTagSheet) {
        TagPickerBottomSheet(
            selectedTags = state.selectedTags.toSet(),
            onSubmitClick = { tags ->
                viewModel.onIntent(NoteEditIntent.OnTagsChanged(tags?.toList() ?: emptyList()))
                showTagSheet = false
            },
            onDismiss = { showTagSheet = false }
        )
    }

    JalaliDatePickerBottomSheet(
        openSheet = showDatePicker,
        onConfirm = { calendar ->
            pendingReminderDate = calendar.toTimestamp()
            showDatePicker.value = false
            showTimePicker.value = true
        }
    )

    val initialTime = state.reminderTime?.let {
        val dt = Instant.fromEpochMilliseconds(it).toLocalDateTime(tz)
        "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
    } ?: "09:00"
    FintrackTimePickerBottomSheet(
        openSheet = showTimePicker,
        initialTime = initialTime,
        onConfirm = { time ->
            val parts = time.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val base = pendingReminderDate ?: state.reminderTime
            if (base != null) {
                val combined = base + hour * 3_600_000L + minute * 60_000L
                viewModel.onIntent(NoteEditIntent.OnReminderChanged(combined))
            }
            showTimePicker.value = false
        }
    )
}

@Composable
private fun ToggleButton(
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    text: String? = null,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) surfaceColors.action else surfaceColors.cardSurface)
            .border(1.dp, if (active) MaterialTheme.colorScheme.primary else surfaceColors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) surfaceColors.onAction else surfaceColors.text2,
                modifier = Modifier.size(20.dp)
            )
            if (text != null) {
                FintrackLabelSmallText(
                    text = text,
                    color = if (active) surfaceColors.onAction else surfaceColors.text
                )
            }
        }
    }
}

@Composable
private fun TitledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val surfaceColors = LocalFintrackColors.current
    FintrackCard(padding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FintrackLabelSmallText(text = label, color = surfaceColors.text3)
            InlineTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = placeholder
            )
        }
    }
}

@Composable
private fun InlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val surfaceColors = LocalFintrackColors.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = surfaceColors.text),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(com.kazemieh.designsystem.FintrackGreen),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { innerTextField ->
            Box {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    FintrackBodyMediumText(text = placeholder, color = surfaceColors.text3)
                }
                innerTextField()
            }
        }
    )
}
