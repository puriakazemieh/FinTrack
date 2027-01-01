package com.kazemieh.debt.ui.add

import com.kazemieh.designsystem.component.surface.requiredFormFields

import com.kazemieh.designsystem.component.surface.RecordQuickChoices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.persiandatetime.extensions.toEpochMilliseconds
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.jalali.JalaliCalendar
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.person.ui.list.PersonPickerSingleBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddDebtBottomSheet(
    onDismiss: () -> Unit,
    debtId: Long? = null,
    personId: Long? = null,
    initialType: DebtType = DebtType.OWED_BY_ME,
    viewModel: AddDebtViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var saveError by remember(debtId) { mutableStateOf<com.kazemieh.designsystem.component.model.UiText?>(null) }

    LaunchedEffect(debtId, personId) {
        if (debtId != null) {
            viewModel.onIntent(AddDebtIntent.LoadDebt(debtId))
        } else {
            viewModel.onIntent(AddDebtIntent.Reset)
            viewModel.onIntent(AddDebtIntent.SetType(initialType))
            if (personId != null) {
                viewModel.onIntent(AddDebtIntent.SetPersonById(personId))
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                AddDebtEffect.Saved -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            onDismiss()
                        }
                    }
                }
                AddDebtEffect.OnDismiss -> {
                    onDismiss()
                }
                is AddDebtEffect.ShowMessage -> saveError = effect.message
            }
        }
    }

    var showPersonPicker by remember { mutableStateOf(false) }
    var showSourcePicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showTagPicker by remember { mutableStateOf(false) }
    val showDueDatePicker = remember { mutableStateOf(false) }
    val showDatePicker = remember { mutableStateOf(false) }
    val showTimePicker = remember { mutableStateOf(false) }
    var showReminderOptions by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    val calendar = com.kazemieh.designsystem.LocalCalendarSystem.current
    fun dateText(timestamp: Long) = com.kazemieh.designsystem.formatCalendarDate(timestamp, calendar).replace(" / ", " ")
    fun preparePicker() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        onDismissRequest = { if (!state.isLoading) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddFrame(
            title = stringResource(when {
                debtId != null -> Res.string.edit
                state.type == DebtType.OWED_TO_ME -> Res.string.debt_form_register_credit
                else -> Res.string.list_create_debt
            }),
            primaryLabel = stringResource(Res.string.save_),
            feedbackText = saveError?.asString(),
            primaryEnabled = !state.isLoading,
            validationMessage = requiredFormFields(
                ((state.amount.toLongOrNull() ?: 0) > 0) to Res.string.debt_amount,
                (state.person?.id != null) to Res.string.person_name
            ),
            isLoading = state.isLoading,
            onPrimaryClick = {
                saveError = null
                focusManager.clearFocus()
                keyboardController?.hide()
                viewModel.onIntent(AddDebtIntent.Submit)
            },
            onClose = onDismiss,
            backInsteadOfClose = true,
            showCloseAction = true,
            showHero = false
        ) {
            val details = rememberRecordDetails(record = state.debtId)
            LazyColumn(
                state = details.list,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = LocalSpacing.current.sectionGap)
            ) {
                item {
                    LargeAmountCard(
                        amount = state.amount,
                        onAmountChange = { viewModel.onIntent(AddDebtIntent.SetAmount(it)) },
                        label = stringResource(Res.string.debt_amount),
                        autoFocus = false,
                        required = true,
                        verticalPadding = 0.dp,
                        suffixLabel = if (state.debtId != null) localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(state.currencyCode)) else null,
                        onCalcClick = { showCalculator = true }
                    )
                }

                item {
                    RecordGroup {
                        DebtTypeSelector(state.type) { viewModel.onIntent(AddDebtIntent.SetType(it)) }
                        RecordRow(stringResource(Res.string.person_name), required = true, onClick = {
                            preparePicker()
                            showPersonPicker = true
                        }) {
                            FintrackBodyMediumText(state.person?.name ?: stringResource(Res.string.person_choose))
                        }
                        RecordQuickChoices(state.mostUsedPersons, { it.name }, { state.person?.id == it.id }) { viewModel.onIntent(AddDebtIntent.SetPerson(it)) }
                        RecordRow(stringResource(Res.string.debt_form_due), onClick = {
                            preparePicker()
                            showDueDatePicker.value = true
                        }) {
                            FintrackBodyMediumText(state.dueDate?.let(::dateText) ?: stringResource(Res.string.label_optional))
                        }
                        RecordInput(
                            label = stringResource(Res.string.debt_form_description),
                            value = state.description,
                            placeholder = stringResource(Res.string.hint_transaction_description),
                            multiline = true,
                            showKeyboardOnRowTap = true
                        ) { if (it.length <= 250) viewModel.onIntent(AddDebtIntent.SetDescription(it)) }
                        RecordRow(stringResource(Res.string.entry_source), onClick = {
                            preparePicker()
                            showSourcePicker = true
                        }) {
                            FintrackBodyMediumText(state.source?.name ?: stringResource(Res.string.select_source))
                        }
                        RecordQuickChoices(state.mostUsedSources, { it.name }, { state.source?.id == it.id }) { viewModel.onIntent(AddDebtIntent.SetSource(it)) }
                        RecordRow(stringResource(Res.string.reminder), onClick = {
                            preparePicker()
                            showReminderOptions = !showReminderOptions
                        }) {
                            FintrackBodyMediumText(if (state.reminderEnabled) localizedDigits(
                                com.kazemieh.common.util.DateUtils.formatTime(state.dueDate ?: state.date))
                                else stringResource(Res.string.label_inactive))
                        }
                        if (showReminderOptions) {
                            RecordSwitch(stringResource(Res.string.debt_reminder_settings), state.reminderEnabled) {
                                viewModel.onIntent(AddDebtIntent.SetReminderEnabled(it))
                            }
                            if (state.reminderEnabled) {
                                RecordRow(stringResource(Res.string.label_time), onClick = {
                                    preparePicker()
                                    showTimePicker.value = true
                                }) {
                                    FintrackBodyMediumText(localizedDigits(
                                        com.kazemieh.common.util.DateUtils.formatTime(state.dueDate ?: state.date)))
                                }
                            }
                        }
                    }
                }

                recordDetailsHeader(details)
                if (!details.expanded) return@LazyColumn

                item {
                    RecordGroup {
                        RecordRow(stringResource(Res.string.date), onClick = {
                            preparePicker()
                            showDatePicker.value = true
                        }) {
                            FintrackBodyMediumText(dateText(state.date))
                        }
                        RecordRow(stringResource(Res.string.review_expense_category), onClick = {
                            preparePicker()
                            showCategoryPicker = true
                        }) {
                            FintrackBodyMediumText(state.category?.name ?: stringResource(Res.string.select_category))
                        }
                        RecordQuickChoices(state.mostUsedCategories, { it.name }, { state.category?.id == it.id }) { viewModel.onIntent(AddDebtIntent.SetCategory(it)) }
                        RecordRow(stringResource(Res.string.tags), onClick = {
                            preparePicker()
                            showTagPicker = true
                        }) {
                            FintrackBodyMediumText(state.tags.joinToString { it.name }
                                .ifBlank { stringResource(Res.string.btn_add_tag) })
                        }
                        RecordQuickChoices(state.mostUsedTags, { it.name }, { item -> state.tags.any { it.id == item.id } }) { tag ->
                            val selected = state.tags.firstOrNull { it.id == tag.id }
                            viewModel.onIntent(AddDebtIntent.SetTags(if (selected == null) state.tags + tag else state.tags - selected))
                        }
                        if (state.dueDate != null && !state.reminderEnabled) {
                            TextButton(onClick = { viewModel.onIntent(AddDebtIntent.SetDueDate(null)) }) {
                                Text(stringResource(Res.string.debt_clear_due_date))
                            }
                        }
                    }
                }


            }
        }

        if (showPersonPicker) {
            PersonPickerSingleBottomSheet(
                onPersonClick = {
                    viewModel.onIntent(AddDebtIntent.SetPerson(it))
                    showPersonPicker = false
                },
                onDismiss = { showPersonPicker = false }
            )
        }
        if (showCategoryPicker) {
            val transactionType = if (state.type == DebtType.OWED_TO_ME) TransactionType.INCOME else TransactionType.EXPENSE
            CategoryPickerBottomSheet(transactionType = transactionType, onCategoryClick = { viewModel.onIntent(AddDebtIntent.SetCategory(it)); showCategoryPicker = false }, onDismiss = { showCategoryPicker = false })
        }
        if (showSourcePicker) {
            SourcePickerBottomSheet(onSourceClick = { viewModel.onIntent(AddDebtIntent.SetSource(it)); showSourcePicker = false }, onDismiss = { showSourcePicker = false })
        }
        if (showTagPicker) {
            TagPickerBottomSheet(selectedTags = state.tags, onSubmitClick = { viewModel.onIntent(AddDebtIntent.SetTags(it ?: emptySet())); showTagPicker = false }, onDismiss = { showTagPicker = false })
        }
        com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet(
            openSheet = showTimePicker,
            initialTime = com.kazemieh.common.util.DateUtils.timeOfDay(state.dueDate ?: state.date),
            onConfirm = { time ->
                val parts = time.split(":")
                viewModel.onIntent(AddDebtIntent.SetReminderTime(parts[0].toInt(), parts[1].toInt()))
            }
        )
        JalaliDatePickerBottomSheet(
            openSheet = showDueDatePicker,
            initialDate = JalaliCalendar.fromTimestamp(state.dueDate ?: state.date),
            onConfirm = { day ->
                val zone = TimeZone.currentSystemDefault()
                val time = Instant.fromEpochMilliseconds(state.dueDate ?: state.date).toPersianDateTime(zone)
                val selected = Instant.fromEpochMilliseconds(day.toTimestamp()).toPersianDateTime(zone)
                val due = selected.copy(hour = time.hour, minute = time.minute, second = 0)
                viewModel.onIntent(AddDebtIntent.SetDueDate(due.toEpochMilliseconds(zone)))
            }
        )
        JalaliDatePickerBottomSheet(
            openSheet = showDatePicker,
            initialDate = JalaliCalendar.fromTimestamp(state.date),
            onConfirm = { viewModel.onIntent(AddDebtIntent.SetDate(it.toTimestamp())) }
        )
        if (showCalculator) {
            CalculatorBottomSheet(
                initialAmount = state.amount,
                onConfirm = {
                    viewModel.onIntent(AddDebtIntent.SetAmount(it))
                    showCalculator = false
                },
                onDismiss = { showCalculator = false }
            )
        }
    }
}

@Composable
private fun DebtTypeSelector(
    selected: DebtType,
    onSelect: (DebtType) -> Unit
) {
    RecordChoice(
        label = stringResource(Res.string.label_type),
        options = listOf(
            DebtType.OWED_BY_ME to stringResource(Res.string.debt_list_payable_label),
            DebtType.OWED_TO_ME to stringResource(Res.string.debt_list_receivable_label)
        ),
        selected = selected,
        onSelect = onSelect
    )
}
