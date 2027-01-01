package com.kazemieh.installment.ui.add

import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.installment.ui.add.component.LoanCalculatorCard
import com.kazemieh.installment.ui.add.component.PickerValue
import com.kazemieh.jalali.JalaliCalendar
import com.kazemieh.person.ui.list.PersonPickerBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddInstallmentBottomSheet(
    viewModel: AddInstallmentViewModel = koinViewModel(),
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    installmentId: Long? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun preparePicker() {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
    }

    var submissionError by remember(installmentId) { mutableStateOf<String?>(null) }
    LaunchedEffect(state.title, state.installmentAmount, state.totalAmount, state.totalInstallments,
        state.paidInstallments, state.source, state.category) {
        submissionError = null
    }
    LaunchedEffect(installmentId) {
        if (installmentId != null) {
            viewModel.onIntent(AddInstallmentIntent.LoadInstallment(installmentId))
        } else {
            viewModel.onIntent(AddInstallmentIntent.Reset)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                AddInstallmentEffect.Success -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            onSuccess()
                            onDismiss()
                        }
                    }
                }
                is AddInstallmentEffect.Error -> submissionError = effect.message
            }
        }
    }

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        var showCategoryPicker by remember { mutableStateOf(false) }
        var showSourcePicker by remember { mutableStateOf(false) }
        val showDatePicker = remember { mutableStateOf(false) }
        val showTimePicker = remember { mutableStateOf(false) }
        var showTagPicker by remember { mutableStateOf(false) }
        var showPersonPicker by remember { mutableStateOf(false) }
        var showCalculator by remember { mutableStateOf(false) }

        val paid = state.paidInstallments.ifEmpty { "0" }.toIntOrNull()
        val invalidPaid = paid == null || paid !in 0..(state.totalInstallments.toIntOrNull() ?: Int.MAX_VALUE)
        val details = rememberRecordDetails(record = state.installmentId)
        AddFrame(
            feedbackText = if (invalidPaid) stringResource(Res.string.invalid_paid_count) else submissionError,
            title = if (state.installmentId == null) stringResource(Res.string.list_create_loan) else stringResource(Res.string.edit),
            primaryLabel = stringResource(Res.string.save_),
            primaryEnabled = !state.isLoading,
            onPrimaryClick = {
                if (invalidPaid) {
                    details.reveal()
                    coroutineScope.launch { details.list.animateScrollToItem(3) }
                    return@AddFrame
                }
                submissionError = null
                val reminderTitle = state.title
                val reminderMessage = state.installmentAmount.toLongOrNull()?.toSignedPersianPrice() ?: "0"
                viewModel.onIntent(AddInstallmentIntent.Submit(reminderTitle, reminderMessage))
            },
            onClose = onDismiss,
            backInsteadOfClose = true,
            showCloseAction = true,
            showHero = false
        ) {
            LazyColumn(
                state = details.list,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = LocalSpacing.current.sectionGap)
            ) {
                item {
                    LargeAmountCard(
                        amount = state.installmentAmount,
                        onAmountChange = { input ->
                            input.loanDigits(19)?.let { viewModel.onIntent(AddInstallmentIntent.SetInstallmentAmount(it)) }
                        },
                        label = stringResource(Res.string.installment_amount),
                        autoFocus = false,
                        verticalPadding = 0.dp,
                        suffixLabel = state.currencyCode?.let { localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(it)) },
                        required = false,
                        onCalcClick = { showCalculator = true }
                    )
                }

                item {
                    RecordGroup {
                        RecordInput(
                            label = stringResource(Res.string.installment_title),
                            value = state.title,
                            showKeyboardOnRowTap = true,
                            onChange = { viewModel.onIntent(AddInstallmentIntent.SetTitle(it)) }
                        )
                        RecordInput(
                            label = stringResource(Res.string.loan_amount),
                            value = state.totalAmount,
                            keyboard = KeyboardType.Number,
                            transformation = NumberCommaTransformation(),
                            placeholder = stringResource(Res.string.label_zero),
                            showKeyboardOnRowTap = true
                        ) { text ->
                            text.loanDigits(19)?.let { viewModel.onIntent(AddInstallmentIntent.SetTotalAmount(it)) }
                        }
                        RecordInput(
                            label = stringResource(Res.string.total_installments),
                            value = state.totalInstallments,
                            keyboard = KeyboardType.Number,
                            transformation = PersianNumberTransformation(),
                            placeholder = stringResource(Res.string.label_zero),
                            showKeyboardOnRowTap = true
                        ) { text ->
                            text.loanDigits(9)?.let { viewModel.onIntent(AddInstallmentIntent.SetTotalInstallments(it)) }
                        }
                        if (state.showMismatchWarning) {
                            FintrackLabelSmallText(stringResource(Res.string.msg_installment_mismatch),
                                color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
                        }
                        RecordRow(stringResource(Res.string.loan_first_payment), onClick = {
                            preparePicker()
                            showDatePicker.value = true
                        }) {
                            FintrackBodyMediumText(localizedDigits(formatCalendarDate(state.startDate,
                                LocalCalendarSystem.current).replace(" / ", " ")))
                        }
                        RecurrenceSelector(state.frequency) { viewModel.onIntent(AddInstallmentIntent.SetFrequency(it)) }
                        RecordRow(stringResource(Res.string.entry_source), onClick = {
                            preparePicker()
                            showSourcePicker = true
                        }) {
                            FintrackBodyMediumText(state.source?.name ?: stringResource(Res.string.select_source))
                        }
                        RecordRow(stringResource(Res.string.review_expense_category), onClick = {
                            preparePicker()
                            showCategoryPicker = true
                        }) {
                            FintrackBodyMediumText(state.category?.name ?: stringResource(Res.string.select_category))
                        }
                        RecordSwitch(stringResource(Res.string.reminder), state.reminderEnabled) {
                            viewModel.onIntent(AddInstallmentIntent.SetReminderEnabled(it))
                        }
                    }
                }

                recordDetailsHeader(details)
                if (!details.expanded) return@LazyColumn

                item {
                    RecordGroup {
                        RecordInput(
                            label = stringResource(Res.string.paid_installments),
                            value = state.paidInstallments,
                            transformation = PersianNumberTransformation(),
                            keyboard = KeyboardType.Number,
                            showKeyboardOnRowTap = true
                        ) { text ->
                            text.loanDigits(9)?.let { viewModel.onIntent(AddInstallmentIntent.SetPaidInstallments(it)) }
                        }
                        RecordRow(stringResource(Res.string.label_time), onClick = {
                            preparePicker()
                            showTimePicker.value = true
                        }) {
                            FintrackBodyMediumText(localizedDigits(DateUtils.formatTime(state.startDate)))
                        }
                        RecordSwitch(stringResource(Res.string.label_post_as_transaction), state.postAsTransaction) {
                            viewModel.onIntent(AddInstallmentIntent.SetPostAsTransaction(it))
                        }
                        RecordInput(
                            label = stringResource(Res.string.label_note),
                            value = state.description,
                            placeholder = stringResource(Res.string.hint_transaction_description),
                            multiline = true,
                            showKeyboardOnRowTap = true
                        ) { text ->
                            if (text.length <= 250) viewModel.onIntent(AddInstallmentIntent.SetDescription(text))
                        }
                    }
                }

                if (state.mostUsedSources.isNotEmpty()) item {
                    RecordGroup {
                        MostUsedSourceChips(items = state.mostUsedSources, onItemClick = { viewModel.onIntent(AddInstallmentIntent.SetSource(it)) })
                    }
                }
                if (state.mostUsedCategories.isNotEmpty()) item {
                    RecordGroup {
                        MostUsedCategoryChips(items = state.mostUsedCategories, onItemClick = { viewModel.onIntent(AddInstallmentIntent.SetCategory(it)) })
                    }
                }
                item {
                    LoanCalculatorCard(state, viewModel::onIntent)
                }

                item {
                    RecordGroup {
                        RecordRow(stringResource(Res.string.tags), onClick = {
                            preparePicker()
                            showTagPicker = true
                        }) {
                            FintrackBodyMediumText(state.tags.joinToString { it.name }
                                .ifBlank { stringResource(Res.string.btn_add_tag) })
                        }
                        MostUsedTagChips(state.mostUsedTags, state.tags) { tag ->
                            viewModel.onIntent(AddInstallmentIntent.SetTags(
                                if (tag in state.tags) state.tags - tag else state.tags + tag
                            ))
                        }
                        RecordRow(stringResource(Res.string.label_related_persons), onClick = {
                            preparePicker()
                            showPersonPicker = true
                        }) {
                            FintrackBodyMediumText(state.persons.joinToString { it.name }
                                .ifBlank { stringResource(Res.string.btn_add_person) })
                        }
                        MostUsedPersonChips(state.mostUsedPersons, state.persons) { person ->
                            viewModel.onIntent(AddInstallmentIntent.SetPersons(
                                if (person in state.persons) state.persons - person else state.persons + person
                            ))
                        }
                    }
                }

            }
        }

        if (showCategoryPicker) {
            CategoryPickerBottomSheet(
                transactionType = TransactionType.EXPENSE,
                onCategoryClick = { viewModel.onIntent(AddInstallmentIntent.SetCategory(it)); showCategoryPicker = false },
                onDismiss = { showCategoryPicker = false },
                showEditButton = false
            )
        }
        if (showSourcePicker) {
            SourcePickerBottomSheet(
                onSourceClick = { viewModel.onIntent(AddInstallmentIntent.SetSource(it)); showSourcePicker = false },
                onDismiss = { showSourcePicker = false },
                showEditButton = false
            )
        }
        if (showTagPicker) {
            TagPickerBottomSheet(
                selectedTags = state.tags,
                onSubmitClick = { viewModel.onIntent(AddInstallmentIntent.SetTags(it ?: emptySet())); showTagPicker = false },
                onDismiss = { showTagPicker = false },
                showEditButton = false
            )
        }
        if (showPersonPicker) {
            PersonPickerBottomSheet(
                selectedPersons = state.persons,
                onSubmitClick = { viewModel.onIntent(AddInstallmentIntent.SetPersons(it ?: emptySet())); showPersonPicker = false },
                onDismiss = { showPersonPicker = false },
                showEditButton = false
            )
        }
        JalaliDatePickerBottomSheet(
            openSheet = showDatePicker,
            initialDate = JalaliCalendar.fromTimestamp(state.startDate),
            onConfirm = { viewModel.onIntent(AddInstallmentIntent.SetStartDate(it.toTimestamp())) }
        )
        FintrackTimePickerBottomSheet(
            openSheet = showTimePicker,
            initialTime = DateUtils.timeOfDay(state.startDate),
            onConfirm = { time ->
                val parts = time.split(":")
                viewModel.onIntent(AddInstallmentIntent.SetReminderTime(parts[0].toInt(), parts[1].toInt()))
            }
        )
        if (showCalculator) {
            CalculatorBottomSheet(
                initialAmount = state.installmentAmount,
                onConfirm = {
                    viewModel.onIntent(AddInstallmentIntent.SetInstallmentAmount(it))
                    showCalculator = false
                },
                onDismiss = { showCalculator = false }
            )
        }
    }
}

@Composable
private fun RecurrenceSelector(selected: InstallmentFrequency, onSelect: (InstallmentFrequency) -> Unit) {
    val types = listOf(
        InstallmentFrequency.DAILY to Res.string.frequency_daily,
        InstallmentFrequency.WEEKLY to Res.string.frequency_weekly,
        InstallmentFrequency.MONTHLY to Res.string.frequency_monthly,
        InstallmentFrequency.YEARLY to Res.string.frequency_yearly
    )
    RecordChoice(
        label = stringResource(Res.string.loan_recurrence),
        options = types.map { (value, label) -> value to stringResource(label) },
        selected = selected,
        onSelect = onSelect
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedCategoryChips(items: List<com.kazemieh.common.model.Category>, onItemClick: (com.kazemieh.common.model.Category) -> Unit) {
    if (items.isEmpty()) return
    val colors = FinTrackPickerColors.rainbow()
    Row(modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackLabelSmallText(text = stringResource(Res.string.label_most_used), fontSize = 9.sp)
        FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.take(3).forEach { category ->
                val color = colors.firstOrNull { it.id == category.colorId }?.color ?: FintrackGreen
                Chip(color = color, onClick = { onItemClick(category) }) {
                    FintrackLabelSmallText(text = category.name, color = color, fontSize = 10.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedSourceChips(items: List<com.kazemieh.common.model.Source>, onItemClick: (com.kazemieh.common.model.Source) -> Unit) {
    if (items.isEmpty()) return
    Row(modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackLabelSmallText(text = stringResource(Res.string.label_most_used), fontSize = 9.sp)
        FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.take(3).forEach { source ->
                Chip(color = FintrackBlue, onClick = { onItemClick(source) }) {
                    FintrackLabelSmallText(text = source.name, color = FintrackBlue, fontSize = 10.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedTagChips(items: List<com.kazemieh.common.model.Tag>, selectedItems: Set<com.kazemieh.common.model.Tag>, onItemClick: (com.kazemieh.common.model.Tag) -> Unit) {
    if (items.isEmpty()) return
    val colors = FinTrackPickerColors.rainbow()
    Row(modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackLabelSmallText(text = stringResource(Res.string.label_most_used), fontSize = 9.sp)
        FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.take(3).forEach { tag ->
                val active = selectedItems.contains(tag)
                val color = colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue
                Chip(color = color, active = active, onClick = { onItemClick(tag) }) {
                    FintrackLabelSmallText(text = "#${tag.name}", color = if (active) androidx.compose.ui.graphics.Color.White else color, fontSize = 10.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MostUsedPersonChips(items: List<com.kazemieh.common.model.Person>, selectedItems: Set<com.kazemieh.common.model.Person>, onItemClick: (com.kazemieh.common.model.Person) -> Unit) {
    if (items.isEmpty()) return
    Row(modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackLabelSmallText(text = stringResource(Res.string.label_most_used), fontSize = 9.sp)
        FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.take(3).forEach { person ->
                val active = selectedItems.contains(person)
                Chip(color = FintrackGreen, active = active, onClick = { onItemClick(person) }) {
                    FintrackLabelSmallText(text = person.name, color = if (active) androidx.compose.ui.graphics.Color.White else FintrackGreen, fontSize = 10.sp)
                }
            }
        }
    }
}


private fun String.loanDigits(maxLength: Int): String? =
    takeIf { length <= maxLength && all(Char::isDigit) }?.map { it.digitToInt().digitToChar() }?.joinToString("")
