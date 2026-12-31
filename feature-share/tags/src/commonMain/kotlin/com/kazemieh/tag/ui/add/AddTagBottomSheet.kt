package com.kazemieh.tag.ui.add

import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.painterResource
import fintrack.core.designsystem.generated.resources.label_color
import fintrack.core.designsystem.generated.resources.label_icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Tag
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.ColorSwatches
import com.kazemieh.designsystem.component.surface.EntityDeleteButton
import com.kazemieh.designsystem.component.surface.IconGrid
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.btn_save_tag
import fintrack.core.designsystem.generated.resources.description_label
import fintrack.core.designsystem.generated.resources.entity_delete_tag
import fintrack.core.designsystem.generated.resources.entity_save_changes
import fintrack.core.designsystem.generated.resources.hint_optional_note
import fintrack.core.designsystem.generated.resources.record_name
import fintrack.core.designsystem.generated.resources.tag_name_label
import fintrack.core.designsystem.generated.resources.title_edit_tag
import fintrack.core.designsystem.generated.resources.title_new_tag
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTagBottomSheet(
    viewModel: AddTagViewModel = koinViewModel(),
    selectedTag: Tag? = null,
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Tag) -> Unit)? = null,
    onDeleted: () -> Unit = onDismiss,
    setTag: (Tag) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var showDeleteSheet by remember(selectedTag?.id) { mutableStateOf(false) }

    LaunchedEffect(selectedTag?.id) {
        if (selectedTag != null) {
            viewModel.onIntent(AddTagIntent.StartEdit(selectedTag))
        } else {
            viewModel.onIntent(AddTagIntent.StartAdd)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AddTagEffect.SavedTag -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            setTag(effect.tag)
                        }
                    }
                }

                AddTagEffect.OnDismiss -> onDismiss()
            }
        }
    }

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = { viewModel.onIntent(AddTagIntent.OnDismiss) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddTagContent(
            state = state,
            onIntent = viewModel::onIntent,
            onNavigateToTransactions = onNavigateToTransactions,
            onDeleteClick = if (selectedTag != null) {
                { showDeleteSheet = true }
            } else null
        )
    }

    if (showDeleteSheet && selectedTag != null) {
        com.kazemieh.tag.ui.delete.DeleteTagBottomSheet(
            tag = selectedTag,
            onDismiss = { showDeleteSheet = false },
            deleted = {
                showDeleteSheet = false
                onDeleted()
            }
        )
    }
}

@Composable
fun AddTagContent(
    state: AddTagState,
    onIntent: (AddTagIntent) -> Unit,
    onNavigateToTransactions: ((Tag) -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    val rainbowColors = FinTrackPickerColors.rainbow()
    val colors = rainbowColors.map { it.color }
    val selectedColorIndex = remember(state.draft.colorId, rainbowColors) {
        rainbowColors.indexOfFirst { it.id == state.draft.colorId }.coerceAtLeast(0)
    }
    val selectedIconIndex = remember(state.draft.iconId) {
        FinTrackIcons.icons.indexOfFirst { it.id == state.draft.iconId }.coerceAtLeast(0)
    }

    val surfaceColors = LocalFintrackColors.current
    var picking by remember(state.mode) { mutableStateOf<TagAppearance?>(null) }
    val icon = FinTrackIcons.findIcon(state.draft.iconId)
    val swatch = colors.getOrNull(selectedColorIndex) ?: surfaceColors.accent
    AddFrame(
        showHero = false,
        backInsteadOfClose = true,
        showCloseAction = true,
        feedbackText = state.saveError?.asString(),
        title = if (state.mode == AddTagMode.Add) stringResource(Res.string.title_new_tag) else stringResource(
            Res.string.title_edit_tag
        ),
        primaryLabel = stringResource(
            if (state.mode is AddTagMode.Edit) Res.string.entity_save_changes else Res.string.btn_save_tag
        ),
        onPrimaryClick = { onIntent(AddTagIntent.Save) },
        onClose = { onIntent(AddTagIntent.OnDismiss) },
        onFilterClick = if (state.mode is AddTagMode.Edit && onNavigateToTransactions != null) {
            {
                (state.mode as? AddTagMode.Edit)?.tagId?.let { id ->
                    onNavigateToTransactions(
                        Tag(
                            id = id,
                            name = state.draft.name,
                            description = state.draft.description,
                            colorId = state.draft.colorId ?: 1,
                            iconId = state.draft.iconId ?: 1
                        )
                    )
                    onIntent(AddTagIntent.OnDismiss)
                }
            }
        } else null,
    ) {
        val details = rememberRecordDetails(record = state.mode)
        LazyColumn(
            state = details.list,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                RecordHero(
                    icon = icon,
                    onClick = { picking = if (picking == null) TagAppearance.All else null },
                    swatch = state.draft.colorId?.let { colors.getOrNull(selectedColorIndex) }
                )
            }
            item {
                RecordGroup {
                    RecordInput(stringResource(Res.string.record_name), state.draft.name,
                        stringResource(Res.string.tag_name_label)) { onIntent(AddTagIntent.UpdateName(it)) }
                    RecordRow(stringResource(Res.string.label_color), onClick = {
                        picking = if (picking == TagAppearance.Color) null else TagAppearance.Color
                    }) {
                        Box(Modifier.size(24.dp).background(swatch, CircleShape))
                    }
                    if (picking == TagAppearance.Color || picking == TagAppearance.All) {
                        ColorSwatches(colors, selectedColorIndex, {
                            onIntent(AddTagIntent.SetColorIcon(rainbowColors[it].id, state.draft.iconId))
                            if (picking == TagAppearance.Color) picking = null
                        })
                    }
                    RecordRow(stringResource(Res.string.label_icon), onClick = {
                        picking = if (picking == TagAppearance.Icon) null else TagAppearance.Icon
                    }) {
                        Icon(painterResource(icon.resource), null, Modifier.size(24.dp),
                            tint = if (icon.isTintable) surfaceColors.accent else Color.Unspecified)
                    }
                    if (picking == TagAppearance.Icon || picking == TagAppearance.All) {
                        IconGrid(FinTrackIcons.icons, selectedIconIndex, surfaceColors.accent, {
                            onIntent(AddTagIntent.SetColorIcon(state.draft.colorId, FinTrackIcons.icons[it].id))
                            picking = null
                        })
                    }
                }
            }
            recordDetailsHeader(details)
            if (details.expanded) item {
                RecordGroup {
                    RecordInput(
                        label = stringResource(Res.string.description_label),
                        value = state.draft.description.orEmpty(),
                        placeholder = stringResource(Res.string.hint_optional_note),
                        multiline = true
                    ) { onIntent(AddTagIntent.UpdateDescription(it)) }
                }
            }
            if (onDeleteClick != null) {
                item {
                    EntityDeleteButton(
                        label = stringResource(Res.string.entity_delete_tag),
                        onClick = onDeleteClick
                    )
                }
            }
        }
    }
}

private enum class TagAppearance { Color, Icon, All }
