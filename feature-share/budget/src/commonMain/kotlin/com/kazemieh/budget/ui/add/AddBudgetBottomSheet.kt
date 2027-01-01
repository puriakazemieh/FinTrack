package com.kazemieh.budget.ui.add

import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import com.kazemieh.designsystem.LocalSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.common.toPersianPrice
import com.kazemieh.budget.ui.periodLabel
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.jalali.JalaliCalendar
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.person.ui.list.PersonPickerBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBudgetBottomSheet(
    viewModel: AddBudgetViewModel = koinViewModel(),
    budgetWithProgress: BudgetWithProgress? = null,
    defaultStartAt: Long? = null,
    defaultRangeEnd: Long? = null,
    defaultPeriod: BudgetPeriod = BudgetPeriod.MONTHLY,
    onSaved: ((BudgetPeriod, Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currency = LocalCurrency.current
    val colors = LocalFintrackColors.current
    val datePicker = remember { mutableStateOf(false) }
    LaunchedEffect(budgetWithProgress?.budget?.id) {
        viewModel.onIntent(
            AddBudgetIntent.InitialData(
                budgetWithProgress?.budget,
                budgetWithProgress?.category,
                defaultStartAt,
                defaultRangeEnd, defaultPeriod, currency.code
            )
        )
        viewModel.onIntent(AddBudgetIntent.LoadCategories())
        viewModel.onIntent(AddBudgetIntent.LoadExtraData)
    }

    val latest by rememberUpdatedState(state)
    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                AddBudgetEffect.BudgetSaved -> {
                    onSaved?.invoke(latest.period, latest.startAt)
                    onDismiss()
                }
                is AddBudgetEffect.ShowError -> SnackbarController.showMessage(effect.message)
            }
        }
    }

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddFrame(
            title = if (budgetWithProgress == null) stringResource(Res.string.label_new_budget) else stringResource(Res.string.label_edit_budget),
            primaryLabel = stringResource(if (budgetWithProgress == null) Res.string.record_save_budget else Res.string.entity_save_changes),
            onPrimaryClick = { viewModel.onIntent(AddBudgetIntent.SaveBudget) },
            onClose = onDismiss,
            feedbackText = state.errorMessage?.asString(),
            isLoading = state.isLoading,
            backInsteadOfClose = true,
            showCloseAction = true,
            showHero = false
        ) {
            val pickerColors = FinTrackPickerColors.rainbow()
            val details = rememberRecordDetails(record = state.id)
            LazyColumn(
                state = details.list,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = LocalSpacing.current.sectionGap)
            ) {
                item {
                    LargeAmountCard(
                        verticalPadding = 0.dp,
                        label = stringResource(Res.string.budget_form_cap),
                        required = false,
                        amount = state.amount,
                        onAmountChange = { viewModel.onIntent(AddBudgetIntent.UpdateAmount(it)) },
                        onCalcClick = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.Calculator)) },
                        autoFocus = false
                    )
                }

                item {
                    val calendar = LocalCalendarSystem.current
                    val (first, end) = budgetPeriodRange(state.startAt, state.period)
                    fun date(timestamp: Long) = formatCalendarDate(timestamp, calendar).replace(" / ", " ")
                    RecordGroup {
                        RecordRow(stringResource(Res.string.review_expense_category), {
                            viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.CategoryPicker))
                        }) {
                            FintrackBodyMediumText(state.selectedCategory?.name ?: stringResource(Res.string.record_category))
                        }
                        RecordChoice(stringResource(Res.string.budget_form_period),
                            BudgetPeriod.entries.map { it to periodLabel(it) }, state.period, {
                                viewModel.onIntent(AddBudgetIntent.UpdatePeriod(it))
                            })
                        RecordRow(stringResource(Res.string.start), { datePicker.value = true }) {
                            FintrackBodyMediumText(date(first))
                        }
                        RecordRow(stringResource(Res.string.end), { datePicker.value = true }) {
                            FintrackBodyMediumText(date(end - 1))
                        }
                        RecordRow(stringResource(Res.string.budget_form_threshold), {
                            viewModel.onIntent(AddBudgetIntent.UpdateAlert(!state.isAlertEnabled))
                        }) {
                            FintrackBodyMediumText(stringResource(if (state.isAlertEnabled)
                                Res.string.budget_form_eighty else Res.string.label_inactive))
                        }
                    }
                }
                val amount = state.amount.toLongOrNull() ?: 0L
                if (state.isAlertEnabled && amount > 0) item {
                    val threshold = amount - amount / 5
                    FintrackBodyMediumText(
                        stringResource(Res.string.budget_form_notify, localizedDigits(threshold.toPersianPrice()) + " " + currency.symbol),
                        color = colors.accent,
                        modifier = Modifier.fillMaxWidth().background(colors.accentSoft, MaterialTheme.shapes.large).padding(14.dp)
                    )
                }
                recordDetailsHeader(details)
                if (!details.expanded) return@LazyColumn

                item {
                    RecordGroup(inset = false) {
                        EntityPickerField(
                            label = stringResource(Res.string.category),
                            valueText = state.selectedCategory?.name ?: stringResource(Res.string.category_choose),
                            required = true,
                            selectedIconRes = state.selectedCategory?.let { FinTrackIcons.findIcon(it.iconId).resource },
                            selectedIconTint = state.selectedCategory?.let { cat ->
                                pickerColors.firstOrNull { it.id == cat.colorId }?.color ?: FintrackGreen
                            } ?: LocalFintrackColors.current.text,
                            frequentItems = state.mostUsedCategories.take(3).map { cat ->
                                FrequentChipItem(
                                    value = cat,
                                    label = cat.name,
                                    color = pickerColors.firstOrNull { it.id == cat.colorId }?.color ?: FintrackGreen,
                                    isSelected = cat.id == state.selectedCategory?.id
                                )
                            },
                            onClick = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.CategoryPicker)) },
                            onFrequentItemClick = { viewModel.onIntent(AddBudgetIntent.SelectCategory(it)) }
                        )
                    }
                }

                item {
                    RecordGroup(inset = false) {
                        EntityPickerField(
                            label = stringResource(Res.string.source),
                            valueText = state.selectedSource?.name ?: stringResource(Res.string.all_source),
                            required = false,
                            selectedIconRes = state.selectedSource?.let { FinTrackIcons.findIcon(it.iconId).resource },
                            selectedIconTint = state.selectedSource?.let { src ->
                                pickerColors.firstOrNull { it.id == src.colorId }?.color ?: FintrackBlue
                            } ?: LocalFintrackColors.current.text,
                            frequentItems = state.mostUsedSources.take(3).map { src ->
                                FrequentChipItem(
                                    value = src,
                                    label = src.name,
                                    color = pickerColors.firstOrNull { it.id == src.colorId }?.color ?: FintrackBlue,
                                    isSelected = src.id == state.selectedSource?.id
                                )
                            },
                            onClick = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.SourcePicker)) },
                            onFrequentItemClick = { viewModel.onIntent(AddBudgetIntent.SelectSource(it)) }
                        )
                    }
                }
                item {
                    SectionContainer(
                        title = stringResource(Res.string.label_related_persons),
                        sub = stringResource(Res.string.title_person_management),
                        onAddClick = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.PersonPicker)) },
                        addLabel = stringResource(Res.string.btn_add_person)
                    ) {
                        state.selectedPersons.forEach { person ->
                            RemovableChip(
                                label = person.name,
                                color = FintrackGreen,
                                onRemove = {
                                    val newSet = state.selectedPersons.filter { it.id != person.id }.toSet()
                                    viewModel.onIntent(AddBudgetIntent.SelectPersons(newSet))
                                },
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(FintrackGreen),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        FintrackLabelSmallText(
                                            text = person.name.take(1),
                                            fontWeight = FontWeight.Bold,
                                            color = FintrackGreenDark
                                        )
                                    }
                                }
                            )
                        }
                    }
                    MostUsedPersonChips(
                        items = state.mostUsedPersons,
                        selectedItems = state.selectedPersons,
                        onItemClick = { person ->
                            val newSet = state.selectedPersons.toMutableSet()
                            if (newSet.contains(person)) newSet.remove(person) else newSet.add(person)
                            viewModel.onIntent(AddBudgetIntent.SelectPersons(newSet))
                        }
                    )
                }

                item {
                    val colors = FinTrackPickerColors.rainbow()
                    SectionContainer(
                        title = stringResource(Res.string.tags),
                        sub = stringResource(Res.string.title_tag_management),
                        onAddClick = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.TagPicker)) },
                        addLabel = stringResource(Res.string.btn_add_tag)
                    ) {
                        state.selectedTags.forEach { tag ->
                            val color = colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue
                            RemovableChip(
                                label = stringResource(Res.string.label_tag_prefix, tag.name),
                                color = color,
                                onRemove = {
                                    val newSet = state.selectedTags.filter { it.id != tag.id }.toSet()
                                    viewModel.onIntent(AddBudgetIntent.SelectTags(newSet))
                                }
                            )
                        }
                    }
                    MostUsedTagChips(
                        items = state.mostUsedTags,
                        selectedItems = state.selectedTags,
                        colors = colors,
                        onItemClick = { tag ->
                            val newSet = state.selectedTags.toMutableSet()
                            if (newSet.contains(tag)) newSet.remove(tag) else newSet.add(tag)
                            viewModel.onIntent(AddBudgetIntent.SelectTags(newSet))
                        }
                    )
                }
            }
        }
    }

    if (datePicker.value) JalaliDatePickerBottomSheet(
        openSheet = datePicker,
        initialDate = JalaliCalendar.fromTimestamp(state.baseAt),
        onConfirm = { day ->
            viewModel.onIntent(AddBudgetIntent.SetDate(day.toTimestamp()))
            datePicker.value = false
        }
    )
    when (state.topSheet) {
        AddBudgetSheet.Calculator -> {
            CalculatorBottomSheet(
                initialAmount = state.amount,
                onConfirm = {
                    viewModel.onIntent(AddBudgetIntent.UpdateAmount(it))
                    viewModel.onIntent(AddBudgetIntent.ToggleSheet(null))
                },
                onDismiss = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(null)) }
            )
        }

        AddBudgetSheet.CategoryPicker -> {
            CategoryPickerBottomSheet(
                transactionType = TransactionType.EXPENSE,
                selectedId = state.selectedCategory?.id,
                onCategoryClick = {
                    viewModel.onIntent(AddBudgetIntent.SelectCategory(it))
                    viewModel.onIntent(AddBudgetIntent.ToggleSheet(null))
                },
                onDismiss = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(null)) }
            )
        }

        AddBudgetSheet.SourcePicker -> {
            SourcePickerBottomSheet(
                onSourceClick = {
                    viewModel.onIntent(AddBudgetIntent.SelectSource(it))
                    viewModel.onIntent(AddBudgetIntent.ToggleSheet(null))
                },
                onDismiss = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(null)) }
            )
        }

        AddBudgetSheet.TagPicker -> {
            TagPickerBottomSheet(
                selectedTags = state.selectedTags,
                onSubmitClick = { tags ->
                    viewModel.onIntent(AddBudgetIntent.SelectTags(tags ?: emptySet()))
                    viewModel.onIntent(AddBudgetIntent.ToggleSheet(null))
                },
                onDismiss = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(null)) }
            )
        }

        AddBudgetSheet.PersonPicker -> {
            PersonPickerBottomSheet(
                selectedPersons = state.selectedPersons,
                onSubmitClick = { persons ->
                    viewModel.onIntent(AddBudgetIntent.SelectPersons(persons ?: emptySet()))
                    viewModel.onIntent(AddBudgetIntent.ToggleSheet(null))
                },
                onDismiss = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(null)) }
            )
        }

        null -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedTagChips(
    items: List<com.kazemieh.common.model.Tag>,
    selectedItems: Set<com.kazemieh.common.model.Tag>,
    colors: List<com.kazemieh.designsystem.picker.PickableColor>,
    onItemClick: (com.kazemieh.common.model.Tag) -> Unit
) {
    if (items.isEmpty()) return
    MostUsedRow {
        items.take(3).forEach { tag ->
            val active = selectedItems.contains(tag)
            val color = colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue
            Chip(
                color = color,
                active = active,
                onClick = { onItemClick(tag) }
            ) {
                FintrackLabelSmallText(
                    text = stringResource(Res.string.label_tag_prefix, tag.name),
                    color = color,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedPersonChips(
    items: List<com.kazemieh.common.model.Person>,
    selectedItems: Set<com.kazemieh.common.model.Person>,
    onItemClick: (com.kazemieh.common.model.Person) -> Unit
) {
    if (items.isEmpty()) return
    MostUsedRow {
        items.take(3).forEach { person ->
            val active = selectedItems.contains(person)
            Chip(
                color = FintrackGreen,
                active = active,
                onClick = { onItemClick(person) }
            ) {
                FintrackLabelSmallText(
                    text = person.name,
                    color = FintrackGreen,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedCategoryChips(
    items: List<com.kazemieh.common.model.Category>,
    onItemClick: (com.kazemieh.common.model.Category) -> Unit
) {
    if (items.isEmpty()) return
    MostUsedRow {
        items.take(3).forEach { category ->
            Chip(color = FintrackGreen, onClick = { onItemClick(category) }) {
                FintrackLabelSmallText(text = category.name, color = FintrackGreen, fontSize = 10.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedSourceChips(
    items: List<com.kazemieh.common.model.Source>,
    onItemClick: (com.kazemieh.common.model.Source) -> Unit
) {
    if (items.isEmpty()) return
    MostUsedRow {
        items.take(3).forEach { source ->
            Chip(color = FintrackBlue, onClick = { onItemClick(source) }) {
                FintrackLabelSmallText(text = source.name, color = FintrackBlue, fontSize = 10.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedRow(content: @Composable () -> Unit) {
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
            content()
        }
    }
}

@Composable
private fun PickerValue(
    label: String,
    icon: Any? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackBodyMediumText(
            text = label,
            fontWeight = FontWeight.SemiBold
        )
        when (icon) {
            is org.jetbrains.compose.resources.DrawableResource -> {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            else -> {
                Icon(
                    painter = painterResource(Res.drawable.ic_1),
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
