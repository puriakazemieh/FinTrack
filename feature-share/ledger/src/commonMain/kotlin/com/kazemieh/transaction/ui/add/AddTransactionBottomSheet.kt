package com.kazemieh.transaction.ui.add

import fintrack.core.designsystem.generated.resources.entry_details
import fintrack.core.designsystem.generated.resources.entry_keypad
import fintrack.core.designsystem.generated.resources.label_done
import fintrack.core.designsystem.generated.resources.label_calculator
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.heightIn
import fintrack.core.designsystem.generated.resources.entry_title
import com.kazemieh.designsystem.component.model.asString

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.common.toPersianDigits

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import fintrack.core.designsystem.generated.resources.entity_save_changes
import fintrack.core.designsystem.generated.resources.title_edit_transaction
import com.kazemieh.designsystem.component.surface.DesignEffects
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.designsystem.model.bankForSms
import com.kazemieh.common.model.SmsDraft
import fintrack.core.designsystem.generated.resources.sms_source_currency_incompatible
import fintrack.core.designsystem.generated.resources.sms_amount_review_required
import fintrack.core.designsystem.generated.resources.sms_use_detected_amount
import fintrack.core.designsystem.generated.resources.sms_confirm_entered_amount
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackGreenDark
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.EntityPickerField
import com.kazemieh.designsystem.component.surface.Field
import com.kazemieh.designsystem.component.surface.FrequentChipsRow
import com.kazemieh.designsystem.component.surface.FrequentChipItem
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.SectionContainer
import com.kazemieh.designsystem.component.surface.RemovableChip
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.person.ui.list.PersonPickerBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.btn_delete_transaction
import fintrack.core.designsystem.generated.resources.btn_add_person
import fintrack.core.designsystem.generated.resources.btn_add_tag
import fintrack.core.designsystem.generated.resources.btn_save_transaction
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.date
import fintrack.core.designsystem.generated.resources.delete
import fintrack.core.designsystem.generated.resources.dp_today
import fintrack.core.designsystem.generated.resources.hint_transaction_description
import fintrack.core.designsystem.generated.resources.label_char_count_limit
import fintrack.core.designsystem.generated.resources.label_time
import fintrack.core.designsystem.generated.resources.label_note
import fintrack.core.designsystem.generated.resources.label_related_persons
import fintrack.core.designsystem.generated.resources.label_tag_prefix
import fintrack.core.designsystem.generated.resources.select_category
import fintrack.core.designsystem.generated.resources.select_source
import fintrack.core.designsystem.generated.resources.source
import fintrack.core.designsystem.generated.resources.source_from
import fintrack.core.designsystem.generated.resources.source_to
import fintrack.core.designsystem.generated.resources.sms_ref_label
import fintrack.core.designsystem.generated.resources.tags
import fintrack.core.designsystem.generated.resources.title_person_management
import fintrack.core.designsystem.generated.resources.title_tag_management
import fintrack.core.designsystem.generated.resources.transaction
import fintrack.core.designsystem.generated.resources.delete_transaction_title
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

    BottomSheetContent(state, viewModel::onIntent, sheetState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomSheetContent(
    state: AddTransactionState,
    onIntent: (intent: AddTransactionIntent) -> Unit,
    sheetState: SheetState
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
        dragHandle = { DesignEffects.SheetHandle() }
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
            showHero = false,
            feedbackText = state.submissionError?.asString(),
            isLoading = state.isLoading
        ) {
            AddTransactionContent(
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
    state: AddTransactionState,
    onIntent: (AddTransactionIntent) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val colors = FinTrackPickerColors.rainbow()

    var showKeypad by rememberSaveable { mutableStateOf(false) }
    var detailsExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scrollScope = rememberCoroutineScope()
    if (showKeypad) {
        ModalBottomSheet(
            onDismissRequest = { showKeypad = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
            shape = DesignEffects.sheetShape,
            scrimColor = DesignEffects.sheetScrim,
            dragHandle = { DesignEffects.SheetHandle() }
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                AmountReadout(state)
                AmountKeypad(state.amount, !state.isLoading, onIntent)
                Button(
                    onClick = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.medium
                ) { FintrackBodyMediumText(stringResource(Res.string.label_done), color = MaterialTheme.colorScheme.onPrimary) }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxWidth().weight(1f),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                Box(
                    Modifier.fillMaxWidth().clickable(enabled = !state.isLoading) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        showKeypad = true
                    }.semantics { contentDescription = keypadLabel }.padding(horizontal = 48.dp)
                ) {
                    AmountReadout(state)
                }
                IconButton(onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.Calculator))
                }) {
                    Icon(Icons.Default.Calculate, stringResource(Res.string.label_calculator))
                }
            }
        }

        if (state.transactionType == TransactionType.TRANSFER) {
            item {
                EntityPickerField(
                    label = stringResource(Res.string.source_from),
                    valueText = state.source?.name ?: stringResource(Res.string.select_source),
                    required = true,
                    error = state.isSourceError,
                    selectedIconRes = state.source?.let { FinTrackIcons.findIcon(it.iconId).resource },
                    selectedIconTint = state.source?.let { src ->
                        colors.firstOrNull { it.id == src.colorId }?.color ?: FintrackBlue
                    } ?: LocalFintrackColors.current.text,
                    frequentItems = state.mostUsedSources.take(3).map { src ->
                        FrequentChipItem(
                            value = src,
                            label = src.name,
                            color = colors.firstOrNull { it.id == src.colorId }?.color ?: FintrackBlue,
                            isSelected = src.id == state.source?.id
                        )
                    },
                    onClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.SourcePicker)) },
                    onFrequentItemClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onIntent(AddTransactionIntent.SetSource(it))
                    }
                )

                RelatedDrafts(state, onIntent)
            }
            item {
                EntityPickerField(
                    label = stringResource(Res.string.source_to),
                    valueText = state.sourceEnd?.name ?: stringResource(Res.string.select_source),
                    required = true,
                    error = state.isSourceEndError,
                    selectedIconRes = state.sourceEnd?.let { FinTrackIcons.findIcon(it.iconId).resource },
                    selectedIconTint = state.sourceEnd?.let { src ->
                        colors.firstOrNull { it.id == src.colorId }?.color ?: FintrackBlue
                    } ?: LocalFintrackColors.current.text,
                    frequentItems = state.mostUsedSources.take(3).map { src ->
                        FrequentChipItem(
                            value = src,
                            label = src.name,
                            color = colors.firstOrNull { it.id == src.colorId }?.color ?: FintrackBlue,
                            isSelected = src.id == state.sourceEnd?.id
                        )
                    },
                    onClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.SourceEndPicker)) },
                    onFrequentItemClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onIntent(AddTransactionIntent.SetSourceEnd(it))
                    }
                )
            }
            item(key = "fee") {
                FintrackCard(padding = 12.dp) {
                    TransferFeeField(state, onIntent)
                }
            }
        } else {
            item {
                EntityPickerField(
                    label = stringResource(Res.string.category),
                    valueText = state.category?.name ?: stringResource(Res.string.select_category),
                    required = true,
                    error = state.isCategoryError,
                    selectedIconRes = state.category?.let { FinTrackIcons.findIcon(it.iconId).resource },
                    selectedIconTint = state.category?.let { cat ->
                        colors.firstOrNull { it.id == cat.colorId }?.color ?: FintrackGreen
                    } ?: LocalFintrackColors.current.text,
                    frequentItems = state.mostUsedCategories.take(3).map { cat ->
                        FrequentChipItem(
                            value = cat,
                            label = cat.name,
                            color = colors.firstOrNull { it.id == cat.colorId }?.color ?: FintrackGreen,
                            isSelected = cat.id == state.category?.id
                        )
                    },
                    onClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.CategoryPicker)) },
                    onFrequentItemClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onIntent(AddTransactionIntent.SetCategory(it))
                    }
                )
            }
            item {
                EntityPickerField(
                    label = stringResource(Res.string.source),
                    valueText = state.source?.name ?: stringResource(Res.string.select_source),
                    required = true,
                    error = state.isSourceError,
                    selectedIconRes = state.source?.let { FinTrackIcons.findIcon(it.iconId).resource },
                    selectedIconTint = state.source?.let { src ->
                        colors.firstOrNull { it.id == src.colorId }?.color ?: FintrackBlue
                    } ?: LocalFintrackColors.current.text,
                    frequentItems = state.mostUsedSources.take(3).map { src ->
                        FrequentChipItem(
                            value = src,
                            label = src.name,
                            color = colors.firstOrNull { it.id == src.colorId }?.color ?: FintrackBlue,
                            isSelected = src.id == state.source?.id
                        )
                    },
                    onClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.SourcePicker)) },
                    onFrequentItemClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onIntent(AddTransactionIntent.SetSource(it))
                    }
                )

                RelatedDrafts(state, onIntent)
            }
        }

        if (state.oldTransaction == null) {
            item(key = "balanceNote") { TransactionBalanceNote(state) }
        }

        item {
            Field(
                label = stringResource(Res.string.date),
                required = true,
                onClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.DatePicker)) }
            ) {
                PickerValue(
                    label = state.date?.replace(" / ", " ") ?: stringResource(Res.string.dp_today),
                    icon = Icons.Default.CalendarToday
                )
            }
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

        item {
            Field(
                label = stringResource(Res.string.label_time),
                onClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.TimePicker)) }
            ) {
                PickerValue(
                    label = com.kazemieh.common.util.DateUtils.formatTime(state.timeStamp),
                    icon = Icons.Default.Schedule
                )
            }
        }


        item {
            SectionContainer(
                title = stringResource(Res.string.label_related_persons),
                sub = stringResource(Res.string.title_person_management),
                onAddClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.PersonPicker)) },
                addLabel = stringResource(Res.string.btn_add_person)
            ) {
                state.persons?.forEach { person ->
                    RemovableChip(
                        label = person.name,
                        color = FintrackGreen,
                        onRemove = {
                            val newSet = state.persons.filter { it.id != person.id }.toSet()
                            onIntent(AddTransactionIntent.SetPerson(newSet))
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
            if (state.mostUsedPersons.isNotEmpty()) {
                FrequentChipsRow(
                    items = state.mostUsedPersons.take(3).map { person ->
                        FrequentChipItem(person, person.name, FintrackGreen, person in state.persons.orEmpty())
                    },
                    onItemClick = { person ->
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        val newSet = state.persons?.toMutableSet() ?: mutableSetOf()
                        if (newSet.contains(person)) newSet.remove(person) else newSet.add(person)
                        onIntent(AddTransactionIntent.SetPerson(newSet))
                    }
                )
            }
        }

        item {
            SectionContainer(
                title = stringResource(Res.string.tags),
                sub = stringResource(Res.string.title_tag_management),
                onAddClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.TagPicker)) },
                addLabel = stringResource(Res.string.btn_add_tag)
            ) {
                state.tags?.forEach { tag ->
                    val color = colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue
                    RemovableChip(
                        label = stringResource(Res.string.label_tag_prefix, tag.name),
                        color = color,
                        onRemove = {
                            val newSet = state.tags.filter { it.id != tag.id }.toSet()
                            onIntent(AddTransactionIntent.SetTags(newSet))
                        }
                    )
                }
            }
            if (state.mostUsedTags.isNotEmpty()) {
                FrequentChipsRow(
                    items = state.mostUsedTags.take(3).map { tag ->
                        FrequentChipItem(
                            value = tag,
                            label = stringResource(Res.string.label_tag_prefix, tag.name),
                            color = colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue,
                            isSelected = tag in state.tags.orEmpty()
                        )
                    },
                    onItemClick = { tag ->
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        val newSet = state.tags?.toMutableSet() ?: mutableSetOf()
                        if (newSet.contains(tag)) newSet.remove(tag) else newSet.add(tag)
                        onIntent(AddTransactionIntent.SetTags(newSet))
                    }
                )
            }
        }

        item {
            FintrackCard(padding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FintrackLabelSmallText(
                            text = stringResource(Res.string.label_note)
                        )
                        FintrackLabelSmallText(
                            text = stringResource(
                                Res.string.label_char_count_limit,
                                state.description.length.toLong().toPersianDigits(),
                                250.toLong().toPersianDigits()
                            )
                        )
                    }
                    BasicTextField(
                        value = state.description,
                        onValueChange = { desc ->
                            if (desc.length <= 250) onIntent(
                                AddTransactionIntent.SetDescription(desc)
                            )
                        },
                        enabled = !state.isLoading,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = LocalFintrackColors.current.text),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = @Composable { innerTextField ->
                            Box {
                                if (state.description.isEmpty()) {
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

        item {
            TransactionAttachment(state.photoBytes) { onIntent(AddTransactionIntent.SetPhoto(it)) }
        }
    }
}

@Composable
private fun PickerValue(label: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackBodyMediumText(text = label, fontWeight = FontWeight.SemiBold)
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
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
