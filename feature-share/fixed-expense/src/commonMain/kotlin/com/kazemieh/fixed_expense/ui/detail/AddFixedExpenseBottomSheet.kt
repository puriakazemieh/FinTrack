package com.kazemieh.fixed_expense.ui.detail

import com.kazemieh.designsystem.component.withContentAlignment
import com.kazemieh.designsystem.component.surface.requiredFormFields
import fintrack.core.designsystem.generated.resources.amount
import fintrack.core.designsystem.generated.resources.hint_optional_note

import com.kazemieh.designsystem.component.surface.RecordQuickChoices

import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.RecordInput
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.RecordSwitch
import com.kazemieh.designsystem.component.surface.RecordChoice
import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet
import com.kazemieh.money.CurrencyProvider
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.toInstant
import fintrack.core.designsystem.generated.resources.reminder
import fintrack.core.designsystem.generated.resources.action_select_date
import fintrack.core.designsystem.generated.resources.label_time
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.RecurrenceType
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.Field
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.LargeAmountCard
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.person.ui.list.PersonPickerBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import com.kazemieh.jalali.JalaliCalendar
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.list_create_fixed
import fintrack.core.designsystem.generated.resources.fixed_title_hint
import fintrack.core.designsystem.generated.resources.fixed_due_date
import fintrack.core.designsystem.generated.resources.entry_source
import fintrack.core.designsystem.generated.resources.label_inactive
import fintrack.core.designsystem.generated.resources.fixed_enable_reminder
import fintrack.core.designsystem.generated.resources.fixed_frequency
import fintrack.core.designsystem.generated.resources.action_clear
import fintrack.core.designsystem.generated.resources.btn_add_person
import fintrack.core.designsystem.generated.resources.btn_add_tag
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.edit
import fintrack.core.designsystem.generated.resources.frequency_daily
import fintrack.core.designsystem.generated.resources.frequency_monthly
import fintrack.core.designsystem.generated.resources.frequency_weekly
import fintrack.core.designsystem.generated.resources.frequency_yearly
import fintrack.core.designsystem.generated.resources.guide_fixed_expense_auto_post
import fintrack.core.designsystem.generated.resources.hint_transaction_description
import fintrack.core.designsystem.generated.resources.ic_1
import fintrack.core.designsystem.generated.resources.label_auto_post_enabled
import fintrack.core.designsystem.generated.resources.label_char_count_limit
import fintrack.core.designsystem.generated.resources.label_end_date
import fintrack.core.designsystem.generated.resources.label_no_end_date
import fintrack.core.designsystem.generated.resources.label_note
import fintrack.core.designsystem.generated.resources.label_related_persons
import fintrack.core.designsystem.generated.resources.label_title
import fintrack.core.designsystem.generated.resources.persons
import fintrack.core.designsystem.generated.resources.save_
import fintrack.core.designsystem.generated.resources.select_category
import fintrack.core.designsystem.generated.resources.select_source
import fintrack.core.designsystem.generated.resources.source
import fintrack.core.designsystem.generated.resources.start
import fintrack.core.designsystem.generated.resources.tags
import fintrack.core.designsystem.generated.resources.review_expense_category
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFixedExpenseBottomSheet(
    onDismiss: () -> Unit,
    expenseId: Long? = null,
    viewModel: AddFixedExpenseViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isTargetReady = state.expenseId == expenseId
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(expenseId) {
        if (expenseId != null) {
            viewModel.onIntent(AddFixedExpenseIntent.LoadExpense(expenseId))
        } else {
            viewModel.onIntent(AddFixedExpenseIntent.Reset)
        }
    }

    var submitError by remember(expenseId) { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                AddFixedExpenseEffect.Saved -> onDismiss()
                is AddFixedExpenseEffect.Error -> {
                    submitError = getString(effect.messageRes)
                }
            }
        }
    }

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showSourcePicker by remember { mutableStateOf(false) }
    val showStartDatePicker = remember { mutableStateOf(false) }
    val showEndDatePicker = remember { mutableStateOf(false) }
    val showReminderDatePicker = remember { mutableStateOf(false) }
    val showReminderTimePicker = remember { mutableStateOf(false) }
    var showReminderSettings by remember { mutableStateOf(false) }
    val reminderAt = state.reminderTime ?: state.nextDueDate
    val reminderDateTime = Instant.fromEpochMilliseconds(reminderAt).toLocalDateTime(TimeZone.currentSystemDefault())
    var showTagPicker by remember { mutableStateOf(false) }
    var showPersonPicker by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Box {
            AddFrame(
                title = if (expenseId == null) stringResource(Res.string.list_create_fixed)
                else stringResource(Res.string.edit),
                primaryLabel = stringResource(Res.string.save_),
                primaryEnabled = isTargetReady && !state.isLoading && !state.isUnavailable,
                isLoading = state.isLoading || !isTargetReady,
                feedbackText = if (isTargetReady) submitError ?: state.loadError?.asString() else null,
                validationMessage = requiredFormFields(
                    state.title.isNotBlank() to Res.string.label_title,
                    (state.amount.toLongOrNull() != null) to Res.string.amount,
                    (!state.isAutoPostEnabled || state.category?.id != null) to Res.string.review_expense_category
                ),
                onPrimaryClick = {
                    submitError = null
                    viewModel.onIntent(AddFixedExpenseIntent.Submit)
                },
                onClose = onDismiss,
                backInsteadOfClose = true,
                showCloseAction = true,
                showHero = false
            ) {
                if (!isTargetReady || state.isLoading || state.isUnavailable) return@AddFrame
                val details = rememberRecordDetails(record = state.expenseId)
                LazyColumn(
                    state = details.list,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = LocalSpacing.current.sectionGap)
                ) {
                    item(key = "amount") {
                        LargeAmountCard(
                            amount = state.amount,
                            onAmountChange = { viewModel.onIntent(AddFixedExpenseIntent.SetAmount(it)) },
                            onCalcClick = { showCalculator = true },
                            suffixLabel = if (state.expenseId != null) CurrencyProvider.allCurrencies.firstOrNull { it.code == state.currencyCode }?.symbol ?: state.currencyCode else null,
                            autoFocus = false,
                            required = true,
                            verticalPadding = 0.dp
                        )
                    }

                    item {
                        RecordGroup {
                            RecordInput(
                                label = stringResource(Res.string.label_title),
                                required = true,
                                value = state.title,
                                placeholder = stringResource(Res.string.fixed_title_hint),
                                onChange = { viewModel.onIntent(AddFixedExpenseIntent.SetTitle(it)) }
                            )
                            RecurrenceSelector(selected = state.recurrence) {
                                viewModel.onIntent(AddFixedExpenseIntent.SetRecurrence(it))
                            }
                            RecordRow(
                                label = stringResource(if (expenseId == null) Res.string.fixed_due_date else Res.string.start),
                                onClick = { showStartDatePicker.value = true }
                            ) {
                                FintrackBodyMediumText(state.startDate.toDisplayDate())
                            }
                            RecordRow(stringResource(Res.string.review_expense_category), required = state.isAutoPostEnabled, onClick = { showCategoryPicker = true }) {
                                FintrackBodyMediumText(state.category?.name ?: stringResource(Res.string.select_category))
                            }
                            RecordQuickChoices(state.mostUsedCategories, { it.name }, { state.category?.id == it.id }) { viewModel.onIntent(AddFixedExpenseIntent.SetCategory(it)) }
                            RecordRow(stringResource(Res.string.entry_source), onClick = { showSourcePicker = true }) {
                                FintrackBodyMediumText(state.source?.name ?: stringResource(Res.string.select_source))
                            }
                            RecordQuickChoices(state.mostUsedSources, { it.name }, { state.source?.id == it.id }) { viewModel.onIntent(AddFixedExpenseIntent.SetSource(it)) }
                            RecordRow(stringResource(Res.string.reminder),
                                onClick = { showReminderSettings = !showReminderSettings }) {
                                FintrackBodyMediumText(
                                    if (state.reminderEnabled) reminderAt.toDisplayDate()
                                    else stringResource(Res.string.label_inactive)
                                )
                            }
                            if (showReminderSettings) {
                                RecordSwitch(stringResource(Res.string.fixed_enable_reminder), state.reminderEnabled) {
                                    viewModel.onIntent(AddFixedExpenseIntent.SetReminderEnabled(it))
                                }
                                if (state.reminderEnabled) {
                                    RecordRow(stringResource(Res.string.action_select_date),
                                        onClick = { showReminderDatePicker.value = true }) {
                                        FintrackBodyMediumText(reminderAt.toDisplayDate())
                                    }
                                    RecordRow(stringResource(Res.string.label_time),
                                        onClick = { showReminderTimePicker.value = true }) {
                                        FintrackBodyMediumText(localizedDigits(
                                            reminderDateTime.hour.toString().padStart(2, '0') + ":" +
                                                reminderDateTime.minute.toString().padStart(2, '0')
                                        ))
                                    }
                                }
                            }
                        }
                    }

                    recordDetailsHeader(details)
                    if (!details.expanded) return@LazyColumn



                    item {
                        RecordGroup(inset = false) {
                            Field(
                                label = stringResource(Res.string.label_end_date),
                                onClick = { showEndDatePicker.value = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PickerValue(
                                        label = state.endDate?.toDisplayDate()
                                            ?: stringResource(Res.string.label_no_end_date),
                                        icon = Icons.Default.DateRange
                                    )
                                    if (state.endDate != null) {
                                        FintrackLabelSmallText(
                                            text = stringResource(Res.string.action_clear),
                                            color = FintrackGreen,
                                            modifier = Modifier.clickable {
                                                viewModel.onIntent(AddFixedExpenseIntent.SetEndDate(null))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        RecordGroup {
                            RecordRow(stringResource(Res.string.tags), onClick = { showTagPicker = true }) {
                                FintrackBodyMediumText(state.tags.joinToString(" · ") { it.name }
                                    .ifBlank { stringResource(Res.string.btn_add_tag) })
                            }
                            RecordQuickChoices(state.mostUsedTags, { it.name },
                                { choice -> state.tags.any { it.id == choice.id } }) { tag ->
                                val current = state.tags
                                val chosen = current.firstOrNull { it.id == tag.id }
                                val updated = if (chosen == null) current + tag else current - chosen
                                viewModel.onIntent(AddFixedExpenseIntent.SetTags(updated))
                            }
                        }
                    }
                    item {
                        RecordGroup {
                            RecordRow(stringResource(Res.string.label_related_persons), onClick = { showPersonPicker = true }) {
                                FintrackBodyMediumText(state.persons.joinToString(" · ") { it.name }
                                    .ifBlank { stringResource(Res.string.btn_add_person) })
                            }
                            RecordQuickChoices(state.mostUsedPersons, { it.name },
                                { choice -> state.persons.any { it.id == choice.id } }) { person ->
                                val current = state.persons
                                val chosen = current.firstOrNull { it.id == person.id }
                                val updated = if (chosen == null) current + person else current - chosen
                                viewModel.onIntent(AddFixedExpenseIntent.SetPersons(updated))
                            }
                        }
                    }

                    item {
                        RecordGroup {
                            RecordSwitch(stringResource(Res.string.label_auto_post_enabled), state.isAutoPostEnabled) {
                                viewModel.onIntent(AddFixedExpenseIntent.SetAutoPost(it))
                            }
                            FintrackLabelSmallText(
                                stringResource(Res.string.guide_fixed_expense_auto_post),
                                modifier = Modifier.padding(bottom = 8.dp),
                                color = LocalFintrackColors.current.text2
                            )
                            RecordInput(stringResource(Res.string.label_note), state.description,
                                placeholder = stringResource(Res.string.hint_optional_note), multiline = true) {
                                viewModel.onIntent(AddFixedExpenseIntent.SetDescription(it))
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
                viewModel.onIntent(AddFixedExpenseIntent.SetCategory(it))
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showSourcePicker) {
        SourcePickerBottomSheet(
            onSourceClick = {
                viewModel.onIntent(AddFixedExpenseIntent.SetSource(it))
                showSourcePicker = false
            },
            onDismiss = { showSourcePicker = false }
        )
    }

    if (showTagPicker) {
        TagPickerBottomSheet(
            selectedTags = state.tags,
            onSubmitClick = {
                viewModel.onIntent(AddFixedExpenseIntent.SetTags(it ?: emptySet()))
                showTagPicker = false
            },
            onDismiss = { showTagPicker = false }
        )
    }

    if (showPersonPicker) {
        PersonPickerBottomSheet(
            selectedPersons = state.persons,
            onSubmitClick = {
                viewModel.onIntent(AddFixedExpenseIntent.SetPersons(it ?: emptySet()))
                showPersonPicker = false
            },
            onDismiss = { showPersonPicker = false }
        )
    }

    JalaliDatePickerBottomSheet(
        openSheet = showStartDatePicker,
        initialDate = JalaliCalendar.fromTimestamp(state.startDate),
        onConfirm = { viewModel.onIntent(AddFixedExpenseIntent.SetStartDate(it.toTimestamp())) }
    )
    JalaliDatePickerBottomSheet(
        openSheet = showEndDatePicker,
        initialDate = JalaliCalendar.fromTimestamp(state.endDate ?: state.startDate),
        disableBeforeDate = JalaliCalendar.fromTimestamp(state.startDate),
        onConfirm = { viewModel.onIntent(AddFixedExpenseIntent.SetEndDate(it.toTimestamp())) }
    )
    JalaliDatePickerBottomSheet(
        openSheet = showReminderDatePicker,
        initialDate = JalaliCalendar.fromTimestamp(reminderAt),
        onConfirm = {
            val tz = TimeZone.currentSystemDefault()
            val date = Instant.fromEpochMilliseconds(it.toTimestamp()).toLocalDateTime(tz).date
            viewModel.onIntent(AddFixedExpenseIntent.SetReminderTime(
                LocalDateTime(date, reminderDateTime.time).toInstant(tz).toEpochMilliseconds()
            ))
        }
    )
    FintrackTimePickerBottomSheet(
        openSheet = showReminderTimePicker,
        initialTime = reminderDateTime.hour.toString().padStart(2, '0') + ":" + reminderDateTime.minute.toString().padStart(2, '0'),
        onConfirm = { value ->
            val time = LocalTime.parse(value)
            viewModel.onIntent(AddFixedExpenseIntent.SetReminderTime(
                LocalDateTime(reminderDateTime.date, time).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
            ))
        }
    )

    if (showCalculator) {
        CalculatorBottomSheet(
            initialAmount = state.amount,
            onConfirm = {
                viewModel.onIntent(AddFixedExpenseIntent.SetAmount(it))
                showCalculator = false
            },
            onDismiss = { showCalculator = false }
        )
    }
}

@Composable
private fun Long.toDisplayDate(): String =
    localizedDigits(formatCalendarDate(this, LocalCalendarSystem.current).replace(" / ", " "))

@Composable
private fun RecurrenceSelector(
    selected: RecurrenceType,
    onSelect: (RecurrenceType) -> Unit
) {
    val types = listOf(
        RecurrenceType.DAILY to Res.string.frequency_daily,
        RecurrenceType.WEEKLY to Res.string.frequency_weekly,
        RecurrenceType.MONTHLY to Res.string.frequency_monthly,
        RecurrenceType.YEARLY to Res.string.frequency_yearly
    )
    RecordChoice(
        label = stringResource(Res.string.fixed_frequency),
        options = types.map { (value, label) -> value to stringResource(label) },
        selected = selected,
        onSelect = onSelect
    )
}

@Composable
private fun NoteCard(
    value: String,
    onValueChange: (String) -> Unit
) {
    FintrackCard(padding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FintrackLabelSmallText(text = stringResource(Res.string.label_note))
                FintrackLabelSmallText(
                    text = stringResource(
                        Res.string.label_char_count_limit,
                        value.length.toLong().toPersianDigits(),
                        250.toLong().toPersianDigits()
                    )
                )
            }
            BasicTextField(
                value = value,
                onValueChange = { if (it.length <= 250) onValueChange(it) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LocalFintrackColors.current.text).withContentAlignment(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(FintrackGreen),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) {
                        if (value.isEmpty()) {
                            FintrackBodyMediumText(
                                text = stringResource(Res.string.hint_transaction_description)
                            )
                        }
                        innerTextField()
                    }
                }
            )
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
        FintrackBodyMediumText(text = label, fontWeight = FontWeight.SemiBold)
        when (icon) {
            is org.jetbrains.compose.resources.DrawableResource -> {
                Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(16.dp))
            }

            is ImageVector -> {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
            }

            else -> {
                Icon(painter = painterResource(Res.drawable.ic_1), contentDescription = null, modifier = Modifier.size(13.dp))
            }
        }
    }
}
