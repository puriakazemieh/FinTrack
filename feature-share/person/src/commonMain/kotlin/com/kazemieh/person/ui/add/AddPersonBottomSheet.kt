package com.kazemieh.person.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import androidx.compose.ui.text.input.KeyboardType
import fintrack.core.designsystem.generated.resources.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Person
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.EntityDeleteButton
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.btn_save_person
import fintrack.core.designsystem.generated.resources.description_label
import fintrack.core.designsystem.generated.resources.entity_delete_person
import fintrack.core.designsystem.generated.resources.entity_save_changes
import fintrack.core.designsystem.generated.resources.hint_enter_person_name
import fintrack.core.designsystem.generated.resources.hint_optional_note
import fintrack.core.designsystem.generated.resources.record_name
import fintrack.core.designsystem.generated.resources.title_edit_person
import fintrack.core.designsystem.generated.resources.title_new_person
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPersonBottomSheet(
    viewModel: AddPersonViewModel = koinViewModel(),
    selectedPerson: Person? = null,
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Person) -> Unit)? = null,
    onDeleted: () -> Unit = onDismiss,
    setPerson: (Person) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var showDeleteSheet by remember(selectedPerson?.id) { mutableStateOf(false) }

    LaunchedEffect(selectedPerson?.id) {
        if (selectedPerson != null) {
            viewModel.onIntent(AddPersonIntent.StartEdit(selectedPerson))
        } else {
            viewModel.onIntent(AddPersonIntent.StartAdd)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {

                is AddPersonEffect.SavedPerson -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            setPerson(effect.person)
                        }
                    }
                }

                AddPersonEffect.OnDismiss -> onDismiss()
            }
        }
    }

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = { viewModel.onIntent(AddPersonIntent.OnDismiss) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddPersonContent(
            state = state,
            onIntent = viewModel::onIntent,
            onNavigateToTransactions = onNavigateToTransactions,
            onDeleteClick = if (selectedPerson != null) {
                { showDeleteSheet = true }
            } else null
        )
    }

    if (showDeleteSheet && selectedPerson != null) {
        com.kazemieh.person.ui.delete.DeletePersonBottomSheet(
            person = selectedPerson,
            onDismiss = { showDeleteSheet = false },
            deleted = {
                showDeleteSheet = false
                onDeleted()
            }
        )
    }
}

@Composable
fun AddPersonContent(
    state: AddPersonState,
    onIntent: (AddPersonIntent) -> Unit,
    onNavigateToTransactions: ((Person) -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    val palette = FinTrackPickerColors.rainbow()
    val draft = state.draft
    val colorIndex = palette.indexOfFirst { it.id == draft.colorId }
    val iconIndex = FinTrackIcons.icons.indexOfFirst { it.id == draft.iconId }
    var picking by remember(state.mode) { mutableStateOf(false) }
    val details = rememberRecordDetails(record = state.mode)
    AddFrame(
        showHero = false,
        backInsteadOfClose = true,
        showCloseAction = true,
        feedbackText = state.saveError?.asString(),
        title = if (state.mode == AddPersonMode.Add) stringResource(Res.string.title_new_person) else stringResource(
            Res.string.title_edit_person
        ),
        primaryLabel = stringResource(
            if (state.mode is AddPersonMode.Edit) Res.string.entity_save_changes else Res.string.btn_save_person
        ),
        onPrimaryClick = { onIntent(AddPersonIntent.Save) },
        onClose = { onIntent(AddPersonIntent.OnDismiss) },
    ) {
        LazyColumn(
            state = details.list,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            item {
                RecordHero(
                    icon = draft.iconId?.let { FinTrackIcons.findIcon(it) },
                    fallback = DesignIcons.User,
                    swatch = palette.getOrNull(colorIndex)?.color,
                    onClick = { picking = !picking }
                )
            }
            if (picking) item {
                RecordGroup {
                    ColorSwatches(palette.map { it.color }, colorIndex, {
                        onIntent(AddPersonIntent.Color(palette[it].id))
                    })
                    IconGrid(FinTrackIcons.icons, iconIndex, LocalFintrackColors.current.accent, {
                        onIntent(AddPersonIntent.Icon(FinTrackIcons.icons[it].id))
                        picking = false
                    })
                    androidx.compose.material3.TextButton(onClick = {
                        onIntent(AddPersonIntent.Icon(null))
                        onIntent(AddPersonIntent.Color(null))
                        picking = false
                    }) { FintrackBodyMediumText(stringResource(Res.string.person_default_icon)) }
                }
            }
            item {
                RecordGroup {
                    RecordInput(stringResource(Res.string.record_name), draft.name,
                        stringResource(Res.string.hint_enter_person_name)) { onIntent(AddPersonIntent.UpdateName(it)) }
                    RecordInput(stringResource(Res.string.person_phone), draft.phone.orEmpty(),
                        keyboard = KeyboardType.Phone) { onIntent(AddPersonIntent.Phone(it)) }
                    RecordInput(stringResource(Res.string.person_relationship), draft.relationship.orEmpty()) {
                        onIntent(AddPersonIntent.Relationship(it))
                    }
                    RecordInput(stringResource(Res.string.label_note), draft.description.orEmpty(),
                        stringResource(Res.string.hint_optional_note), multiline = true) {
                        onIntent(AddPersonIntent.UpdateDescription(it))
                    }
                }
            }
            if (onDeleteClick != null) item {
                EntityDeleteButton(stringResource(Res.string.entity_delete_person), onDeleteClick)
            }
            val mode = state.mode
            if (mode is AddPersonMode.Edit && onNavigateToTransactions != null) {
                recordDetailsHeader(details)
                if (details.expanded) item {
                    RecordGroup {
                        RecordRow(stringResource(Res.string.entity_view_transactions), {
                            onNavigateToTransactions(draft.toPerson(mode.personId))
                            onIntent(AddPersonIntent.OnDismiss)
                        }) { FintrackBodyMediumText(draft.name) }
                    }
                }
            }
        }
    }
}
