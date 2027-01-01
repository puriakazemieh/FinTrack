package com.kazemieh.category.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.domain.usecase.ObserveMostUsedCategoriesUseCase
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.EntityDeleteButton
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCategoryBottomSheet(
    viewModel: AddCategoryViewModel = koinViewModel(),
    transactionType: TransactionType,
    selectedCategory: Category? = null,
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Category) -> Unit)? = null,
    onDeleted: () -> Unit = onDismiss,
    setCategory: (Category) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(selectedCategory?.id, transactionType) {
        if (selectedCategory != null) {
            viewModel.onIntent(AddCategoryIntent.StartEdit(selectedCategory))
        } else {
            viewModel.onIntent(AddCategoryIntent.StartAdd(transactionType))
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AddCategoryEffect.SavedCategory -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            setCategory(effect.category)
                        }
                    }
                }
                AddCategoryEffect.OnDismiss -> onDismiss()
            }
        }
    }

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = { viewModel.onIntent(AddCategoryIntent.OnDismiss) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        var showDeleteSheet by remember(selectedCategory?.id) { mutableStateOf(false) }
        AddCategoryContent(
            state = state,
            onIntent = viewModel::onIntent,
            onNavigateToTransactions = onNavigateToTransactions,
            onDeleteClick = if (selectedCategory != null && !selectedCategory.isDefault) {
                { showDeleteSheet = true }
            } else null
        )

        if (showDeleteSheet && selectedCategory != null) {
            com.kazemieh.category.ui.delete.DeleteCategoryBottomSheet(
                category = selectedCategory,
                onDismiss = { showDeleteSheet = false },
                deleted = {
                    showDeleteSheet = false
                    onDeleted()
                }
            )
        }
    }
}

@Composable
fun AddCategoryContent(
    state: AddCategoryState,
    onIntent: (AddCategoryIntent) -> Unit,
    onNavigateToTransactions: ((Category) -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    val surfaceColors = LocalFintrackColors.current
    val space = LocalSpacing.current
    val rainbowColors = FinTrackPickerColors.rainbow()
    val colors = rainbowColors.map { it.color }
    val selectedColorIndex = remember(state.draft.colorId, rainbowColors) {
        rainbowColors.indexOfFirst { it.id == state.draft.colorId }.coerceAtLeast(0)
    }
    val selectedIconIndex = remember(state.draft.iconId) {
        FinTrackIcons.icons.indexOfFirst { it.id == state.draft.iconId }.coerceAtLeast(0)
    }


    var picking by remember(state.mode) { mutableStateOf(false) }
    AddFrame(
        showHero = false,
        backInsteadOfClose = true,
        showCloseAction = true,
        feedbackText = state.saveError?.asString(),
        title = if (state.mode == AddCategoryMode.Add) stringResource(Res.string.entity_new_category) else stringResource(Res.string.category_form_edit),
        primaryLabel = stringResource(
            if (state.mode is AddCategoryMode.Edit) Res.string.entity_save_changes else Res.string.category_form_save
        ),
        onPrimaryClick = { onIntent(AddCategoryIntent.Save) },
        onClose = { onIntent(AddCategoryIntent.OnDismiss) },
    ) {
        val details = rememberRecordDetails(record = state.mode)
        LazyColumn(
            state = details.list,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
        ) {
            item {
                RecordHero(
                    icon = FinTrackIcons.findIcon(state.draft.iconId),
                    onClick = { picking = !picking },
                    swatch = if (picking) colors.getOrNull(selectedColorIndex) else null
                )
            }
            if (picking) item {
                RecordGroup {
                    ColorSwatches(colors, selectedColorIndex, {
                        onIntent(AddCategoryIntent.SetColorIcon(rainbowColors[it].id, state.draft.iconId))
                    })
                    IconGrid(FinTrackIcons.icons, selectedIconIndex, surfaceColors.accent, {
                        onIntent(AddCategoryIntent.SetColorIcon(state.draft.colorId, FinTrackIcons.icons[it].id))
                        picking = false
                    })
                }
            }
            item {
                RecordGroup {
                    RecordInput(stringResource(Res.string.record_name), state.draft.name,
                        stringResource(Res.string.hint_enter_category_name), required = true) { onIntent(AddCategoryIntent.UpdateName(it)) }
                    TypeSelector(
                        selectedType = state.draft.type,
                        onTypeSelected = { onIntent(AddCategoryIntent.UpdateType(it)) }
                    )
                    ParentCategorySelector(
                        parentCategories = state.parentCategories,
                        transactionType = state.draft.type,
                        selectedParentId = state.draft.parentId,
                        currentCategoryId = (state.mode as? AddCategoryMode.Edit)?.categoryId,
                        onParentSelected = { onIntent(AddCategoryIntent.UpdateParentId(it)) }
                    )
                    if (state.mode is AddCategoryMode.Edit) {
                        var showChildren by remember(state.mode) { mutableStateOf(false) }
                        RecordRow(
                            label = stringResource(Res.string.category_children),
                            onClick = if (state.children.isEmpty()) null else ({ showChildren = !showChildren })
                        ) {
                            FintrackBodyMediumText(
                                stringResource(Res.string.category_child_count, localizedInteger(state.children.size))
                            )
                        }
                        if (showChildren) {
                            state.children.forEach { child ->
                                FintrackBodyMediumText(
                                    text = child.name,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    color = LocalFintrackColors.current.text2
                                )
                            }
                        }
                    }
                }
            }
            if (onDeleteClick != null) {
                item {
                    EntityDeleteButton(
                        label = stringResource(Res.string.entity_delete_category),
                        onClick = onDeleteClick
                    )
                }
            }
            recordDetailsHeader(details)
            if (details.expanded) item {
                RecordGroup {
                    val original = state.existingCategory
                    if (original != null && onNavigateToTransactions != null) {
                        RecordRow(stringResource(Res.string.entity_view_transactions), onClick = {
                            onNavigateToTransactions(original)
                            onIntent(AddCategoryIntent.OnDismiss)
                        }) { FintrackBodyMediumText(original.name) }
                    }
                    RecordInput(
                        label = stringResource(Res.string.description_label),
                        value = state.draft.description.orEmpty(),
                        placeholder = stringResource(Res.string.hint_optional_note),
                        multiline = true
                    ) { onIntent(AddCategoryIntent.UpdateDescription(it)) }
                }
            }
        }
    }
}

@Composable
private fun ParentCategorySelector(
    parentCategories: List<Category>,
    transactionType: TransactionType,
    selectedParentId: Long?,
    currentCategoryId: Long?,
    onParentSelected: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedParent = parentCategories.find { it.id == selectedParentId }

    val availableParents = parentCategories.filter { it.id != currentCategoryId }

    val observeMostUsed = koinInject<ObserveMostUsedCategoriesUseCase>()
    val mostUsed by remember(observeMostUsed, transactionType) { observeMostUsed(transactionType, limit = 12) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val parentsById = availableParents.associateBy { it.id }

    val surfaceColors = LocalFintrackColors.current
    Column {
        RecordRow(stringResource(Res.string.category_form_parent), { expanded = !expanded }) {
            FintrackBodyMediumText(
                text = selectedParent?.name ?: stringResource(Res.string.category_form_root),
                color = surfaceColors.text
            )
        }
        RecordQuickChoices(
            items = mostUsed.mapNotNull { parentsById[it.id] },
            name = { it.name },
            selected = { it.id == selectedParentId }
        ) { parent ->
            onParentSelected(parent.id)
            expanded = false
        }
        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Option for "None"
                ParentCategoryItem(
                    name = stringResource(Res.string.category_form_root),
                    isSelected = selectedParentId == null,
                    onClick = {
                        onParentSelected(null)
                        expanded = false
                    }
                )

                availableParents.forEach { category ->
                    ParentCategoryItem(
                        name = category.name,
                        isSelected = category.id == selectedParentId,
                        onClick = {
                            onParentSelected(category.id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ParentCategoryItem(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        FintrackBodyMediumText(
            text = name,
            color = if (isSelected) FintrackGreen else surfaceColors.text,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
@Composable
private fun TypeSelector(
    selectedType: TransactionType,
    onTypeSelected: (TransactionType) -> Unit
) {
    val types = listOf(
        TransactionType.EXPENSE to stringResource(Res.string.expense_widget),
        TransactionType.INCOME to stringResource(Res.string.label_income)
    )

    RecordChoice(
        label = stringResource(Res.string.label_type),
        options = types,
        selected = selectedType,
        onSelect = onTypeSelected
    )
}
