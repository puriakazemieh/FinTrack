package com.kazemieh.shopping.ui

import com.kazemieh.designsystem.component.localizedCurrencyUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import com.kazemieh.designsystem.component.PersianNumberTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryFilterSelectionContent
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.ShoppingItem
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.money.Currency
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackBodySmallText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.ListAddButton
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordInput
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.RecordChoice
import com.kazemieh.designsystem.component.surface.SearchBar
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.add_and_next
import fintrack.core.designsystem.generated.resources.all
import fintrack.core.designsystem.generated.resources.btn_clear_all
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.delete
import fintrack.core.designsystem.generated.resources.edit
import fintrack.core.designsystem.generated.resources.entity_actions
import fintrack.core.designsystem.generated.resources.estimated_price
import fintrack.core.designsystem.generated.resources.filter
import fintrack.core.designsystem.generated.resources.hint_optional_note
import fintrack.core.designsystem.generated.resources.label_most_used
import fintrack.core.designsystem.generated.resources.label_note
import fintrack.core.designsystem.generated.resources.list_create_item
import fintrack.core.designsystem.generated.resources.msg_filters_combined
import fintrack.core.designsystem.generated.resources.priority_high
import fintrack.core.designsystem.generated.resources.priority_normal
import fintrack.core.designsystem.generated.resources.record_purchase_sum
import fintrack.core.designsystem.generated.resources.record_save_item
import fintrack.core.designsystem.generated.resources.reminder
import fintrack.core.designsystem.generated.resources.report
import fintrack.core.designsystem.generated.resources.save_
import fintrack.core.designsystem.generated.resources.select_category
import fintrack.core.designsystem.generated.resources.shopping_add_title
import fintrack.core.designsystem.generated.resources.shopping_drag_handle
import fintrack.core.designsystem.generated.resources.shopping_list
import fintrack.core.designsystem.generated.resources.shopping_move_down
import fintrack.core.designsystem.generated.resources.shopping_move_up
import fintrack.core.designsystem.generated.resources.shopping_purchased
import fintrack.core.designsystem.generated.resources.shopping_sort_date
import fintrack.core.designsystem.generated.resources.shopping_sort_manual
import fintrack.core.designsystem.generated.resources.shopping_sort_name
import fintrack.core.designsystem.generated.resources.shopping_sort_price
import fintrack.core.designsystem.generated.resources.shopping_sort_priority
import fintrack.core.designsystem.generated.resources.shopping_title_label
import fintrack.core.designsystem.generated.resources.tags
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(
    viewModel: ShoppingViewModel = koinViewModel(),
    onBack: () -> Unit,
    initialShoppingId: Long? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val surfaceColors = LocalFintrackColors.current
    var initialShoppingOpened by rememberSaveable(initialShoppingId) { mutableStateOf(false) }

    LaunchedEffect(initialShoppingId, state.items) {
        if (!initialShoppingOpened && initialShoppingId != null && initialShoppingId > 0L) {
            val match = state.items.firstOrNull { it.id == initialShoppingId }
            if (match != null) {
                initialShoppingOpened = true
                viewModel.onIntent(ShoppingIntent.OnEditItem(match))
            }
        }
    }

    var selectedGroup by rememberSaveable { mutableStateOf(0) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showSort by rememberSaveable { mutableStateOf(false) }
    val active = state.filteredItems.filter { selectedGroup != 2 && !it.isChecked }
    val purchased = state.filteredItems.filter { selectedGroup != 1 && it.isChecked }
    val totals = state.items.filter { !it.isChecked }.groupBy { it.currencyCode }
    val canReorder = state.sortOrder == ShoppingSortOrder.MANUAL && active.size > 1
    val shownItems = active + purchased

    FintrackScreen(
        title = stringResource(Res.string.shopping_list),
        trailingContent = {
            IconButton(onClick = { showSort = !showSort }) {
                Icon(DesignIcons.Ellipsis, stringResource(Res.string.shopping_order))
            }
        },
        onBack = onBack
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SearchBar(
                    query = state.searchQuery,
                    onQueryChange = { viewModel.onIntent(ShoppingIntent.UpdateSearchQuery(it)) },
                    modifier = Modifier.weight(1f),
                    placeholder = stringResource(Res.string.shopping_search_item)
                )

                if (showSort || state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty()) IconButton(
                    onClick = { viewModel.onIntent(ShoppingIntent.OnFilterClick) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty()) MaterialTheme.colorScheme.primaryContainer else surfaceColors.cardSurface)
                        .border(1.dp, if (state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty()) FintrackGreen else surfaceColors.border, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = stringResource(Res.string.filter),
                        tint = if (state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty()) FintrackGreen else surfaceColors.text2
                    )
                }
            }

            ShoppingSummary(
                checked = state.items.count { it.isChecked },
                count = state.items.size
            )

            Tabs(
                tabs = listOf(Res.string.all, Res.string.shopping_remaining, Res.string.shopping_purchased)
                    .map { stringResource(it) },
                active = selectedGroup,
                onChange = { selectedGroup = it },
                modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp)
            )
            if (showSort) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    ShoppingSortOrder.MANUAL to Res.string.shopping_sort_manual,
                    ShoppingSortOrder.DATE to Res.string.shopping_sort_date,
                    ShoppingSortOrder.NAME to Res.string.shopping_sort_name,
                    ShoppingSortOrder.PRIORITY to Res.string.shopping_sort_priority,
                    ShoppingSortOrder.PRICE to Res.string.shopping_sort_price
                ).forEach { (order, labelRes) ->
                    val selected = state.sortOrder == order
                    Chip(
                        active = selected,
                        onClick = { viewModel.onIntent(ShoppingIntent.OnChangeSortOrder(order)) }
                    ) {
                        FintrackLabelSmallText(
                            text = stringResource(labelRes),
                            color = if (selected) Color.White else surfaceColors.text2,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            val lazyListState = rememberLazyListState()
            val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
                if (!canReorder) return@rememberReorderableLazyListState
                val fromKey = from.key as? String ?: return@rememberReorderableLazyListState
                val toKey = to.key as? String ?: return@rememberReorderableLazyListState
                if (!fromKey.startsWith("a_") || !toKey.startsWith("a_")) return@rememberReorderableLazyListState
                val fromId = fromKey.removePrefix("a_").toLongOrNull() ?: return@rememberReorderableLazyListState
                val toId = toKey.removePrefix("a_").toLongOrNull() ?: return@rememberReorderableLazyListState
                viewModel.onIntent(ShoppingIntent.OnMoveItemById(fromId, toId))
            }
            val dragHandleLabel = stringResource(Res.string.shopping_drag_handle)

            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = LocalSpacing.current.pageInset, vertical = 6.dp)
            ) {
                if (shownItems.isEmpty()) item { EmptyList() }
                items(shownItems, key = { if (it.isChecked) "p_${it.id}" else "a_${it.id}" }) { item ->
                    val index = shownItems.indexOf(item)
                    val shape = RoundedCornerShape(
                        topStart = if (index == 0) 22.dp else 0.dp,
                        topEnd = if (index == 0) 22.dp else 0.dp,
                        bottomStart = if (index == shownItems.lastIndex) 22.dp else 0.dp,
                        bottomEnd = if (index == shownItems.lastIndex) 22.dp else 0.dp
                    )
                    ReorderableItem(reorderState, key = if (item.isChecked) "p_${item.id}" else "a_${item.id}") {
                        ShoppingRow(
                            item = item,
                            shape = shape,
                            dragHandle = if (canReorder && showSort && !item.isChecked) Modifier.draggableHandle() else null,
                            dragHandleContentDescription = dragHandleLabel,
                            onToggle = { viewModel.onIntent(ShoppingIntent.OnToggleItem(item)) },
                            onOpen = { detailId = item.id }
                        )
                    }
                }
                if (totals.isNotEmpty()) item {
                    Column(Modifier.fillMaxWidth().padding(top = 12.dp)
                        .background(surfaceColors.accentSoft, MaterialTheme.shapes.large).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        totals.forEach { (code, entries) ->
                            val amount = if (LocalHideBalance.current) "••••••" else
                                shoppingNumber(entries.sumOf { it.estimatedPrice }) +
                                    " " + localizedCurrencyUnit(Currency.valueOf(code))
                            FintrackBodyMediumText(
                                stringResource(Res.string.shopping_remaining_total, amount), color = surfaceColors.accent
                            )
                        }
                    }
                }
            }
            ListAddButton(
                label = stringResource(Res.string.list_create_item),
                onClick = { viewModel.onIntent(ShoppingIntent.OnAddClick) }
            )
        }
    }

    val detail = state.items.firstOrNull { it.id == detailId }
    LaunchedEffect(detail?.categoryId) {
        viewModel.onIntent(ShoppingIntent.LoadDetailCategory(detail?.categoryId))
    }
    if (detail != null && state.editingItem == null && state.itemToDelete == null) {
        val index = active.indexOfFirst { it.id == detail.id }
        ShoppingDetailSheet(
            item = detail,
            category = state.detailCategory?.takeIf { it.id == detail.categoryId }?.name,
            onDismiss = { detailId = null },
            onToggle = { viewModel.onIntent(ShoppingIntent.OnToggleItem(detail)) },
            onEdit = { viewModel.onIntent(ShoppingIntent.OnEditItem(detail)) },
            onDelete = { viewModel.onIntent(ShoppingIntent.OnDeleteClick(detail.id)) },
            moveUp = if (canReorder && index > 0) {
                { viewModel.onIntent(ShoppingIntent.OnMoveItem(detail.id, moveUp = true)) }
            } else null,
            moveDown = if (canReorder && index in 0 until active.lastIndex) {
                { viewModel.onIntent(ShoppingIntent.OnMoveItem(detail.id, moveUp = false)) }
            } else null
        )
    }

    if (state.showAddSheet) {
        ShoppingItemSheet(
            item = null,
            initialCategory = null,
            mostUsedCategories = state.mostUsedCategories,
            mostUsedTags = state.mostUsedTags,
            onDismiss = { viewModel.onIntent(ShoppingIntent.OnAddSheetDismiss) },
            onConfirm = { viewModel.onIntent(ShoppingIntent.OnSaveNewItem(it)) },
            onSaveAndNext = { viewModel.onIntent(ShoppingIntent.OnSaveAndNext(it)) }
        )
    }

    state.editingItem?.let { editing ->
        key(editing.id) {
            ShoppingItemSheet(
                item = editing,
                initialCategory = state.editingCategory,
                mostUsedCategories = state.mostUsedCategories,
                mostUsedTags = state.mostUsedTags,
                onDismiss = { viewModel.onIntent(ShoppingIntent.OnEditItem(null)) },
                onConfirm = { viewModel.onIntent(ShoppingIntent.OnUpdateItem(it)) }
            )
        }
    }

    if (state.showFilterSheet) {
        ShoppingFilterBottomSheet(
            selectedCategories = state.filterCategories,
            selectedTags = state.filterTags,
            onReset = { viewModel.onIntent(ShoppingIntent.OnFilterReset) },
            onDismiss = { viewModel.onIntent(ShoppingIntent.OnFilterSheetDismiss) },
            onUpdate = { cats, tags ->
                viewModel.onIntent(ShoppingIntent.OnFilterUpdate(cats, tags))
            }
        )
    }

    state.itemToDelete?.let { id ->
        val item = state.items.find { it.id == id }
        DeleteBottomSheet(
            itemName = item?.name,
            itemType = stringResource(Res.string.shopping_list),
            dismissClicked = { viewModel.onIntent(ShoppingIntent.OnDeleteCancel) },
            confirmClicked = { viewModel.onIntent(ShoppingIntent.OnDeleteItem(id)) }
        )
    }
}

@Composable
private fun ShoppingSummary(checked: Int, count: Int) {
    val colors = LocalFintrackColors.current
    val progress = if (count == 0) 0f else checked.toFloat() / count
    FintrackCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                FintrackBodyMediumText(
                    text = stringResource(Res.string.shopping_weekly),
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold
                )
                FintrackBodyMediumText(text = localizedDigits("${(progress * 100).toInt()}%"), fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.small)
                    .background(colors.raisedSurface).progressSemantics(progress)
            ) {
                Box(Modifier.fillMaxWidth(progress).height(8.dp).background(colors.accent))
            }
            FintrackBodySmallText(
                text = stringResource(Res.string.shopping_progress_count, localizedDigits(checked.toString()), localizedDigits(count.toString())),
                color = colors.text2
            )
        }
    }
}

@Composable
private fun ShoppingRow(
    item: ShoppingItem,
    shape: RoundedCornerShape,
    dragHandle: Modifier?,
    dragHandleContentDescription: String,
    onToggle: () -> Unit,
    onOpen: () -> Unit
) {
    val colors = LocalFintrackColors.current
    FintrackCard(Modifier.fillMaxWidth(), padding = 12.dp, shape = shape, onClick = onOpen) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val statusLabel = stringResource(if (item.isChecked) Res.string.shopping_purchased else Res.string.shopping_not_purchased)
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(17.dp)).background(colors.accentSoft)
                    .toggleable(item.isChecked, role = Role.Checkbox, onValueChange = { onToggle() }),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(19.dp).border(1.5.dp, colors.accent, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center) {
                    if (item.isChecked) Icon(Icons.Default.Check, statusLabel, Modifier.size(15.dp), tint = colors.accent)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FintrackTitleSmallText(item.name, fontWeight = FontWeight.Bold)
                val subtitle = item.quantity?.let { quantity ->
                    listOfNotNull(shoppingNumber(quantity), item.unit).joinToString(" ")
                } ?: item.unit ?: item.note?.takeIf { it.isNotBlank() } ?: item.tags.firstOrNull()?.name
                if (subtitle != null) FintrackBodySmallText(subtitle, color = colors.text2, maxLines = 1)
                if (item.priority > 0) FintrackLabelSmallText(stringResource(Res.string.priority_high), color = FintrackRed)
            }
            if (item.estimatedPrice > 0) {
                FintrackLabelMediumText(shoppingMoney(item.estimatedPrice, item.currencyCode),
                    fontWeight = FontWeight.Bold)
            }
            if (dragHandle != null) {
                Box(dragHandle.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.DragHandle, dragHandleContentDescription, tint = colors.text2)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingItemSheet(
    item: ShoppingItem?,
    initialCategory: Category?,
    mostUsedCategories: List<Category>,
    mostUsedTags: List<Tag>,
    onDismiss: () -> Unit,
    onConfirm: (ShoppingItem) -> Unit,
    onSaveAndNext: ((ShoppingItem) -> Unit)? = null
) {
    val surfaceColors = LocalFintrackColors.current
    var name by remember(item?.id) { mutableStateOf(item?.name.orEmpty()) }
    val originalQuantity = item?.quantity?.toEntryText().orEmpty()
    val originalUnitPrice = (item?.unitPrice ?: item?.estimatedPrice?.takeIf { it > 0 }
        ?.div(item.quantity?.takeIf { it > 0 } ?: 1.0))?.toEntryText().orEmpty()
    var quantity by rememberSaveable(item?.id) { mutableStateOf(originalQuantity) }
    var unit by rememberSaveable(item?.id) { mutableStateOf(item?.unit.orEmpty()) }
    var unitPrice by rememberSaveable(item?.id) { mutableStateOf(originalUnitPrice) }
    var totalOverride by rememberSaveable(item?.id) { mutableStateOf<String?>(null) }
    var checked by rememberSaveable(item?.id) { mutableStateOf(item?.isChecked ?: false) }
    var note by remember { mutableStateOf(item?.note ?: "") }
    var priority by remember { mutableStateOf(item?.priority ?: 0) }
    var reminderTime by remember { mutableStateOf(item?.reminderTime) }
    var category by remember { mutableStateOf(initialCategory) }
    var tags by remember { mutableStateOf(item?.tags?.toSet() ?: emptySet()) }

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showTagPicker by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    val showDatePicker = remember { mutableStateOf(false) }
    val showTimePicker = remember { mutableStateOf(false) }
    var pendingReminderDate by remember { mutableStateOf<Long?>(null) }

    val nameFocus = remember { FocusRequester() }
    val amountFocus = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val currency = item?.let { Currency.valueOf(it.currencyCode) } ?: LocalCurrency.current
    val fields = rememberLazyListState()
    val formScope = rememberCoroutineScope()
    LaunchedEffect(initialCategory) {
        if (category == null) category = initialCategory
    }

    val numericQuantity = quantity.toDoubleOrNull()?.takeIf { it > 0.0 }
    val multiplier = numericQuantity ?: 1.0
    val pricesUnchanged = quantity == originalQuantity && unitPrice == originalUnitPrice && totalOverride == null
    val totalPrice = totalOverride?.toDoubleOrNull() ?: if (item != null && pricesUnchanged) item.estimatedPrice
        else (unitPrice.toDoubleOrNull() ?: 0.0) * multiplier
    val totalText = totalOverride ?: totalPrice.takeIf { it > 0.0 }?.toEntryText().orEmpty()
    val canSave = name.isNotBlank() && (quantity.isBlank() || numericQuantity != null) &&
        (unitPrice.isBlank() || unitPrice.toDoubleOrNull() != null) &&
        (totalOverride.isNullOrBlank() || totalOverride?.toDoubleOrNull() != null)

    fun updateTotal(input: String) {
        val normalized = shoppingDecimalInput(input, maxWholeDigits = 15, maxFractionDigits = 8) ?: return
        totalOverride = normalized
        unitPrice = normalized.toDoubleOrNull()?.div(multiplier)?.toEntryText().orEmpty()
    }

    fun buildItem(): ShoppingItem {
        val base = item ?: ShoppingItem(name = name, currencyCode = currency.code)
        return base.copy(
            name = name.trim(),
            isChecked = checked,
            estimatedPrice = totalPrice,
            quantity = numericQuantity,
            unit = unit.trim().ifBlank { null },
            unitPrice = if (item != null && pricesUnchanged) item.unitPrice else unitPrice.toDoubleOrNull(),
            note = note.ifBlank { null },
            priority = priority,
            reminderTime = reminderTime,
            categoryId = category?.id ?: item?.categoryId,
            tags = tags.toList()
        )
    }

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddFrame(
            title = if (item == null) stringResource(Res.string.shopping_add_title) else stringResource(Res.string.edit),
            primaryLabel = stringResource(if (item == null) Res.string.shopping_save_item else Res.string.save_),
            backInsteadOfClose = true,
            showCloseAction = true,
            onPrimaryClick = { if (canSave) onConfirm(buildItem()) },
            onClose = onDismiss,
            showHero = false,
            primaryEnabled = canSave
        ) {
            val details = rememberRecordDetails(fields, item?.id)
            LazyColumn(
                state = fields,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = LocalSpacing.current.sectionGap)
            ) {
                item {
                    FinancialSummaryCard(
                        title = stringResource(Res.string.record_purchase_sum),
                        value = shoppingNumber(totalPrice),
                        unit = localizedCurrencyUnit(currency),
                        titleIcon = { Icon(Icons.Default.ShoppingCart, null, tint = surfaceColors.onBalance) },
                        valueContent = {
                            val label = stringResource(Res.string.record_purchase_sum)
                            val ink = surfaceColors.onBalance
                            val style = MaterialTheme.typography.displayLarge.copy(
                                color = ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (totalText.length > 9) 25.sp else 34.sp,
                                textAlign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Left,
                                textDirection = TextDirection.Ltr
                            )
                            BasicTextField(
                                value = totalText,
                                onValueChange = ::updateTotal,
                                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
                                textStyle = style,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                                cursorBrush = SolidColor(ink),
                                visualTransformation = shoppingPriceTransformation(totalText),
                                decorationBox = { input ->
                                    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                                        if (totalText.isEmpty()) androidx.compose.material3.Text(localizedDigits("0"), style = style)
                                        input()
                                    }
                                }
                            )
                        }
                    )
                }
                item {
                    RecordGroup {
                        RecordInput(
                            label = stringResource(Res.string.shopping_title_label),
                            value = name, focus = nameFocus, placeholder = stringResource(Res.string.shopping_title_label),
                            showKeyboardOnRowTap = true,
                            onChange = { name = it }
                        )
                        RecordInput(
                            label = stringResource(Res.string.shopping_quantity),
                            value = quantity,
                            placeholder = stringResource(Res.string.shopping_optional),
                            keyboard = KeyboardType.Decimal,
                            transformation = PersianNumberTransformation(),
                            showKeyboardOnRowTap = true,
                            onChange = { input ->
                                shoppingDecimalInput(input, maxWholeDigits = 7, maxFractionDigits = 4)?.let {
                                    quantity = it
                                    totalOverride = null
                                }
                            }
                        )
                        RecordInput(
                            label = stringResource(Res.string.shopping_unit),
                            value = unit,
                            placeholder = stringResource(Res.string.shopping_unit_hint),
                            showKeyboardOnRowTap = true,
                            onChange = { if (it.length <= 40) unit = it }
                        )
                        RecordInput(
                            label = stringResource(Res.string.shopping_unit_price),
                            value = unitPrice,
                            placeholder = stringResource(Res.string.label_zero),
                            keyboard = KeyboardType.Decimal,
                            transformation = shoppingPriceTransformation(unitPrice),
                            focus = amountFocus,
                            showKeyboardOnRowTap = true,
                            onChange = { input ->
                                shoppingDecimalInput(input, maxWholeDigits = 12, maxFractionDigits = 8)?.let {
                                    unitPrice = it
                                    totalOverride = null
                                }
                            }
                        )
                        RecordRow(stringResource(Res.string.review_expense_category), onClick = { showCategoryPicker = true }) {
                            FintrackBodyMediumText(category?.name ?: stringResource(Res.string.select_category))
                        }
                        RecordRow(stringResource(Res.string.tags), onClick = { showTagPicker = true }) {
                            val names = tags.joinToString { it.name }
                            FintrackBodyMediumText(names.ifBlank { stringResource(Res.string.tags) })
                        }
                        RecordChoice(
                            label = stringResource(Res.string.shopping_status),
                            options = listOf(false to stringResource(Res.string.shopping_not_purchased),
                                true to stringResource(Res.string.shopping_purchased)),
                            selected = checked,
                            onSelect = { checked = it }
                        )
                    }
                }

                recordDetailsHeader(details)
                if (!details.expanded) return@LazyColumn
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showCalculator = true }) {
                            FintrackBodyMediumText(stringResource(Res.string.label_calculator))
                        }
                        if (item == null && onSaveAndNext != null) {
                            TextButton(enabled = canSave, onClick = {
                                onSaveAndNext(buildItem())
                                name = ""
                                quantity = ""
                                unit = ""
                                unitPrice = ""
                                totalOverride = null
                                note = ""
                                priority = 0
                                reminderTime = null
                                checked = false
                                tags = emptySet()
                                formScope.launch {
                                    fields.scrollToItem(0)
                                    withFrameNanos { }
                                    nameFocus.requestFocus()
                                    keyboardController?.show()
                                }
                            }) {
                                FintrackBodyMediumText(stringResource(Res.string.add_and_next))
                            }
                        }
                    }
                    MostUsedCategoryChips(mostUsedCategories) { category = it }
                    MostUsedTagChips(mostUsedTags) { tag -> tags = if (tag in tags) tags - tag else tags + tag }
                }


                item {
                    TitledInput(
                        label = stringResource(Res.string.label_note),
                        value = note,
                        onValueChange = { note = it },
                        placeholder = stringResource(Res.string.hint_optional_note),
                        singleLine = false
                    )
                }

                item {
                    FintrackCard(padding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Chip(
                                active = priority == 1,
                                color = FintrackRed,
                                onClick = { priority = if (priority == 1) 0 else 1 }
                            ) {
                                FintrackLabelSmallText(
                                    text = if (priority == 1) stringResource(Res.string.priority_high) else stringResource(Res.string.priority_normal),
                                    color = if (priority == 1) Color.White else FintrackRed
                                )
                            }
                            Box(modifier = Modifier.weight(1f))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showDatePicker.value = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = if (reminderTime != null) FintrackGreen else surfaceColors.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                                FintrackLabelSmallText(
                                    text = reminderTime?.let { com.kazemieh.common.util.DateUtils.formatTimestamp(it) }
                                        ?: stringResource(Res.string.reminder),
                                    color = if (reminderTime != null) FintrackGreen else surfaceColors.text2
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerBottomSheet(
            transactionType = TransactionType.EXPENSE,
            onCategoryClick = {
                category = it
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showTagPicker) {
        TagPickerBottomSheet(
            selectedTags = tags,
            onSubmitClick = {
                tags = it ?: emptySet()
                showTagPicker = false
            },
            onDismiss = { showTagPicker = false }
        )
    }

    if (showCalculator) {
        CalculatorBottomSheet(
            initialAmount = unitPrice,
            onConfirm = {
                shoppingDecimalInput(it, maxWholeDigits = 12, maxFractionDigits = 8)?.let { value ->
                    unitPrice = value
                    totalOverride = null
                }
                showCalculator = false
            },
            onDismiss = { showCalculator = false }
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

    val tz = TimeZone.currentSystemDefault()
    val initialTime = reminderTime?.let {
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
            val base = pendingReminderDate ?: reminderTime
            if (base != null) {
                reminderTime = base + hour * 3_600_000L + minute * 60_000L
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoppingFilterBottomSheet(
    selectedCategories: Set<Category>,
    selectedTags: Set<Tag>,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onUpdate: (Set<Category>, Set<Tag>) -> Unit
) {
    SheetFrame(
        title = stringResource(Res.string.report),
        sub = stringResource(Res.string.msg_filters_combined),
        onDismiss = onDismiss,
        horizontalPadding = 20.dp,
        trailingContent = {
            TextButton(onClick = onReset) {
                FintrackLabelMediumText(
                    text = stringResource(Res.string.btn_clear_all),
                    color = FintrackRed
                )
            }
        }
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            FilterSection(title = stringResource(Res.string.category)) {
                CategoryFilterSelectionContent(
                    selectedCategories = selectedCategories,
                    selectedTransactionType = TransactionType.EXPENSE,
                    isAllSelected = selectedCategories.isEmpty(),
                    onSelectionChanged = { cats, _ ->
                        // The component uses emptySet() for isAllSelected=true.
                        onUpdate(cats, selectedTags)
                    }
                )
            }

            FilterSection(title = stringResource(Res.string.tags)) {
                TagFilterSelectionContent(
                    selectedTags = selectedTags,
                    isAllSelected = selectedTags.isEmpty(),
                    onSelectionChanged = { tags, _ ->
                        onUpdate(selectedCategories, tags)
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(FintrackGreen)
            )
            FintrackLabelMediumText(
                text = title,
                color = surfaceColors.text,
                fontWeight = FontWeight.Bold
            )
        }
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedCategoryChips(
    items: List<Category>,
    onItemClick: (Category) -> Unit
) {
    if (items.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackLabelSmallText(text = stringResource(Res.string.label_most_used), fontSize = 9.sp)
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.take(3).forEach { category ->
                Chip(color = FintrackGreen, onClick = { onItemClick(category) }) {
                    FintrackLabelSmallText(text = category.name, color = FintrackGreen, fontSize = 10.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedTagChips(
    items: List<Tag>,
    onItemClick: (Tag) -> Unit
) {
    if (items.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackLabelSmallText(text = stringResource(Res.string.label_most_used), fontSize = 9.sp)
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.take(3).forEach { tag ->
                Chip(color = FintrackGreen, onClick = { onItemClick(tag) }) {
                    FintrackLabelSmallText(text = tag.name, color = FintrackGreen, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun TitledTextFieldValueInput(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    FintrackCard(padding = 14.dp, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FintrackLabelSmallText(text = label, color = surfaceColors.text3)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = surfaceColors.text),
                keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Next else ImeAction.Default, keyboardType = keyboardType),
                keyboardActions = KeyboardActions.Default,
                cursorBrush = androidx.compose.ui.graphics.SolidColor(FintrackGreen),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.text.isEmpty()) {
                            FintrackBodyMediumText(text = placeholder, color = surfaceColors.text3)
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

@Composable
private fun TitledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    FintrackCard(padding = 14.dp, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FintrackLabelSmallText(text = label, color = surfaceColors.text3)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = surfaceColors.text),
                keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Next else ImeAction.Default, keyboardType = keyboardType),
                keyboardActions = KeyboardActions.Default,
                cursorBrush = androidx.compose.ui.graphics.SolidColor(FintrackGreen),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            FintrackBodyMediumText(text = placeholder, color = surfaceColors.text3)
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}
