package com.kazemieh.debt.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.persiandatetime.extensions.toDateString
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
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
import androidx.compose.foundation.layout.Row

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddDebtBottomSheet(
    onDismiss: () -> Unit,
    debtId: Long? = null,
    personId: Long? = null,
    viewModel: AddDebtViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val surfaceColors = LocalFintrackColors.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(debtId, personId) {
        if (debtId != null) {
            viewModel.onIntent(AddDebtIntent.LoadDebt(debtId))
        } else {
            viewModel.onIntent(AddDebtIntent.Reset)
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
                is AddDebtEffect.ShowMessage -> {
                    // Show snackbar or message
                }
            }
        }
    }

    var showPersonPicker by remember { mutableStateOf(false) }
    var showSourcePicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showTagPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    val colors = FinTrackPickerColors.rainbow()

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddFrame(
            title = if (state.debtId == null) stringResource(Res.string.add_debt) else stringResource(Res.string.edit),
            primaryLabel = stringResource(Res.string.save_),
            onPrimaryClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                viewModel.onIntent(AddDebtIntent.Submit)
            },
            onClose = onDismiss,
            backInsteadOfClose = true,
            showCloseAction = true,
            showHero = false
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = LocalSpacing.current.sectionGap)
            ) {
                item {
                    LargeAmountCard(
                        amount = state.amount,
                        onAmountChange = { viewModel.onIntent(AddDebtIntent.SetAmount(it)) },
                        label = stringResource(Res.string.debt_amount),
                        autoFocus = false,
                        onCalcClick = { showCalculator = true }
                    )
                }

                item {
                    DebtTypeSelector(
                        selected = state.type,
                        onSelect = { viewModel.onIntent(AddDebtIntent.SetType(it)) }
                    )
                }

                item {
                    RecordGroup(inset = false) {
                        Field(label = stringResource(Res.string.person_name), required = true, onClick = { showPersonPicker = true }) {
                            PickerValue(
                                label = state.person?.name ?: stringResource(Res.string.person_choose),
                                icon = Icons.Default.Person
                            )
                        }
                        FrequentChipsRow(
                            items = state.mostUsedPersons.take(3).map { person ->
                                FrequentChipItem(
                                    value = person,
                                    label = person.name,
                                    color = FintrackGreen,
                                    isSelected = state.person?.id == person.id
                                )
                            },
                            onItemClick = {
                                focusManager.clearFocus()
                                viewModel.onIntent(AddDebtIntent.SetPerson(it))
                            }
                        )
                        Field(label = stringResource(Res.string.date), required = true, onClick = { showDatePicker = true }) {
                            val dateStr = Instant.fromEpochMilliseconds(state.date)
                                .toPersianDateTime(TimeZone.currentSystemDefault()).toDateString()
                            PickerValue(label = dateStr, color = surfaceColors.text, icon = Icons.Default.CalendarMonth)
                        }
                        Field(label = stringResource(Res.string.source), onClick = { showSourcePicker = true }) {
                            PickerValue(
                                label = state.source?.name ?: stringResource(Res.string.select_source),
                                color = FintrackBlue,
                                icon = FinTrackIcons.findIcon(state.source?.iconId).resource
                            )
                        }
                        FrequentChipsRow(
                            items = state.mostUsedSources.take(3).map { source ->
                                FrequentChipItem(
                                    value = source,
                                    label = source.name,
                                    color = colors.firstOrNull { it.id == source.colorId }?.color ?: FintrackBlue,
                                    isSelected = state.source?.id == source.id
                                )
                            },
                            onItemClick = {
                                focusManager.clearFocus()
                                viewModel.onIntent(AddDebtIntent.SetSource(it))
                            }
                        )
                        Field(label = stringResource(Res.string.category), onClick = { showCategoryPicker = true }) {
                            val color = colors.firstOrNull { it.id == state.category?.colorId }?.color ?: FintrackGreen
                            PickerValue(
                                label = state.category?.name ?: stringResource(Res.string.select_category),
                                color = color,
                                icon = FinTrackIcons.findIcon(state.category?.iconId).resource
                            )
                        }
                        FrequentChipsRow(
                            items = state.mostUsedCategories.take(3).map { category ->
                                FrequentChipItem(
                                    value = category,
                                    label = category.name,
                                    color = colors.firstOrNull { it.id == category.colorId }?.color ?: FintrackGreen,
                                    isSelected = state.category?.id == category.id
                                )
                            },
                            onItemClick = {
                                focusManager.clearFocus()
                                viewModel.onIntent(AddDebtIntent.SetCategory(it))
                            }
                        )
                    }
                }

                item {
                    SectionContainer(
                        title = stringResource(Res.string.tags),
                        sub = stringResource(Res.string.title_tag_management),
                        onAddClick = { showTagPicker = true },
                        addLabel = stringResource(Res.string.btn_add_tag)
                    ) {
                        state.tags.forEach { tag ->
                            val color = colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue
                            RemovableChip(
                                label = stringResource(Res.string.label_tag_prefix, tag.name),
                                color = color,
                                onRemove = { viewModel.onIntent(AddDebtIntent.SetTags(state.tags - tag)) }
                            )
                        }
                    }
                    FrequentChipsRow(
                        items = state.mostUsedTags.take(3).map { tag ->
                            FrequentChipItem(
                                value = tag,
                                label = stringResource(Res.string.label_tag_prefix, tag.name),
                                color = colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue,
                                isSelected = state.tags.any { it.id == tag.id }
                            )
                        },
                        onItemClick = { tag ->
                            focusManager.clearFocus()
                            val tags = if (state.tags.any { it.id == tag.id }) {
                                state.tags.filterNot { it.id == tag.id }.toSet()
                            } else state.tags + tag
                            viewModel.onIntent(AddDebtIntent.SetTags(tags))
                        }
                    )
                }

                item {
                    FintrackCard(padding = 14.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Notifications, null, tint = FintrackGreen, modifier = Modifier.size(20.dp))
                                FintrackBodyLargeText(text = stringResource(Res.string.reminder), fontWeight = FontWeight.SemiBold)
                            }
                            Switch(on = state.reminderEnabled, onToggle = { viewModel.onIntent(AddDebtIntent.SetReminderEnabled(it)) })
                        }
                    }
                }

                if (state.reminderEnabled) {
                    item {
                        Field(label = stringResource(Res.string.label_time), onClick = { showTimePicker = true }) {
                            val timeStr = com.kazemieh.common.util.DateUtils.formatTime(state.dueDate ?: state.date)
                            PickerValue(label = timeStr.toPersianDigits(), color = surfaceColors.text, icon = Icons.Default.Schedule)
                        }
                    }
                }

                item {
                    FintrackCard(padding = 14.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                FintrackLabelSmallText(text = stringResource(Res.string.label_note))
                                FintrackLabelSmallText(text = stringResource(Res.string.label_char_count_limit, state.description.length.toLong().toPersianDigits(), 250.toLong().toPersianDigits()))
                            }
                            BasicTextField(
                                value = state.description,
                                onValueChange = { if (it.length <= 250) viewModel.onIntent(AddDebtIntent.SetDescription(it)) },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = surfaceColors.text),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(FintrackGreen),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = @Composable { innerTextField ->
                                    Box {
                                        if (state.description.isEmpty()) FintrackBodyMediumText(text = stringResource(Res.string.hint_transaction_description))
                                        innerTextField()
                                    }
                                }
                            )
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
        if (showTimePicker) {
            val openSheet = remember { mutableStateOf(true) }
            LaunchedEffect(openSheet.value) { if (!openSheet.value) showTimePicker = false }
            com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet(
                openSheet = openSheet,
                initialTime = com.kazemieh.common.util.DateUtils.timeOfDay(state.dueDate ?: state.date),
                onConfirm = { time ->
                    val parts = time.split(":")
                    viewModel.onIntent(AddDebtIntent.SetReminderTime(parts[0].toInt(), parts[1].toInt()))
                    showTimePicker = false
                }
            )
        }
        if (showDatePicker) {
            val open = remember { mutableStateOf(true) }
            LaunchedEffect(open.value) { if (!open.value) showDatePicker = false }
            JalaliDatePickerBottomSheet(
                openSheet = open,
                initialDate = JalaliCalendar.fromTimestamp(state.date),
                onConfirm = {
                    viewModel.onIntent(AddDebtIntent.SetDate(it.toTimestamp()))
                    showDatePicker = false
                }
            )
        }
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
    val surfaceColors = LocalFintrackColors.current
    val types = listOf(
        DebtType.OWED_BY_ME to stringResource(Res.string.debt_owed_by_me),
        DebtType.OWED_TO_ME to stringResource(Res.string.debt_owed_to_me)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(surfaceColors.cardSurface, RoundedCornerShape(14.dp))
            .border(1.dp, surfaceColors.border, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        types.forEach { (type, label) ->
            val active = type == selected
            val color = when (type) {
                DebtType.OWED_TO_ME -> FintrackGreen
                else -> FintrackRed
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (active) Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, color, RoundedCornerShape(10.dp))
                        else Modifier
                    )
                    .clickable { onSelect(type) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                FintrackBodyMediumText(
                    text = label,
                    color = if (active) color else surfaceColors.text3
                )
            }
        }
    }
}

@Composable
private fun PickerValue(
    label: String,
    color: Color = LocalFintrackColors.current.text,
    icon: Any? = null
) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackBodyMediumText(
            text = label,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
        when (icon) {
            is org.jetbrains.compose.resources.DrawableResource -> {
                Icon(
                    painter = org.jetbrains.compose.resources.painterResource(icon),
                    contentDescription = null,
                    tint = surfaceColors.text3,
                    modifier = Modifier.size(16.dp)
                )
            }

            is ImageVector -> {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = surfaceColors.text3,
                    modifier = Modifier.size(16.dp)
                )
            }

            else -> {
                Icon(
                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.ic_1),
                    contentDescription = null,
                    tint = surfaceColors.text3,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
