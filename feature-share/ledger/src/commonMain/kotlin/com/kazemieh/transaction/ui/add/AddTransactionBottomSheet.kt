package com.kazemieh.transaction.ui.add

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.SmsDraft
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.DesignEffects
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FrequentChipItem
import com.kazemieh.designsystem.component.surface.FrequentChipsRow
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordInput
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.model.bankForSms
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.jalali.JalaliCalendar
import com.kazemieh.person.ui.list.PersonPickerBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.btn_add_person
import fintrack.core.designsystem.generated.resources.btn_add_tag
import fintrack.core.designsystem.generated.resources.btn_delete_transaction
import fintrack.core.designsystem.generated.resources.btn_save_transaction
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.delete
import fintrack.core.designsystem.generated.resources.delete_transaction_title
import fintrack.core.designsystem.generated.resources.dp_today
import fintrack.core.designsystem.generated.resources.entity_save_changes
import fintrack.core.designsystem.generated.resources.entry_date
import fintrack.core.designsystem.generated.resources.entry_details
import fintrack.core.designsystem.generated.resources.entry_from
import fintrack.core.designsystem.generated.resources.entry_keypad
import fintrack.core.designsystem.generated.resources.entry_source
import fintrack.core.designsystem.generated.resources.entry_title
import fintrack.core.designsystem.generated.resources.entry_when
import fintrack.core.designsystem.generated.resources.hint_transaction_description
import fintrack.core.designsystem.generated.resources.label_calculator
import fintrack.core.designsystem.generated.resources.label_char_count_limit
import fintrack.core.designsystem.generated.resources.label_done
import fintrack.core.designsystem.generated.resources.label_most_used
import fintrack.core.designsystem.generated.resources.label_note
import fintrack.core.designsystem.generated.resources.label_related_persons
import fintrack.core.designsystem.generated.resources.label_tag_prefix
import fintrack.core.designsystem.generated.resources.label_to
import fintrack.core.designsystem.generated.resources.review_expense_category
import fintrack.core.designsystem.generated.resources.review_expense_time
import fintrack.core.designsystem.generated.resources.select_category
import fintrack.core.designsystem.generated.resources.select_source
import fintrack.core.designsystem.generated.resources.sms_amount_review_required
import fintrack.core.designsystem.generated.resources.sms_confirm_entered_amount
import fintrack.core.designsystem.generated.resources.sms_ref_label
import fintrack.core.designsystem.generated.resources.sms_source_currency_incompatible
import fintrack.core.designsystem.generated.resources.sms_use_detected_amount
import fintrack.core.designsystem.generated.resources.tags
import fintrack.core.designsystem.generated.resources.title_edit_transaction
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionBottomSheet(
    viewModel: AddTransactionViewModel = koinViewModel(),
    transactionWithRelations: TransactionWithRelations? = null,
    template: TransactionWithRelations? = null,
    initialType: TransactionType? = null,
    initialSource: com.kazemieh.common.model.Source? = null,
    initialCategory: com.kazemieh.common.model.Category? = null,
    initialTag: com.kazemieh.common.model.Tag? = null,
    initialPerson: com.kazemieh.common.model.Person? = null,
    initialAmount: String? = null,
    initialDescription: String? = null,
    smsDraft: SmsDraft? = null,
    onDismiss: () -> Unit,
    transactionAdded: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current

    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    LaunchedEffect(transactionWithRelations, initialSource, template, initialType, initialAmount, initialDescription, smsDraft) {
        if (template != null) {
            viewModel.onIntent(AddTransactionIntent.PrefillFromTemplate(template))
        } else {
            viewModel.onIntent(
                AddTransactionIntent.FetchDefaultData(
                    transactionWithRelations,
                    smsDraft
                )
            )
        }
        initialType?.let { viewModel.onIntent(AddTransactionIntent.SelectedType(it)) }
        initialSource?.let { viewModel.onIntent(AddTransactionIntent.SetSource(it)) }
        initialCategory?.let { viewModel.onIntent(AddTransactionIntent.SetCategory(it)) }
        initialTag?.let { viewModel.onIntent(AddTransactionIntent.SetTags(setOf(it))) }
        initialPerson?.let { viewModel.onIntent(AddTransactionIntent.SetPerson(setOf(it))) }
        initialAmount?.let { viewModel.onIntent(AddTransactionIntent.SetAmount(it)) }
        initialDescription?.let { viewModel.onIntent(AddTransactionIntent.SetDescription(it)) }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AddTransactionEffect.AddedTransaction -> {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            transactionAdded()
                        }
                    }
                }

                AddTransactionEffect.OnDismiss -> {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onDismiss()
                }
            }
        }
    }

    BottomSheetContent(state, viewModel::onIntent, sheetState, openKeypad = transactionWithRelations == null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomSheetContent(
    state: AddTransactionState,
    onIntent: (intent: AddTransactionIntent) -> Unit,
    sheetState: SheetState,
    openKeypad: Boolean
) {
    val editing = state.oldTransaction != null
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(state.isLoading) {
        if (state.isLoading) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    fun clearInput() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun submit() {
        if (state.isLoading) return
        clearInput()
        onIntent(AddTransactionIntent.Submit)
    }

    fun dismiss() {
        clearInput()
        onIntent(AddTransactionIntent.OnDismiss)
    }

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        shape = DesignEffects.sheetShape,
        onDismissRequest = ::dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddFrame(
            modifier = Modifier.fillMaxHeight(),
            title = stringResource(if (editing) Res.string.title_edit_transaction else Res.string.entry_title),
            primaryLabel = stringResource(if (editing) Res.string.entity_save_changes else Res.string.btn_save_transaction),
            primaryIcon = if (editing) Icons.Default.Check else Icons.Default.Add,
            onPrimaryClick = ::submit,
            secondaryLabel = if (editing) stringResource(Res.string.delete) else null,
            secondaryIcon = Icons.Default.Delete,
            onSecondaryClick = {
                clearInput()
                onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.DeleteConfirmation))
            },
            onClose = ::dismiss,
            backInsteadOfClose = true,
            trailingContent = {
                IconButton(
                    enabled = !state.isLoading,
                    onClick = {
                        clearInput()
                        onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.Calculator))
                    }
                ) {
                    Icon(Icons.Default.Calculate, stringResource(Res.string.label_calculator))
                }
            },
            showHero = false,
            feedbackText = state.submissionError?.asString(),
            isLoading = state.isLoading
        ) {
            AddTransactionContent(
                openKeypad = openKeypad,
                state = state,
                onIntent = onIntent
            )
        }
    }

    when (state.topSheet) {
        AddTransactionSheet.SourcePicker -> {
            SourcePickerBottomSheet(
                selectedId = state.source?.id,
                onSourceClick = { onIntent(AddTransactionIntent.SetSource(it)) },
                onDismiss = { onIntent(AddTransactionIntent.PopSheet) }
            )
        }

        AddTransactionSheet.SourceEndPicker -> {
            SourcePickerBottomSheet(
                selectedId = state.sourceEnd?.id,
                onSourceClick = { onIntent(AddTransactionIntent.SetSourceEnd(it)) },
                onDismiss = { onIntent(AddTransactionIntent.PopSheet) }
            )
        }

        AddTransactionSheet.CategoryPicker -> {
            CategoryPickerBottomSheet(
                selectedId = state.category?.id,
                transactionType = state.transactionType,
                onCategoryClick = {
                    onIntent(AddTransactionIntent.SetCategory(it))
                    onIntent(AddTransactionIntent.PopSheet)
                },
                onDismiss = { onIntent(AddTransactionIntent.PopSheet) }
            )
        }

        AddTransactionSheet.TagPicker -> {
            TagPickerBottomSheet(
                selectedTags = state.tags,
                onSubmitClick = { onIntent(AddTransactionIntent.SetTags(it)) },
                onDismiss = { onIntent(AddTransactionIntent.PopSheet) }
            )
        }

        AddTransactionSheet.PersonPicker -> {
            PersonPickerBottomSheet(
                selectedPersons = state.persons,
                onSubmitClick = { onIntent(AddTransactionIntent.SetPerson(it)) },
                onDismiss = { onIntent(AddTransactionIntent.PopSheet) }
            )
        }

        AddTransactionSheet.DatePicker -> {
            val openSheet = remember { mutableStateOf(true) }
            val calendarSystem = com.kazemieh.designsystem.LocalCalendarSystem.current
            LaunchedEffect(openSheet.value) {
                if (!openSheet.value) {
                    onIntent(AddTransactionIntent.PopSheet)
                }
            }
            JalaliDatePickerBottomSheet(
                openSheet = openSheet,
                initialDate = remember(state.timeStamp) { JalaliCalendar.fromTimestamp(state.timeStamp) },
                onConfirm = { jalaliCalendar ->
                    onIntent(
                        AddTransactionIntent.SetDate(
                            date = com.kazemieh.designsystem.formatCalendarDate(
                                jalaliCalendar.toTimestamp(),
                                calendarSystem
                            ),
                            timeStamp = jalaliCalendar.toTimestamp()
                        )
                    )
                }
            )
        }

        AddTransactionSheet.TimePicker -> {
            val openSheet = remember { mutableStateOf(true) }
            LaunchedEffect(openSheet.value) {
                if (!openSheet.value) {
                    onIntent(AddTransactionIntent.PopSheet)
                }
            }
            com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet(
                openSheet = openSheet,
                initialTime = com.kazemieh.common.util.DateUtils.timeOfDay(state.timeStamp),
                onConfirm = { time ->
                    val parts = time.split(":")
                    onIntent(
                        AddTransactionIntent.SetTime(
                            hour = parts.getOrNull(0)?.toIntOrNull() ?: 0,
                            minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                        )
                    )
                }
            )
        }

        AddTransactionSheet.DeleteConfirmation -> {
            DeleteBottomSheet(
                title = stringResource(Res.string.delete_transaction_title),
                warning = com.kazemieh.transaction.ui.delete.transactionDeletionWarning(state.oldTransaction),
                confirmButtonText = stringResource(Res.string.btn_delete_transaction),
                message = state.oldTransaction?.let { saved ->
                    com.kazemieh.transaction.ui.delete.transactionDeletionMessage(saved,
                        state.category?.takeIf { it.id == saved.categoryId }?.name,
                        state.source?.takeIf { it.id == saved.sourceId }?.name,
                        state.sourceEnd?.takeIf { it.id == saved.sourceEndId }?.name)
                },
                confirmEnabled = state.oldTransaction != null,
                dismissClicked = { onIntent(AddTransactionIntent.PopSheet) },
                confirmClicked = {
                    onIntent(AddTransactionIntent.Delete)
                    onIntent(AddTransactionIntent.PopSheet)
                },
                isLoading = state.isLoading
            )
        }

        AddTransactionSheet.Calculator -> {
            CalculatorBottomSheet(
                initialAmount = state.amount,
                onConfirm = {
                    onIntent(AddTransactionIntent.SetAmount(it))
                    onIntent(AddTransactionIntent.PopSheet)
                },
                onDismiss = { onIntent(AddTransactionIntent.PopSheet) }
            )
        }

        else -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.AddTransactionContent(
    openKeypad: Boolean,
    state: AddTransactionState,
    onIntent: (AddTransactionIntent) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val colors = FinTrackPickerColors.rainbow()

    var showKeypad by rememberSaveable(openKeypad) { mutableStateOf(openKeypad) }
    var detailsExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scrollScope = rememberCoroutineScope()
    val transfer = state.transactionType == TransactionType.TRANSFER
    fun dispatch(intent: AddTransactionIntent) {
        focusManager.clearFocus()
        keyboardController?.hide()
        onIntent(intent)
    }
    fun pick(sheet: AddTransactionSheet) = dispatch(AddTransactionIntent.ToggleSheet(sheet))

    // Both the form and keypad have a bottom action. Only the keys and their
    // insets need extra space below the amount. Measure after the list lays out
    // so that large text, the SMS banner and scrolling are accounted for.
    val density = LocalDensity.current
    val keypadClearance by remember(listState, density) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val amount = layout.visibleItemsInfo.firstOrNull { it.key == "amount" }
            when {
                layout.totalItemsCount == 0 -> null
                amount == null || amount.offset < layout.viewportStartOffset -> 0.dp
                else -> with(density) { (layout.viewportEndOffset - amount.offset - amount.size).toDp() }
            }
        }
    }
    val clearance = keypadClearance
    if (showKeypad && clearance != null) {
        val keyHeight = 52.dp * 4 + 8.dp * 3
        val showAmountInSheet = clearance < keyHeight + 32.dp
        val fieldsHeight = 54.dp * (if (transfer) 4 else 3) + 12.dp
        val actionGap = (clearance - keyHeight - fieldsHeight - 24.dp).coerceIn(12.dp, 38.dp)
        ModalBottomSheet(
            onDismissRequest = { showKeypad = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
            shape = DesignEffects.sheetShape,
            scrimColor = if (showAmountInSheet) DesignEffects.sheetScrim else Color.Transparent,
            dragHandle = null
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)) {
                if (showAmountInSheet) AmountReadout(state)
                AmountKeypad(state.amount, !state.isLoading, onIntent)
                Button(
                    onClick = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth().padding(top = actionGap).heightIn(min = 54.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalFintrackColors.current.action,
                        contentColor = LocalFintrackColors.current.onAction
                    )
                ) { Text(stringResource(Res.string.label_done), fontWeight = FontWeight.Bold) }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxWidth().weight(1f),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        state.smsDraft?.let { draft ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmsReferenceBanner(draft = draft)
                    state.smsAmountReview?.let { review ->
                        FintrackLabelSmallText(
                            text = stringResource(Res.string.sms_amount_review_required),
                            color = MaterialTheme.colorScheme.error
                        )
                        if (review.suggestedAmountInRials != null) {
                            TextButton(onClick = { onIntent(AddTransactionIntent.UseSuggestedSmsAmount) }) {
                                FintrackLabelSmallText(text = stringResource(Res.string.sms_use_detected_amount))
                            }
                        }
                        TextButton(onClick = { onIntent(AddTransactionIntent.ConfirmEnteredSmsAmount) }) {
                            FintrackLabelSmallText(text = stringResource(Res.string.sms_confirm_entered_amount))
                        }
                    }
                    if (state.isSourceError && state.source != null) {
                        FintrackLabelSmallText(
                            text = stringResource(Res.string.sms_source_currency_incompatible),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            FintrackSegmentedSelector(
                selectedType = state.transactionType,
                onTypeSelected = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onIntent(AddTransactionIntent.SelectedType(it))
                }
            )
        }

        item(key = "amount") {
            val keypadLabel = stringResource(Res.string.entry_keypad)
            Box(
                Modifier.fillMaxWidth().clickable(enabled = !state.isLoading) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    showKeypad = true
                }.semantics { contentDescription = keypadLabel }
            ) {
                AmountReadout(state)
            }
        }

        item(key = "transactionFields") {
            RecordGroup {
                if (!transfer) {
                    EntryChoice(
                        label = stringResource(Res.string.review_expense_category),
                        value = state.category?.name ?: stringResource(Res.string.select_category),
                        error = state.isCategoryError
                    ) { pick(AddTransactionSheet.CategoryPicker) }
                }
                EntryChoice(
                    label = stringResource(if (transfer) Res.string.entry_from else Res.string.entry_source),
                    value = state.source?.name ?: stringResource(Res.string.select_source),
                    error = state.isSourceError
                ) { pick(AddTransactionSheet.SourcePicker) }
                if (transfer) {
                    EntryChoice(
                        label = stringResource(Res.string.label_to),
                        value = state.sourceEnd?.name ?: stringResource(Res.string.select_source),
                        error = state.isSourceEndError
                    ) { pick(AddTransactionSheet.SourceEndPicker) }
                    TransferFeeField(state, onIntent)
                }
                EntryChoice(
                    label = stringResource(if (state.transactionType == TransactionType.EXPENSE) Res.string.entry_when else Res.string.entry_date),
                    value = state.date?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.dp_today)
                ) { pick(AddTransactionSheet.DatePicker) }
            }
        }

        // Do not leave partially covered shortcuts above the amount sheet.
        if (showKeypad) return@LazyColumn

        if (state.relatedSmsDrafts.isNotEmpty()) item { RelatedDrafts(state, onIntent) }

        if (!transfer && state.mostUsedCategories.isNotEmpty()) item {
            FrequentChipsRow(
                items = state.mostUsedCategories.take(3).map { category ->
                    FrequentChipItem(
                        category, category.name,
                        colors.firstOrNull { it.id == category.colorId }?.color ?: FintrackGreen,
                        category.id == state.category?.id
                    )
                },
                onItemClick = { dispatch(AddTransactionIntent.SetCategory(it)) }
            )
        }
        if (state.mostUsedSources.isNotEmpty()) {
            val destinations = if (transfer) listOf(false, true) else listOf(false)
            destinations.forEach { destination ->
                item(key = if (destination) "toShortcuts" else "fromShortcuts") {
                    val selected = if (destination) state.sourceEnd else state.source
                    FrequentChipsRow(
                        label = stringResource(when {
                            destination -> Res.string.label_to
                            transfer -> Res.string.entry_from
                            else -> Res.string.label_most_used
                        }),
                        items = state.mostUsedSources.take(3).map { source ->
                            FrequentChipItem(
                                source, source.name,
                                colors.firstOrNull { it.id == source.colorId }?.color ?: FintrackBlue,
                                source.id == selected?.id
                            )
                        },
                        onItemClick = { source ->
                            dispatch(
                                if (destination) AddTransactionIntent.SetSourceEnd(source)
                                else AddTransactionIntent.SetSource(source)
                            )
                        }
                    )
                }
            }
        }
        if (state.oldTransaction == null) {
            item(key = "balanceNote") { TransactionBalanceNote(state) }
        }

        item(key = "details") {
            TextButton(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    detailsExpanded = !detailsExpanded
                    if (detailsExpanded) {
                        val index = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "details" }?.index
                        if (index != null) scrollScope.launch { listState.animateScrollToItem(index) }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                FintrackBodyMediumText(
                    stringResource(Res.string.entry_details),
                    modifier = Modifier.weight(1f),
                    color = LocalFintrackColors.current.accent
                )
                Icon(if (detailsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
            }
        }
        if (!detailsExpanded) return@LazyColumn

        item(key = "extraFields") {
            RecordGroup {
                EntryChoice(
                    label = stringResource(Res.string.review_expense_time),
                    value = com.kazemieh.common.util.DateUtils.formatTime(state.timeStamp)
                ) { pick(AddTransactionSheet.TimePicker) }
                EntryChoice(
                    label = stringResource(Res.string.label_related_persons),
                    value = state.persons.orEmpty().joinToString(" · ") { it.name }
                        .ifEmpty { stringResource(Res.string.btn_add_person) }
                ) { pick(AddTransactionSheet.PersonPicker) }
                EntryChoice(
                    label = stringResource(Res.string.tags),
                    value = state.tags.orEmpty().joinToString(" · ") { it.name }
                        .ifEmpty { stringResource(Res.string.btn_add_tag) }
                ) { pick(AddTransactionSheet.TagPicker) }
                RecordInput(
                    label = stringResource(Res.string.label_note),
                    value = state.description,
                    multiline = true,
                    placeholder = stringResource(Res.string.hint_transaction_description)
                ) { text ->
                    if (!state.isLoading && text.length <= 250) {
                        onIntent(AddTransactionIntent.SetDescription(text))
                    }
                }
                if (state.description.isNotEmpty()) {
                    FintrackLabelSmallText(
                        text = stringResource(Res.string.label_char_count_limit,
                            state.description.length.toLong().toPersianDigits(), 250L.toPersianDigits()),
                        color = LocalFintrackColors.current.text2,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
        if (state.mostUsedPersons.isNotEmpty()) item {
            FrequentChipsRow(
                items = state.mostUsedPersons.take(3).map { person ->
                    FrequentChipItem(person, person.name, FintrackGreen, state.persons.orEmpty().any { it.id == person.id })
                },
                onItemClick = { person ->
                    val current = state.persons.orEmpty()
                    val existing = current.find { it.id == person.id }
                    dispatch(AddTransactionIntent.SetPerson(if (existing == null) current + person else current - existing))
                }
            )
        }
        if (state.mostUsedTags.isNotEmpty()) item {
            FrequentChipsRow(
                items = state.mostUsedTags.take(3).map { tag ->
                    FrequentChipItem(
                        tag, stringResource(Res.string.label_tag_prefix, tag.name),
                        colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue,
                        state.tags.orEmpty().any { it.id == tag.id }
                    )
                },
                onItemClick = { tag ->
                    val current = state.tags.orEmpty()
                    val existing = current.find { it.id == tag.id }
                    dispatch(AddTransactionIntent.SetTags(if (existing == null) current + tag else current - existing))
                }
            )
        }
        item(key = "attachments") {
            RecordGroup {
                TransactionAttachment(state.photoBytes) { onIntent(AddTransactionIntent.SetPhoto(it)) }
            }
        }
    }
}

@Composable
private fun EntryChoice(label: String, value: String, error: Boolean = false, onClick: () -> Unit) {
    RecordRow(label, onClick) {
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (error) MaterialTheme.colorScheme.error else LocalFintrackColors.current.text,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RelatedDrafts(state: AddTransactionState, onIntent: (AddTransactionIntent) -> Unit) {
    if (state.relatedSmsDrafts.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.relatedSmsDrafts) { draft ->
                com.kazemieh.designsystem.component.surface.FintrackCard(
                    onClick = { onIntent(AddTransactionIntent.ApplySmsDraft(draft)) }
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        FintrackLabelMediumText(
                            text = stringResource(Res.string.sms_ref_label, stringResource(bankForSms(draft.bankName).title))
                        )
                        FintrackLabelSmallText(text = draft.amount.toString() + " " + draft.date.toPersianDigits())
                    }
                }
            }
        }
    }
}
