package com.kazemieh.budget.ui.add

import com.kazemieh.designsystem.component.surface.RecordQuickChoices

import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import com.kazemieh.designsystem.LocalSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.person.ui.list.PersonPickerBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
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
                        required = true,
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
                        RecordRow(stringResource(Res.string.review_expense_category), required = true, onClick = {
                            viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.CategoryPicker))
                        }) {
                            FintrackBodyMediumText(state.selectedCategory?.name ?: stringResource(Res.string.record_category))
                        }
                        RecordQuickChoices(state.mostUsedCategories, { it.name }, { it.id == state.selectedCategory?.id }) {
                            viewModel.onIntent(AddBudgetIntent.SelectCategory(it))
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
                    RecordGroup {
                        RecordRow(stringResource(Res.string.entry_source), onClick = {
                            viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.SourcePicker))
                        }) {
                            FintrackBodyMediumText(state.selectedSource?.name ?: stringResource(Res.string.all_source))
                        }
                        RecordQuickChoices(state.mostUsedSources, { it.name }, { it.id == state.selectedSource?.id }) {
                            viewModel.onIntent(AddBudgetIntent.SelectSource(it))
                        }
                    }
                }
                item {
                    RecordGroup {
                        RecordRow(stringResource(Res.string.label_related_persons), onClick = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.PersonPicker)) }) {
                            FintrackBodyMediumText(state.selectedPersons.joinToString(" · ") { it.name }
                                .ifBlank { stringResource(Res.string.btn_add_person) })
                        }
                        RecordQuickChoices(state.mostUsedPersons, { it.name },
                            { choice -> state.selectedPersons.any { it.id == choice.id } }) { person ->
                            val current = state.selectedPersons
                            val chosen = current.firstOrNull { it.id == person.id }
                            val updated = if (chosen == null) current + person else current - chosen
                            viewModel.onIntent(AddBudgetIntent.SelectPersons(updated))
                        }
                    }
                }
                item {
                    RecordGroup {
                        RecordRow(stringResource(Res.string.tags), onClick = { viewModel.onIntent(AddBudgetIntent.ToggleSheet(AddBudgetSheet.TagPicker)) }) {
                            FintrackBodyMediumText(state.selectedTags.joinToString(" · ") { it.name }
                                .ifBlank { stringResource(Res.string.btn_add_tag) })
                        }
                        RecordQuickChoices(state.mostUsedTags, { it.name },
                            { choice -> state.selectedTags.any { it.id == choice.id } }) { tag ->
                            val current = state.selectedTags
                            val chosen = current.firstOrNull { it.id == tag.id }
                            val updated = if (chosen == null) current + tag else current - chosen
                            viewModel.onIntent(AddBudgetIntent.SelectTags(updated))
                        }
                    }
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
