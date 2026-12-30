package com.kazemieh.category.ui.add

import com.kazemieh.designsystem.component.surface.EntityDeleteButton
import com.kazemieh.designsystem.component.surface.FormTypeSelector
import com.kazemieh.designsystem.component.model.asString

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.model.resolveString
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
                    onDismiss()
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


    AddFrame(
        feedbackText = state.saveError?.asString(),
        title = if (state.mode == AddCategoryMode.Add) stringResource(Res.string.title_new_category) else stringResource(Res.string.title_edit_category),
        sub = stringResource(Res.string.title_category_management),
        iconId = state.draft.iconId,
        colorId = state.draft.colorId,
        heroName = state.draft.name,
        primaryLabel = stringResource(
            if (state.mode is AddCategoryMode.Edit) Res.string.entity_save_changes else Res.string.btn_save_category
        ),
        onPrimaryClick = { onIntent(AddCategoryIntent.Save) },
        onClose = { onIntent(AddCategoryIntent.OnDismiss) },
        onFilterClick = if (state.mode is AddCategoryMode.Edit && onNavigateToTransactions != null) {
            {
                state.mode.categoryId.let { id ->
                    onNavigateToTransactions(
                        Category(
                            id = id,
                            name = state.draft.name,
                            type = state.draft.type,
                            colorId = state.draft.colorId ?: 1,
                            iconId = state.draft.iconId ?: 1
                        )
                    )
                    onIntent(AddCategoryIntent.OnDismiss)
                }
            }
        } else null,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                TypeSelector(
                    selectedType = state.draft.type,
                    onTypeSelected = { onIntent(AddCategoryIntent.UpdateType(it)) }
                )
            }

            item {
                Field(label = stringResource(Res.string.category_name_label), required = true) {
                    TextField(
                        value = state.draft.name,
                        onValueChange = { onIntent(AddCategoryIntent.UpdateName(it)) },
                        placeholder = { FintrackBodyMediumText(text = stringResource(Res.string.hint_enter_category_name), color = surfaceColors.text3) },
                        colors = fintrackTextFieldColors(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = surfaceColors.text, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                ParentCategorySelector(
                    parentCategories = state.parentCategories,
                    selectedParentId = state.draft.parentId,
                    currentCategoryId = (state.mode as? AddCategoryMode.Edit)?.categoryId,
                    onParentSelected = { onIntent(AddCategoryIntent.UpdateParentId(it)) }
                )
            }

            item {
                com.kazemieh.designsystem.component.surface.CollapsibleColorIconPickers(
                    colors = colors,
                    selectedColorIndex = selectedColorIndex,
                    onColorPick = { onIntent(AddCategoryIntent.SetColorIcon(rainbowColors[it].id, state.draft.iconId)) },
                    icons = FinTrackIcons.icons,
                    selectedIconIndex = selectedIconIndex,
                    onIconPick = { onIntent(AddCategoryIntent.SetColorIcon(state.draft.colorId, FinTrackIcons.icons[it].id)) }
                )
            }
            if (onDeleteClick != null) {
                item {
                    EntityDeleteButton(
                        label = stringResource(Res.string.entity_delete_category),
                        onClick = onDeleteClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ParentCategorySelector(
    parentCategories: List<Category>,
    selectedParentId: Long?,
    currentCategoryId: Long?,
    onParentSelected: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedParent = parentCategories.find { it.id == selectedParentId }

    val availableParents = parentCategories.filter { it.id != currentCategoryId }

    val surfaceColors = LocalFintrackColors.current
    FintrackCard(padding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FintrackLabelSmallText(text = stringResource(Res.string.label_parent_category), color = surfaceColors.text3)
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(surfaceColors.bg1)
                    .border(1.dp, surfaceColors.border, RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FintrackBodyMediumText(
                        text = selectedParent?.name ?: stringResource(Res.string.label_parent_category_optional),
                        color = if (selectedParent != null) surfaceColors.text else surfaceColors.text3
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = surfaceColors.text3,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
                        name = stringResource(Res.string.label_no_parent_category),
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
        TransactionType.EXPENSE to stringResource(Res.string.label_expense),
        TransactionType.INCOME to stringResource(Res.string.label_income)
    )

    FormTypeSelector(
        options = types,
        selected = selectedType,
        onSelect = onTypeSelected
    )
}
