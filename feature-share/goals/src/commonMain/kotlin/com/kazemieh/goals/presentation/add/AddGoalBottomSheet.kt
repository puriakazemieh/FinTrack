package com.kazemieh.goals.presentation.add

import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.withContentAlignment
import com.kazemieh.designsystem.component.surface.requiredFormFields
import fintrack.core.designsystem.generated.resources.form_invalid_number
import fintrack.core.designsystem.generated.resources.label_target_amount
import fintrack.core.designsystem.generated.resources.review_monthly

import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Goal
import com.kazemieh.common.model.GoalCategory
import com.kazemieh.common.model.GoalPriority
import com.kazemieh.common.model.GoalTemplate
import com.kazemieh.common.model.GoalType
import com.kazemieh.common.model.RecurrenceType
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.component.model.ItemUi
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.jalali.JalaliCalendar
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddGoalBottomSheet(
    viewModel: AddGoalViewModel = koinViewModel(),
    goal: Goal? = null,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(goal) {
        viewModel.onIntent(AddGoalIntent.InitialData(goal))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            if (effect is AddGoalEffect.GoalSaved) {
                onDismiss()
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
        AddGoalContent(
            state = state,
            onIntent = viewModel::onIntent,
            onClose = onDismiss
        )
    }
}

@Composable
fun AddGoalContent(
    state: AddGoalState,
    onIntent: (AddGoalIntent) -> Unit,
    onClose: () -> Unit
) {
    val space = LocalSpacing.current
    val surfaceColors = LocalFintrackColors.current

    val openStartDatePicker = remember { mutableStateOf(false) }
    val openEndDatePicker = remember { mutableStateOf(false) }
    var showTargetCalculator by remember { mutableStateOf(false) }
    var showSavedCalculator by remember { mutableStateOf(false) }
    var showMonthlyCalculator by remember { mutableStateOf(false) }
    var showGoalTypePicker by remember { mutableStateOf(false) }

    var helpTextRes by remember { mutableStateOf<StringResource?>(null) }

    AddFrame(
        title = if (state.id == 0L) stringResource(Res.string.label_new_goal) else stringResource(Res.string.edit),
        primaryLabel = stringResource(if (state.id == 0L) Res.string.record_create_goal else Res.string.btn_save_goal),
        onPrimaryClick = { onIntent(AddGoalIntent.SaveGoal) },
        onClose = onClose,
        backInsteadOfClose = true,
        showCloseAction = true,
        showHero = false,
        primaryEnabled = !state.isLoading,
        validationMessage = requiredFormFields(
            state.name.isNotBlank() to Res.string.label_title,
            ((state.targetAmount.toLongOrNull() ?: 0) > 0) to Res.string.label_target_amount
        ) ?: when {
            state.savedAmount.isNotBlank() && (state.savedAmount.toLongOrNull() ?: -1) < 0 ->
                stringResource(Res.string.form_invalid_number, stringResource(Res.string.goal_form_initial))
            state.monthlyTarget.isNotBlank() && (state.monthlyTarget.toLongOrNull() ?: -1) < 0 ->
                stringResource(Res.string.form_invalid_number, stringResource(Res.string.review_monthly))
            else -> null
        },
        isLoading = state.isLoading,
        feedbackText = if (state.saveFailed) stringResource(Res.string.entity_save_failed) else null
    ) {
        val details = rememberRecordDetails(record = state.id)
        LazyColumn(
            state = details.list,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = LocalSpacing.current.sectionGap)
        ) {
            item {
                LargeAmountCard(
                    amount = state.targetAmount,
                    onAmountChange = { onIntent(AddGoalIntent.UpdateTargetAmount(it)) },
                    onCalcClick = { showTargetCalculator = true },
                    label = stringResource(Res.string.label_target_amount),
                    autoFocus = false,
                    required = true,
                    verticalPadding = 0.dp
                )
            }

            item {
                val isDebt = state.type == GoalType.DEBT_PAYOFF
                Tabs(
                    listOf(stringResource(Res.string.goal_form_saving), stringResource(Res.string.goal_form_debt)),
                    active = if (isDebt) 1 else 0,
                    onChange = { index ->
                        if ((index == 1) != isDebt) {
                            onIntent(AddGoalIntent.UpdateType(if (index == 1) GoalType.DEBT_PAYOFF else GoalType.SAVINGS))
                            onIntent(AddGoalIntent.UpdateTemplateId(null))
                        }
                    }
                )
            }

            item {
                RecordGroup {
                    RecordInput(
                        label = stringResource(Res.string.label_title),
                        required = true,
                        value = state.name,
                        placeholder = stringResource(Res.string.hint_enter_goal_name),
                        onChange = { onIntent(AddGoalIntent.UpdateName(it)) }
                    )
                    RecordAmount(
                        label = stringResource(Res.string.goal_form_initial),
                        value = state.savedAmount,
                        onChange = { onIntent(AddGoalIntent.UpdateSavedAmount(it)) },
                        onCalculator = { showSavedCalculator = true }
                    )
                    RecordRow(stringResource(Res.string.goal_form_date), onClick = { openEndDatePicker.value = true }) {
                        FintrackBodyMediumText(state.endDate?.let(DateUtils::formatDate)
                            ?: stringResource(Res.string.label_no_end_date))
                    }
                    var showBasketPicker by remember { mutableStateOf(false) }
                    RecordRow(stringResource(Res.string.label_financial_basket), onClick = { showBasketPicker = true }) {
                        FintrackBodyMediumText(state.baskets.find { it.id == state.basketId }?.name
                            ?: stringResource(Res.string.label_no_basket))
                    }
                    if (showBasketPicker) {
                        BasketPickerSheet(
                            state = state,
                            onSelect = {
                                onIntent(AddGoalIntent.UpdateBasketId(it))
                                showBasketPicker = false
                            },
                            onDismiss = { showBasketPicker = false }
                        )
                    }
                }
            }

            recordDetailsHeader(details)
            if (!details.expanded) return@LazyColumn

            item {
                Field(
                    label = stringResource(Res.string.label_type_goal),
                    onClick = { showGoalTypePicker = true },
                    trailingAction = {
                        IconButton(onClick = { helpTextRes = Res.string.help_goal_type }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Info, null, modifier = Modifier.size(16.dp), tint = surfaceColors.text3)
                        }
                    }
                ) {
                    val templateName = state.templates.find { it.id == state.templateId }?.name
                    PickerValue(
                        label = templateName ?: when(state.type) {
                            GoalType.SAVINGS -> stringResource(Res.string.goal_type_savings)
                            GoalType.EMERGENCY_FUND -> stringResource(Res.string.goal_type_emergency)
                            GoalType.DEBT_PAYOFF -> stringResource(Res.string.goal_type_debt)
                            GoalType.RETIREMENT -> stringResource(Res.string.goal_type_retirement)
                            GoalType.BIG_PURCHASE -> stringResource(Res.string.goal_type_purchase)
                            GoalType.INVESTMENT -> stringResource(Res.string.goal_type_investment)
                        },
                        icon = Icons.Default.TrackChanges
                    )
                }
            }

            if (state.endDate != null) item {
                TextButton(onClick = { onIntent(AddGoalIntent.UpdateEndDate(null)) }) {
                    Text(stringResource(Res.string.goal_form_clear_date))
                }
            }

            item {
                RecordGroup(inset = false) {
                    Field(
                        label = stringResource(Res.string.start),
                        onClick = { openStartDatePicker.value = true },
                        trailingAction = {
                            Icon(Icons.Default.Info, null, modifier = Modifier.size(14.dp).clickable { helpTextRes = Res.string.help_start_date }, tint = surfaceColors.text3)
                        }
                    ) {
                        PickerValue(
                            label = DateUtils.formatDate(state.startDate),
                            icon = Icons.Default.CalendarMonth
                        )
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(space.medium)) {
                    Column(modifier = Modifier.weight(1f)) {
                        CategorySelector(
                            selected = state.category,
                            onSelect = { onIntent(AddGoalIntent.UpdateCategory(it)) },
                            onHelp = { helpTextRes = Res.string.help_goal_type }
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        PrioritySelector(
                            selected = state.priority,
                            onSelect = { onIntent(AddGoalIntent.UpdatePriority(it)) },
                            onHelp = { helpTextRes = Res.string.help_priority }
                        )
                    }
                }
            }

            item {
                RecurrenceSelector(
                    selected = state.recurrence,
                    onSelect = { onIntent(AddGoalIntent.UpdateRecurrence(it)) }
                )
            }

            item {
                LargeAmountCard(
                    autoFocus = false,
                    amount = state.monthlyTarget,
                    onAmountChange = { onIntent(AddGoalIntent.UpdateMonthlyTarget(it)) },
                    onCalcClick = { showMonthlyCalculator = true },
                    label = stringResource(Res.string.review_monthly)
                )
                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    FintrackLabelSmallText(text = stringResource(Res.string.label_monthly_trend), color = surfaceColors.text3)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp).clickable { helpTextRes = Res.string.help_monthly_target },
                        tint = surfaceColors.text3
                    )
                }
            }

            item {
                FeasibilityIndicator(state)
            }

            item {
                TitledField(
                    label = stringResource(Res.string.description),
                    value = state.description,
                    onValueChange = { onIntent(AddGoalIntent.UpdateDescription(it)) },
                    placeholder = stringResource(Res.string.label_note)
                )
            }
        }
    }

    if (showGoalTypePicker) {
        GoalTypePickerSheet(
            state = state,
            onSelectType = {
                onIntent(AddGoalIntent.UpdateType(it))
                onIntent(AddGoalIntent.UpdateTemplateId(null))
                showGoalTypePicker = false
            },
            onSelectTemplate = {
                onIntent(AddGoalIntent.UpdateTemplateId(it.id))
                onIntent(AddGoalIntent.UpdateType(it.systemType))
                showGoalTypePicker = false
            },
            onAddTemplate = { onIntent(AddGoalIntent.AddTemplate(it)) },
            onUpdateTemplate = { onIntent(AddGoalIntent.UpdateTemplate(it)) },
            onDeleteTemplate = { onIntent(AddGoalIntent.DeleteTemplate(it)) },
            onDismiss = { showGoalTypePicker = false }
        )
    }

    if (helpTextRes != null) {
        AlertDialog(
            onDismissRequest = { helpTextRes = null },
            confirmButton = {
                TextButton(onClick = { helpTextRes = null }) {
                    Text(stringResource(Res.string.confirm))
                }
            },
            text = { Text(stringResource(helpTextRes!!)) },
            containerColor = surfaceColors.bg1,
            titleContentColor = surfaceColors.text,
            textContentColor = surfaceColors.text2
        )
    }

    if (showTargetCalculator) {
        CalculatorBottomSheet(
            initialAmount = state.targetAmount,
            onConfirm = {
                onIntent(AddGoalIntent.UpdateTargetAmount(it))
                showTargetCalculator = false
            },
            onDismiss = { showTargetCalculator = false }
        )
    }

    if (showSavedCalculator) {
        CalculatorBottomSheet(
            initialAmount = state.savedAmount,
            onConfirm = {
                onIntent(AddGoalIntent.UpdateSavedAmount(it))
                showSavedCalculator = false
            },
            onDismiss = { showSavedCalculator = false }
        )
    }

    if (showMonthlyCalculator) {
        CalculatorBottomSheet(
            initialAmount = state.monthlyTarget,
            onConfirm = {
                onIntent(AddGoalIntent.UpdateMonthlyTarget(it))
                showMonthlyCalculator = false
            },
            onDismiss = { showMonthlyCalculator = false }
        )
    }

    JalaliDatePickerBottomSheet(
        openSheet = openStartDatePicker,
        initialDate = JalaliCalendar.fromTimestamp(state.startDate),
        onConfirm = { onIntent(AddGoalIntent.UpdateStartDate(it.toTimestamp())) }
    )

    JalaliDatePickerBottomSheet(
        openSheet = openEndDatePicker,
        initialDate = JalaliCalendar.fromTimestamp(state.endDate ?: state.startDate),
        disableBeforeDate = JalaliCalendar.fromTimestamp(state.startDate),
        onConfirm = { onIntent(AddGoalIntent.UpdateEndDate(it.toTimestamp())) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalTypePickerSheet(
    state: AddGoalState,
    onSelectType: (GoalType) -> Unit,
    onSelectTemplate: (GoalTemplate) -> Unit,
    onAddTemplate: (GoalTemplate) -> Unit,
    onUpdateTemplate: (GoalTemplate) -> Unit,
    onDeleteTemplate: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val types = listOf(
        GoalType.SAVINGS to Res.string.goal_type_savings,
        GoalType.EMERGENCY_FUND to Res.string.goal_type_emergency,
        GoalType.DEBT_PAYOFF to Res.string.goal_type_debt,
        GoalType.RETIREMENT to Res.string.goal_type_retirement,
        GoalType.BIG_PURCHASE to Res.string.goal_type_purchase,
        GoalType.INVESTMENT to Res.string.goal_type_investment
    )

    var templateDraft by remember { mutableStateOf<GoalTemplate?>(null) }
    var templateToDelete by remember { mutableStateOf<GoalTemplate?>(null) }

    SheetFrame(
        title = stringResource(Res.string.label_type_goal),
        onDismiss = onDismiss,
        primaryButtonText = stringResource(Res.string.label_add_goal_type),
        onPrimaryClick = { templateDraft = GoalTemplate(name = "") }
    ) {
        LazyColumn(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FintrackLabelMediumText(text = stringResource(Res.string.label_default), color = LocalFintrackColors.current.text3)
                Spacer(Modifier.height(8.dp))
            }
            items(types.size) { index ->
                val (type, labelRes) = types[index]
                ItemSelected(
                    isSelected = state.templateId == null && state.type == type,
                    item = ItemUi(id = index.toLong(), title = UiText.StringResourceText(labelRes), iconId = 1, colorId = 1),
                    onToggle = { onSelectType(type) }
                )
            }

            if (state.templates.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(16.dp))
                    FintrackLabelMediumText(text = stringResource(Res.string.label_manage_goal_types), color = LocalFintrackColors.current.text3)
                    Spacer(Modifier.height(8.dp))
                }
                items(state.templates.size) { index ->
                    val template = state.templates[index]
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            ItemSelected(
                                isSelected = state.templateId == template.id,
                                item = ItemUi(id = template.id, title = UiText.DynamicString(template.name), iconId = 1, colorId = 1),
                                onToggle = { onSelectTemplate(template) }
                            )
                        }
                        RecordActionsMenu(
                            name = template.name,
                            onEdit = { templateDraft = template },
                            onDelete = { templateToDelete = template }
                        )
                    }
                }
            }
        }
    }

    templateDraft?.let { template ->
        var name by remember(template) { mutableStateOf(template.name) }
        val adding = template.id == 0L
        AlertDialog(
            onDismissRequest = { templateDraft = null },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val updated = template.copy(name = name.trim())
                        if (adding) onAddTemplate(updated) else onUpdateTemplate(updated)
                        templateDraft = null
                    }
                ) {
                    Text(stringResource(if (adding) Res.string.confirm else Res.string.entity_save_changes))
                }
            },
            title = { Text(stringResource(if (adding) Res.string.label_add_goal_type else Res.string.edit)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.label_title)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
    templateToDelete?.let { template ->
        DeleteBottomSheet(
            itemName = template.name,
            dismissClicked = { templateToDelete = null },
            confirmClicked = {
                templateToDelete = null
                onDeleteTemplate(template.id)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BasketPickerSheet(
    state: AddGoalState,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    SheetFrame(
        title = stringResource(Res.string.label_financial_basket),
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ItemSelected(
                isSelected = state.basketId == null,
                item = ItemUi(id = -1, title = UiText.StringResourceText(Res.string.label_no_basket), iconId = 1, colorId = 1),
                onToggle = { onSelect(null) }
            )

            state.baskets.forEach { basket ->
                ItemSelected(
                    isSelected = state.basketId == basket.id,
                    item = ItemUi(id = basket.id, title = UiText.DynamicString(basket.name), iconId = basket.iconId, colorId = basket.colorId),
                    onToggle = { onSelect(basket.id) }
                )
            }
        }
    }
}

@Composable
private fun FeasibilityIndicator(state: AddGoalState) {
    val target = state.targetAmount.toLongOrNull() ?: 0L
    val saved = state.savedAmount.toLongOrNull() ?: 0L
    val monthly = state.monthlyTarget.toLongOrNull() ?: 0L

    if (target == 0L || monthly == 0L) return

    val remaining = target - saved
    val monthsNeeded = if (monthly > 0) remaining.toFloat() / monthly else Float.MAX_VALUE

    val isRealistic = state.endDate?.let {
        val monthsToDeadline = (it - state.startDate) / (1000L * 60 * 60 * 24 * 30)
        monthsNeeded <= monthsToDeadline
    } ?: true

    val surfaceColors = LocalFintrackColors.current
    FintrackCard(
        tone = if (isRealistic) CardTone.Default else CardTone.Error,
        padding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isRealistic) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isRealistic) FintrackGreen else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                FintrackLabelSmallText(text = stringResource(Res.string.label_feasibility), color = surfaceColors.text3)
                FintrackBodyMediumText(
                    text = if (isRealistic) stringResource(Res.string.msg_feasibility_realistic) else stringResource(Res.string.msg_feasibility_unrealistic),
                    color = if (isRealistic) surfaceColors.text else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TitledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val surfaceColors = LocalFintrackColors.current
    FintrackCard(padding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FintrackLabelSmallText(text = label, color = surfaceColors.text3)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = surfaceColors.text).withContentAlignment(),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(FintrackGreen),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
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
    Column {
        FintrackLabelMediumText(
            text = stringResource(Res.string.installment_frequency),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FintrackCard(padding = 10.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                types.forEach { (type, labelRes) ->
                    Chip(
                        active = selected == type,
                        onClick = { onSelect(type) },
                        modifier = Modifier.weight(1f)
                    ) {
                        FintrackLabelSmallText(text = stringResource(labelRes))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySelector(
    selected: GoalCategory,
    onSelect: (GoalCategory) -> Unit,
    onHelp: () -> Unit
) {
    val categories = listOf(
        GoalCategory.SHORT_TERM to Res.string.category_short,
        GoalCategory.MID_TERM to Res.string.category_mid,
        GoalCategory.LONG_TERM to Res.string.category_long
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FintrackLabelMediumText(text = stringResource(Res.string.label_category_goal))
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(14.dp).clickable { onHelp() },
                tint = LocalFintrackColors.current.text3
            )
        }
        FintrackCard(padding = 4.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                categories.forEach { (cat, labelRes) ->
                    Chip(
                        active = selected == cat,
                        onClick = { onSelect(cat) },
                        modifier = Modifier.weight(1f)
                    ) {
                        FintrackLabelSmallText(text = stringResource(labelRes))
                    }
                }
            }
        }
    }
}

@Composable
private fun PrioritySelector(
    selected: GoalPriority,
    onSelect: (Priority: GoalPriority) -> Unit,
    onHelp: () -> Unit
) {
    val priorities = listOf(
        GoalPriority.LOW to Res.string.priority_low,
        GoalPriority.MEDIUM to Res.string.priority_medium,
        GoalPriority.HIGH to Res.string.priority_high_goal
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FintrackLabelMediumText(text = stringResource(Res.string.label_priority))
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(14.dp).clickable { onHelp() },
                tint = LocalFintrackColors.current.text3
            )
        }
        FintrackCard(padding = 4.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                priorities.forEach { (prio, labelRes) ->
                    Chip(
                        active = selected == prio,
                        onClick = { onSelect(prio) },
                        modifier = Modifier.weight(1f)
                    ) {
                        FintrackLabelSmallText(text = stringResource(labelRes))
                    }
                }
            }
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
