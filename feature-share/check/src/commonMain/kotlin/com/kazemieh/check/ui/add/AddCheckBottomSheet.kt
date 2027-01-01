package com.kazemieh.check.ui.add

import com.kazemieh.designsystem.component.surface.RecordSwitch
import com.kazemieh.designsystem.component.surface.RecordChoice
import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.LocalSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.PersianNumberTransformation
import com.kazemieh.designsystem.component.surface.RecordInput
import com.kazemieh.designsystem.component.surface.RecordRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.persiandatetime.extensions.toDateString
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.designsystem.component.surface.Field
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.LargeAmountCard
import com.kazemieh.designsystem.component.surface.RemovableChip
import com.kazemieh.designsystem.component.surface.SectionContainer
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.jalali.JalaliCalendar
import com.kazemieh.person.ui.list.PersonPickerSingleBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.*
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddCheckBottomSheet(
    onDismiss: () -> Unit,
    checkId: Long? = null,
    viewModel: AddCheckViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun open(sheet: AddCheckSheet) {
        focus.clearFocus(force = true)
        keyboard?.hide()
        viewModel.onIntent(AddCheckIntent.ToggleSheet(sheet))
    }
    var showReminderSettings by remember(checkId) { mutableStateOf(false) }
    val calendar = LocalCalendarSystem.current
    @Composable
    fun dateString(timestamp: Long) = localizedDigits(formatCalendarDate(timestamp, calendar).replace(" / ", " "))

    LaunchedEffect(checkId) {
        if (checkId == null) viewModel.onIntent(AddCheckIntent.Reset)
        else viewModel.onIntent(AddCheckIntent.LoadCheck(checkId))
    }
    LaunchedEffect(Unit) {
        viewModel.effect.collect { if (it is AddCheckEffect.Saved) onDismiss() }
    }

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = { if (!state.isSaving) onDismiss() },
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddFrame(
            title = stringResource(if (checkId == null) Res.string.list_create_check else Res.string.edit),
            primaryLabel = stringResource(Res.string.save_),
            primaryEnabled = !state.isSaving && state.checkId == checkId && state.person?.id != null &&
                (state.amount.toLongOrNull() ?: 0L) > 0L,
            isLoading = state.isSaving,
            feedbackText = if (state.saveFailed) stringResource(Res.string.entity_save_failed) else null,
            onPrimaryClick = { viewModel.onIntent(AddCheckIntent.Submit) },
            onClose = onDismiss,
            backInsteadOfClose = true,
            showCloseAction = true,
            showHero = false
        ) {
            val details = rememberRecordDetails(record = state.checkId)
            LazyColumn(
                state = details.list,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = LocalSpacing.current.sectionGap)
            ) {
                item {
                    LargeAmountCard(
                        amount = state.amount,
                        onAmountChange = { viewModel.onIntent(AddCheckIntent.SetAmount(it)) },
                        onCalcClick = null,
                        autoFocus = false,
                        required = false,
                        verticalPadding = 10.dp,
                        suffixLabel = if (checkId == null) null else localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(state.currencyCode))
                    )
                }
                item {
                    RecordGroup {
                        CheckTypeSelector(state.isIncoming) { viewModel.onIntent(AddCheckIntent.SetIsIncoming(it)) }
                        RecordInput(
                            label = stringResource(Res.string.check_serial_number),
                            value = state.serialNumber,
                            keyboard = KeyboardType.Number,
                            transformation = PersianNumberTransformation(),
                            placeholder = stringResource(Res.string.label_optional),
                            showKeyboardOnRowTap = true,
                            onChange = { viewModel.onIntent(AddCheckIntent.SetSerialNumber(it)) }
                        )
                        RecordRow(stringResource(if (state.isIncoming) Res.string.check_issuer else Res.string.check_payee),
                            onClick = { open(AddCheckSheet.PersonPicker) }) {
                            FintrackBodyMediumText(state.person?.name ?: stringResource(Res.string.person_choose))
                        }
                        RecordRow(stringResource(Res.string.check_collection_date), onClick = { open(AddCheckSheet.DueDatePicker) }) {
                            FintrackBodyMediumText(dateString(state.dueDate))
                        }
                        RecordRow(stringResource(Res.string.entry_source), onClick = { open(AddCheckSheet.SourcePicker) }) {
                            FintrackBodyMediumText(state.source?.name ?: stringResource(Res.string.select_source))
                        }
                        RecordRow(stringResource(Res.string.reminder),
                            onClick = { showReminderSettings = !showReminderSettings }) {
                            FintrackBodyMediumText(
                                if (state.reminderEnabled) checkReminderLabel(state.reminderDaysBefore)
                                else stringResource(Res.string.label_inactive)
                            )
                        }
                        if (showReminderSettings) {
                            RecordSwitch(stringResource(Res.string.check_enable_reminder), state.reminderEnabled) {
                                viewModel.onIntent(AddCheckIntent.SetReminderEnabled(it))
                            }
                            if (state.reminderEnabled) {
                                val days = (listOf(0, 1, 3, 7) + state.reminderDaysBefore).distinct()
                                RecordChoice(
                                    label = stringResource(Res.string.check_reminder_timing),
                                    options = days.map { it to checkReminderLabel(it) },
                                    selected = state.reminderDaysBefore,
                                    onSelect = { viewModel.onIntent(AddCheckIntent.SetReminderDaysBefore(it)) }
                                )
                                RecordRow(stringResource(Res.string.label_time), onClick = { open(AddCheckSheet.ReminderTimePicker) }) {
                                    FintrackBodyMediumText(localizedDigits(DateUtils.formatTime(state.dueDate)))
                                }
                            }
                        }
                    }
                }
                recordDetailsHeader(details)
                if (!details.expanded) return@LazyColumn

                item {
                    RecordGroup {
                        RecordRow(stringResource(Res.string.label_issue_date), onClick = { open(AddCheckSheet.IssueDatePicker) }) {
                            FintrackBodyMediumText(dateString(state.date))
                        }
                        RecordRow(stringResource(Res.string.review_expense_category), onClick = { open(AddCheckSheet.CategoryPicker) }) {
                            FintrackBodyMediumText(state.category?.name ?: stringResource(Res.string.select_category))
                        }
                        RecordRow(stringResource(Res.string.tags), onClick = { open(AddCheckSheet.TagPicker) }) {
                            FintrackBodyMediumText(state.tags.joinToString { it.name }.ifBlank { stringResource(Res.string.btn_add_tag) })
                        }
                        RecordRow(stringResource(Res.string.label_calculator), onClick = { open(AddCheckSheet.Calculator) }) {}
                        CheckStatusSelector(state.status) { viewModel.onIntent(AddCheckIntent.SetStatus(it)) }
                        RecordInput(
                            label = stringResource(Res.string.label_note),
                            value = state.description,
                            placeholder = stringResource(Res.string.hint_transaction_description),
                            multiline = true,
                            showKeyboardOnRowTap = true,
                            onChange = { if (it.length <= 250) viewModel.onIntent(AddCheckIntent.SetDescription(it)) }
                        )
                    }
                }

                if (state.mostUsedPersons.isNotEmpty()) item {
                    RecordGroup {
                        MostUsedRow(state.mostUsedPersons.map { it.name }) { index ->
                            state.mostUsedPersons.getOrNull(index)?.let { viewModel.onIntent(AddCheckIntent.SetPerson(it)) }
                        }
                    }
                }
                if (state.mostUsedSources.isNotEmpty()) item {
                    RecordGroup {
                        MostUsedRow(state.mostUsedSources.map { it.name }, color = FintrackBlue) { index ->
                            state.mostUsedSources.getOrNull(index)?.let { viewModel.onIntent(AddCheckIntent.SetSource(it)) }
                        }
                    }
                }
                if (state.mostUsedCategories.isNotEmpty() || state.mostUsedTags.isNotEmpty()) item {
                    RecordGroup {
                        MostUsedRow(state.mostUsedCategories.map { it.name }) { index ->
                            state.mostUsedCategories.getOrNull(index)?.let { viewModel.onIntent(AddCheckIntent.SetCategory(it)) }
                        }
                        MostUsedRow(state.mostUsedTags.map { "#${it.name}" }, color = FintrackBlue) { index ->
                            state.mostUsedTags.getOrNull(index)?.let { tag ->
                                val next = if (tag in state.tags) state.tags - tag else state.tags + tag
                                viewModel.onIntent(AddCheckIntent.SetTags(next))
                            }
                        }
                    }
                }

            }
        }
    }

    when (state.topSheet) {
        AddCheckSheet.Calculator -> CalculatorBottomSheet(
            initialAmount = state.amount,
            onConfirm = { viewModel.onIntent(AddCheckIntent.SetAmount(it)); viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) },
            onDismiss = { viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) }
        )
        AddCheckSheet.CategoryPicker -> CategoryPickerBottomSheet(
            transactionType = if (state.isIncoming) TransactionType.INCOME else TransactionType.EXPENSE,
            onCategoryClick = { viewModel.onIntent(AddCheckIntent.SetCategory(it)); viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) },
            onDismiss = { viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) }
        )
        AddCheckSheet.SourcePicker -> SourcePickerBottomSheet(
            onSourceClick = { viewModel.onIntent(AddCheckIntent.SetSource(it)); viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) },
            onDismiss = { viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) }
        )
        AddCheckSheet.PersonPicker -> PersonPickerSingleBottomSheet(
            onPersonClick = { viewModel.onIntent(AddCheckIntent.SetPerson(it)); viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) },
            onDismiss = { viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) }
        )
        AddCheckSheet.TagPicker -> TagPickerBottomSheet(
            selectedTags = state.tags,
            onSubmitClick = { viewModel.onIntent(AddCheckIntent.SetTags(it ?: emptySet())); viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) },
            onDismiss = { viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) }
        )
        AddCheckSheet.IssueDatePicker -> CheckDatePicker(state.date, onDismiss = { viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) }) {
            viewModel.onIntent(AddCheckIntent.SetDate(it))
            viewModel.onIntent(AddCheckIntent.ToggleSheet(null))
        }
        AddCheckSheet.DueDatePicker -> CheckDatePicker(state.dueDate, onDismiss = { viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) }) {
            viewModel.onIntent(AddCheckIntent.SetDueDate(it))
            viewModel.onIntent(AddCheckIntent.ToggleSheet(null))
        }
        AddCheckSheet.ReminderTimePicker -> {
            val open = remember { mutableStateOf(true) }
            LaunchedEffect(open.value) { if (!open.value) viewModel.onIntent(AddCheckIntent.ToggleSheet(null)) }
            FintrackTimePickerBottomSheet(
                openSheet = open,
                initialTime = DateUtils.timeOfDay(state.dueDate),
                onConfirm = { time ->
                    time.split(":").takeIf { it.size == 2 }?.let { viewModel.onIntent(AddCheckIntent.SetReminderTime(it[0].toInt(), it[1].toInt())) }
                    viewModel.onIntent(AddCheckIntent.ToggleSheet(null))
                }
            )
        }
        null -> Unit
    }
}

@Composable
private fun CheckDatePicker(initialDate: Long, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    val open = remember { mutableStateOf(true) }
    LaunchedEffect(open.value) { if (!open.value) onDismiss() }
    JalaliDatePickerBottomSheet(
        openSheet = open,
        initialDate = JalaliCalendar.fromTimestamp(initialDate),
        onConfirm = { onConfirm(it.toTimestamp()) }
    )
}

@Composable
private fun CheckTypeSelector(isIncoming: Boolean, onIncomingChange: (Boolean) -> Unit) {
    RecordChoice(
        label = stringResource(Res.string.label_type),
        options = listOf(
            false to stringResource(Res.string.check_out_tab),
            true to stringResource(Res.string.check_in_tab)
        ),
        selected = isIncoming,
        onSelect = onIncomingChange
    )
}

@Composable
private fun MostUsedRow(items: List<String>, color: Color = FintrackGreen, onClick: (Int) -> Unit) {
    if (items.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackLabelSmallText(
            text = stringResource(Res.string.label_most_used),
            fontSize = 9.sp
        )
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.take(3).forEachIndexed { index, label ->
                Chip(color = color, onClick = { onClick(index) }) {
                    FintrackLabelSmallText(label, color = color, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun CheckStatusSelector(selected: CheckStatus, onSelect: (CheckStatus) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackBodyMediumText(stringResource(Res.string.label_check_status_title), color = LocalFintrackColors.current.text2)
        val chunks = CheckStatus.entries.chunked(2)
        chunks.forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { status ->
                    val label = when (status) {
                        CheckStatus.PENDING -> Res.string.label_check_status_ongoing
                        CheckStatus.PASSED -> Res.string.label_check_status_passed
                        CheckStatus.REJECTED -> Res.string.label_check_status_returned
                        CheckStatus.CANCELLED -> Res.string.label_check_status_cancelled
                    }
                    Chip(active = selected == status, onClick = { onSelect(status) }, modifier = Modifier.weight(1f)) {
                        FintrackLabelSmallText(stringResource(label))
                    }
                }
            }
        }
    }
}

@Composable
internal fun checkReminderLabel(days: Int): String = when (days) {
    0 -> stringResource(Res.string.check_reminder_same_day)
    1 -> stringResource(Res.string.check_reminder_one_day)
    else -> stringResource(Res.string.check_reminder_days, localizedDigits(days.toString()))
}
