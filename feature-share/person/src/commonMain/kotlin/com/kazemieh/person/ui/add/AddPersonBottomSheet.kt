package com.kazemieh.person.ui.add

import com.kazemieh.designsystem.component.surface.EntityDeleteButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Person
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.Field
import com.kazemieh.designsystem.component.model.resolveString
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.btn_save_person
import fintrack.core.designsystem.generated.resources.entity_delete_person
import fintrack.core.designsystem.generated.resources.entity_save_changes
import fintrack.core.designsystem.generated.resources.description_label
import fintrack.core.designsystem.generated.resources.hint_enter_person_name
import fintrack.core.designsystem.generated.resources.hint_optional_note
import fintrack.core.designsystem.generated.resources.label_person_name
import fintrack.core.designsystem.generated.resources.title_edit_person
import fintrack.core.designsystem.generated.resources.title_new_person
import fintrack.core.designsystem.generated.resources.title_person_management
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
                onDismiss()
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
        feedbackText = state.saveError?.asString(),
        title = if (state.mode == AddPersonMode.Add) stringResource(Res.string.title_new_person) else stringResource(
            Res.string.title_edit_person
        ),
        sub = stringResource(Res.string.title_person_management),
        heroName = state.draft.name,
        iconId = 1, // Default icon for person
        colorId = 1,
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
                Field(label = stringResource(Res.string.label_person_name), required = true) {
                    TextField(
                        value = state.draft.name,
                        onValueChange = { onIntent(AddPersonIntent.UpdateName(it)) },
                        placeholder = {
                            FintrackBodyMediumText(
                                text = stringResource(Res.string.hint_enter_person_name),
                                color = surfaceColors.text3
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = FintrackGreen
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = surfaceColors.text,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Field(label = stringResource(Res.string.description_label)) {
                    TextField(
                        value = state.draft.description.orEmpty(),
                        onValueChange = { onIntent(AddPersonIntent.UpdateDescription(it)) },
                        placeholder = {
                            FintrackBodyMediumText(
                                text = stringResource(Res.string.hint_optional_note),
                                color = surfaceColors.text3
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = FintrackGreen
                        ),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = surfaceColors.text),
                        modifier = Modifier.fillMaxWidth()
                    )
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
