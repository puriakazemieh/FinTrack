package com.kazemieh.financialsource.ui.add

import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.jalaliMonthNameResource
import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Source
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.CardItem
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.model.ItemUi
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.ColorSwatches
import com.kazemieh.designsystem.component.surface.EntityDeleteButton
import com.kazemieh.designsystem.component.surface.FormTypeSelector
import com.kazemieh.designsystem.component.surface.IconGrid
import com.kazemieh.designsystem.model.Bank
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.designsystem.picker.FinTrackSourceIcons
import com.kazemieh.financialsource.ui.list.sourceCurrency
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSourceBottomSheet(
    viewModel: AddSourceViewModel = koinViewModel(),
    selectedSource: Source? = null,
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Source) -> Unit)? = null,
    onDeleted: () -> Unit = onDismiss,
    setSource: (Source) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val currentCurrency = com.kazemieh.designsystem.LocalCurrency.current
    var showDeleteSheet by remember(selectedSource?.id) { mutableStateOf(false) }

    LaunchedEffect(selectedSource?.id) {
        if (selectedSource != null) viewModel.onIntent(AddSourceIntent.StartEdit(selectedSource))
        else viewModel.onIntent(AddSourceIntent.StartAdd(currentCurrency.code))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AddSourceEffect.SavedSource -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            setSource(effect.source)
                        }
                    }
                }

                AddSourceEffect.OnDismiss -> onDismiss()
            }
        }
    }

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = { viewModel.onIntent(AddSourceIntent.OnDismiss) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        AddSourceContent(
            state = state,
            onIntent = viewModel::onIntent,
            onNavigateToTransactions = onNavigateToTransactions,
            onDeleteClick = if (selectedSource != null && !selectedSource.isDefault) {
                { showDeleteSheet = true }
            } else null
        )
    }

    if (showDeleteSheet && selectedSource != null) {
        com.kazemieh.financialsource.ui.delete.DeleteSourceBottomSheet(
            source = selectedSource,
            onDismiss = { showDeleteSheet = false },
            deleted = {
                showDeleteSheet = false
                onDeleted()
            }
        )
    }
}

@Composable
fun AddSourceContent(
    state: AddSourceState,
    onIntent: (AddSourceIntent) -> Unit,
    onNavigateToTransactions: ((Source) -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    val showSmsSenderPicker = remember { androidx.compose.runtime.mutableStateOf(false) }
    var expirationPart by remember(state.mode) { mutableStateOf<ExpirationPart?>(null) }
    var balanceInput by remember(state.mode) {
        val text = state.draft.balance.takeUnless { it == 0L }?.toString().orEmpty()
        mutableStateOf(TextFieldValue(text, TextRange(text.length)))
    }
    LaunchedEffect(state.draft.balance) {
        if (parseSourceBalance(balanceInput.text) != state.draft.balance) {
            val text = state.draft.balance.takeUnless { it == 0L }?.toString().orEmpty()
            balanceInput = TextFieldValue(text, TextRange(text.length))
        }
    }
    val surfaceColors = LocalFintrackColors.current
    val rainbowColors = FinTrackPickerColors.rainbow()
    val colors = rainbowColors.map { it.color }
    val selectedColorIndex = remember(state.draft.colorId, rainbowColors) {
        rainbowColors.indexOfFirst { it.id == state.draft.colorId }.coerceAtLeast(0)
    }
    val selectedIconIndex = remember(state.draft.iconId, state.draft.type) {
        val icons =
            if (state.draft.type == TypeSource.CREDIT) FinTrackSourceIcons.icons else FinTrackIcons.icons
        icons.indexOfFirst { it.id == state.draft.iconId }
    }

    val credit = state.draft.type == TypeSource.CREDIT
    val fields = rememberLazyListState()
    val details = rememberRecordDetails(fields, state.mode)
    val icons = if (credit) FinTrackSourceIcons.icons else FinTrackIcons.icons
    val draft = state.draft
    val number = KeyboardType.Number
    val bankSenders = sourceSmsSenderOptions()

    AddFrame(
        feedbackText = state.saveError?.asString(),
        title = stringResource(if (state.mode is AddSourceMode.Edit) Res.string.record_edit_source else Res.string.record_new_source),
        showHero = false,
        backInsteadOfClose = true,
        showCloseAction = true,
        primaryLabel = stringResource(
            if (state.mode is AddSourceMode.Edit) Res.string.entity_save_changes else Res.string.btn_save_source
        ),
        onPrimaryClick = { onIntent(AddSourceIntent.Save) },
        onClose = { onIntent(AddSourceIntent.OnDismiss) },
    ) {
        LazyColumn(
            state = fields,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
        ) {
            item {
                RecordHero(
                    icon = icons.getOrNull(selectedIconIndex)?.takeUnless { credit && it.id == 1000 && !draft.isIconManuallySelected },
                    fallback = com.kazemieh.designsystem.DesignIcons.Wallet,
                    onClick = { onIntent(if (state.isPickerOpen) AddSourceIntent.ClosePicker else AddSourceIntent.OpenPicker) },
                    swatch = draft.colorId?.let { colors.getOrNull(selectedColorIndex) }
                )
            }
            if (state.isPickerOpen) item {
                RecordGroup {
                    ColorSwatches(colors, selectedColorIndex, { onIntent(AddSourceIntent.SetColorIcon(rainbowColors[it].id, draft.iconId)) })
                    IconGrid(icons, selectedIconIndex, surfaceColors.accent, { onIntent(AddSourceIntent.SetColorIcon(draft.colorId, icons[it].id)) })
                }
            }
            if (state.mode == AddSourceMode.Add) item {
                SourceTypeSelector(draft.type) { onIntent(AddSourceIntent.UpdateType(it)) }
            }
            item {
                RecordGroup {
                    RecordInput(stringResource(Res.string.record_name), draft.name, stringResource(Res.string.hint_source_name_placeholder), required = true) {
                        onIntent(AddSourceIntent.UpdateName(it))
                    }
                    if (credit) {
                        RecordInput(stringResource(Res.string.card_number_label), draft.cardNumber.orEmpty(),
                            stringResource(Res.string.label_card_16_digits), number, maskCard = true, numberMaxLength = 16,
                            fourDigitGroupPrefix = "") {
                            onIntent(AddSourceIntent.UpdateCardNumber(it))
                        }
                    }
                    RecordRow(stringResource(Res.string.record_currency)) {
                        FintrackBodyMediumText(sourceCurrency(draft.currencyCode).symbol, color = surfaceColors.text)
                    }
                    RecordInput(stringResource(Res.string.record_opening), balanceInput.text,
                        stringResource(Res.string.label_zero), number, SourceBalanceTransformation(), allowNegative = true, allowNumberCalculator = true) { text ->
                        parseSourceBalance(text)?.let { amount ->
                            balanceInput = TextFieldValue(text, TextRange(text.length))
                            onIntent(AddSourceIntent.UpdateBalance(amount))
                        }
                    }
                }
            }
            if (onDeleteClick != null) item {
                EntityDeleteButton(stringResource(Res.string.entity_delete_source), onDeleteClick)
            }
            recordDetailsHeader(details)
            if (details.expanded) {
                item {
                    RecordGroup {
                        if (state.mode is AddSourceMode.Edit) {
                            SourceTypeSelector(draft.type) { onIntent(AddSourceIntent.UpdateType(it)) }
                            val original = state.existingSource
                            if (original != null && onNavigateToTransactions != null) {
                                RecordRow(stringResource(Res.string.entity_view_transactions), onClick = {
                                    onNavigateToTransactions(original)
                                    onIntent(AddSourceIntent.OnDismiss)
                                }) { FintrackBodyMediumText(original.name) }
                            }
                        }
                        RecordInput(
                            label = stringResource(Res.string.description_label),
                            value = draft.description.orEmpty(),
                            placeholder = stringResource(Res.string.hint_optional_note),
                            multiline = true
                        ) { onIntent(AddSourceIntent.UpdateDescription(it)) }
                        if (credit) {
                            RecordInput(stringResource(Res.string.label_cvv2), draft.cvv2.orEmpty(), keyboard = number,
                                numberMaxLength = 4,
                                transformation = androidx.compose.ui.text.input.PasswordVisualTransformation()) { onIntent(AddSourceIntent.UpdateCvv2(it)) }
                            RecordRow(stringResource(Res.string.label_exp_month), { expirationPart = ExpirationPart.MONTH }) {
                                val month = expirationNumber(draft.expirationMonth)?.takeIf { it in 1..12 }
                                FintrackBodyMediumText(
                                    if (month != null) stringResource(jalaliMonthNameResource(month))
                                    else localizedDigits(draft.expirationMonth.orEmpty())
                                )
                            }
                            RecordRow(stringResource(Res.string.label_exp_year), { expirationPart = ExpirationPart.YEAR }) {
                                FintrackBodyMediumText(localizedDigits(draft.expirationYear.orEmpty()))
                            }
                            RecordInput(stringResource(Res.string.label_shaba_no_ir), draft.shabaNumber.orEmpty(),
                                keyboard = number, numberMaxLength = 24, fourDigitGroupPrefix = "IR",
                                numberPrefix = draft.shabaNumber.orEmpty().take(2).takeIf { it.equals("IR", true) }.orEmpty()) {
                                onIntent(AddSourceIntent.UpdateShabaNumber(it))
                            }
                            RecordInput(stringResource(Res.string.label_account_number), draft.accountNumber.orEmpty(),
                                keyboard = number, fourDigitGroupPrefix = "", numberMaxLength = 32) { onIntent(AddSourceIntent.UpdateAccountNumber(it)) }
                            RecordRow(stringResource(Res.string.onboarding_perm_sms_title), { showSmsSenderPicker.value = true }) {
                                FintrackBodyMediumText(bankSenders.find { it.first == draft.smsSender }?.second
                                    ?: stringResource(Res.string.label_auto_detect), color = surfaceColors.text)
                            }
                            RecordInput(stringResource(Res.string.label_branch_code), draft.branchCode.orEmpty(), keyboard = number) {
                                onIntent(AddSourceIntent.UpdateBranchCode(it))
                            }
                            RecordInput(stringResource(Res.string.label_branch_name), draft.branchName.orEmpty()) {
                                onIntent(AddSourceIntent.UpdateBranchName(it))
                            }
                        }
                    }
                }
                if (credit && !draft.cardNumber.isNullOrBlank()) item {
                    val card = draft.cardNumber.orEmpty()
                    CardItem(name = draft.name, cardNumber = card, bank = remember(card) { Bank.fromCardNumber(card) }, iconId = draft.iconId)
                }
            }
        }
    }
    expirationPart?.takeIf { credit }?.let { part ->
        CardExpirationSheet(
            initialMonth = draft.expirationMonth,
            initialYear = draft.expirationYear,
            initialPart = part,
            onDismiss = { expirationPart = null },
            onSelect = { month, year -> onIntent(AddSourceIntent.UpdateExpiration(month, year)) }
        )
    }
    if (showSmsSenderPicker.value) {
        val items = remember(bankSenders) {
            val list = mutableListOf(
                ItemUi(
                    id = -1, title = UiText.StringResourceText(
                        Res.string.label_auto_detect
                    )
                )
            )
            list.addAll(bankSenders.map { (sender, name) ->
                ItemUi(
                    id = sender.hashCode().toLong(),
                    title = UiText.DynamicString("$name ($sender)")
                )
            })
            list.toSet()
        }
        com.kazemieh.designsystem.component.bottomsheet.SelectableListBottomSheet(
            title = stringResource(Res.string.onboarding_perm_sms_title),
            items = items,
            initialSelection = items.filter {
                if (state.draft.smsSender == null) it.id == -1L else it.id == state.draft.smsSender.hashCode()
                    .toLong()
            }.toSet(),
            onConfirm = { selected, _ ->
                val selectedItem = selected.firstOrNull()
                if (selectedItem?.id == -1L) {
                    onIntent(AddSourceIntent.UpdateSmsSender(null))
                } else {
                    val sender = bankSenders.find {
                        it.first.hashCode().toLong() == selectedItem?.id
                    }?.first
                    onIntent(AddSourceIntent.UpdateSmsSender(sender))
                }
                showSmsSenderPicker.value = false
            },
            onDismiss = { showSmsSenderPicker.value = false }
        )
    }
}

@Composable
private fun SourceTypeSelector(
    selectedType: TypeSource,
    onTypeSelected: (TypeSource) -> Unit
) {
    FormTypeSelector(
        options = TypeSource.entries.map { it to it.value.asString() },
        selected = selectedType,
        onSelect = onTypeSelected
    )
}

@Composable
internal fun sourceSmsSenderOptions(): List<Pair<String, String>> = listOf(
    "blubank" to stringResource(Res.string.bank_blu),
    "BankMellat" to stringResource(Res.string.bank_mellat),
    "SaderatBank" to stringResource(Res.string.bank_saderat),
    "Pasargad" to stringResource(Res.string.bank_pasargad),
    "SamanBank" to stringResource(Res.string.bank_saman)
)
