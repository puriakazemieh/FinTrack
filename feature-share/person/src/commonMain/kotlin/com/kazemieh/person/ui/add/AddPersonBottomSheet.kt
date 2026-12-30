package com.kazemieh.person.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.filled.Person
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
    val surfaceColors = LocalFintrackColors.current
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
        onFilterClick = if (state.mode is AddPersonMode.Edit && onNavigateToTransactions != null) {
            {
                (state.mode as? AddPersonMode.Edit)?.personId?.let { id ->
                    onNavigateToTransactions(
                        Person(
                            id = id,
                            name = state.draft.name,
                            description = state.draft.description
                        )
                    )
                    onIntent(AddPersonIntent.OnDismiss)
                }
            }
        } else null
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    val palette = LocalFintrackColors.current
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Default.Person, null,
                        Modifier.size(74.dp).background(palette.balanceSurface,
                            androidx.compose.foundation.shape.RoundedCornerShape(30.dp)).padding(21.dp),
                        tint = palette.highlight
                    )
                }
            }
            item {
                RecordGroup {
                    RecordInput(stringResource(Res.string.record_name), state.draft.name,
                        stringResource(Res.string.hint_enter_person_name)) { onIntent(AddPersonIntent.UpdateName(it)) }
                    RecordInput(stringResource(Res.string.description_label), state.draft.description.orEmpty(),
                        stringResource(Res.string.hint_optional_note), multiline = true) {
                        onIntent(AddPersonIntent.UpdateDescription(it))
                    }
                }
            }
            if (onDeleteClick != null) {
                item {
                    EntityDeleteButton(
                        label = stringResource(Res.string.entity_delete_person),
                        onClick = onDeleteClick
                    )
                }
            }
        }
    }
}
