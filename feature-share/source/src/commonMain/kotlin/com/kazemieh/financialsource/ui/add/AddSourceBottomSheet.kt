package com.kazemieh.financialsource.ui.add

import fintrack.core.designsystem.generated.resources.choose_icon
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.foundation.layout.size
import com.kazemieh.designsystem.component.surface.EntityDeleteButton
import com.kazemieh.designsystem.component.surface.FormTypeSelector
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.financialsource.ui.list.sourceCurrency
import com.kazemieh.common.model.Source
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.CardItem
import com.kazemieh.designsystem.component.FinTrackLeadingIcon
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackHeadlineLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FourDigitGroupingTransformation
import com.kazemieh.designsystem.component.LeadingIconStyle
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.ColorSwatches
import com.kazemieh.designsystem.component.surface.Field
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.IconGrid
import com.kazemieh.designsystem.component.fintrackTextFieldColors
import com.kazemieh.designsystem.component.model.ItemUi
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.model.Bank
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.designsystem.picker.FinTrackSourceIcons
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.bank_blu
import fintrack.core.designsystem.generated.resources.bank_mellat
import fintrack.core.designsystem.generated.resources.bank_pasargad
import fintrack.core.designsystem.generated.resources.bank_saderat
import fintrack.core.designsystem.generated.resources.bank_saman
import fintrack.core.designsystem.generated.resources.btn_save_source
import fintrack.core.designsystem.generated.resources.entity_delete_source
import fintrack.core.designsystem.generated.resources.entity_save_changes
import fintrack.core.designsystem.generated.resources.hint_source_name_placeholder
import fintrack.core.designsystem.generated.resources.initial_balance_label
import fintrack.core.designsystem.generated.resources.label_account_number
import fintrack.core.designsystem.generated.resources.label_account_shaba
import fintrack.core.designsystem.generated.resources.label_auto_detect
import fintrack.core.designsystem.generated.resources.label_branch
import fintrack.core.designsystem.generated.resources.label_branch_code
import fintrack.core.designsystem.generated.resources.label_branch_name
import fintrack.core.designsystem.generated.resources.label_card_16_digits
import fintrack.core.designsystem.generated.resources.label_card_info
import fintrack.core.designsystem.generated.resources.label_color
import fintrack.core.designsystem.generated.resources.label_cvv2
import fintrack.core.designsystem.generated.resources.label_exp_month
import fintrack.core.designsystem.generated.resources.label_exp_year
import fintrack.core.designsystem.generated.resources.label_icon
import fintrack.core.designsystem.generated.resources.label_optional
import fintrack.core.designsystem.generated.resources.label_shaba_no_ir
import fintrack.core.designsystem.generated.resources.label_type
import fintrack.core.designsystem.generated.resources.label_zero
import fintrack.core.designsystem.generated.resources.onboarding_perm_sms_title
import fintrack.core.designsystem.generated.resources.source_name_label
import fintrack.core.designsystem.generated.resources.title_edit_source
import fintrack.core.designsystem.generated.resources.title_new_source
import fintrack.core.designsystem.generated.resources.title_source_management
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
                onDismiss()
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

    val editingCard = state.mode is AddSourceMode.Edit && state.draft.type == TypeSource.CREDIT
    val fields = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var pickingCardIcon by remember(editingCard) { mutableStateOf(false) }

    AddFrame(
        feedbackText = state.saveError?.asString(),
        title = if (state.mode == AddSourceMode.Add) stringResource(Res.string.title_new_source) else stringResource(
            Res.string.title_edit_source
        ),
        sub = if (state.mode is AddSourceMode.Edit) null else stringResource(Res.string.title_source_management),
        primaryLabel = stringResource(
            if (state.mode is AddSourceMode.Edit) Res.string.entity_save_changes else Res.string.btn_save_source
        ),
        onPrimaryClick = { onIntent(AddSourceIntent.Save) },
        onClose = { onIntent(AddSourceIntent.OnDismiss) },
        onFilterClick = if (state.mode is AddSourceMode.Edit && onNavigateToTransactions != null) {
            {
                onNavigateToTransactions(
                    Source(
                        id = state.mode.sourceId,
                        name = state.draft.name,
                        description = state.draft.description,
                        balance = state.draft.balance,
                        type = state.draft.type.count,
                        cardNumber = state.draft.cardNumber,
                        colorId = state.draft.colorId ?: 1,
                        iconId = state.draft.iconId ?: 1
                    )
                )
                onIntent(AddSourceIntent.OnDismiss)

            }
        } else null,
        hero = {
            if (editingCard) {
                val icon = FinTrackSourceIcons.icons.getOrNull(selectedIconIndex)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clip(MaterialTheme.shapes.large)
                        .clickable {
                            pickingCardIcon = !pickingCardIcon
                            if (pickingCardIcon) scope.launch { fields.animateScrollToItem(0) }
                        }
                ) {
                    Box(
                        modifier = Modifier.size(74.dp)
                            .background(if (icon == null) surfaceColors.balanceSurface else surfaceColors.cardSurface, MaterialTheme.shapes.large),
                        contentAlignment = Alignment.Center
                    ) {
                        if (icon == null) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = surfaceColors.highlight,
                                modifier = Modifier.size(32.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(icon.resource),
                                contentDescription = null,
                                tint = if (icon.isTintable) surfaceColors.highlight else Color.Unspecified,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    FintrackLabelMediumText(
                        text = stringResource(Res.string.choose_icon),
                        color = surfaceColors.accent
                    )
                }
            } else if (state.draft.type == TypeSource.CREDIT) {
                val bank = remember(state.draft.cardNumber) {
                    Bank.fromCardNumber(state.draft.cardNumber.orEmpty())
                }
                CardItem(
                    name = state.draft.name,
                    cardNumber = state.draft.cardNumber.orEmpty(),
                    bank = bank,
                    iconId = state.draft.iconId
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FinTrackLeadingIcon(
                        colorId = state.draft.colorId ?: 1,
                        iconId = state.draft.iconId ?: 1,
                        style = LeadingIconStyle.Badge,
                        size = 64.dp,
                        iconSize = 32.dp
                    )
                    if (state.draft.name.isNotEmpty()) {
                        FintrackHeadlineLargeText(
                            text = state.draft.name,
                            fontWeight = FontWeight.Bold,
                            color = surfaceColors.text
                        )
                    }
                }
            }
        }
    ) {
        LazyColumn(
            state = fields,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (editingCard && pickingCardIcon) {
                item {
                    IconGrid(
                        icons = FinTrackSourceIcons.icons,
                        pickedIndex = selectedIconIndex,
                        color = surfaceColors.accent,
                        onIconPick = { index ->
                            onIntent(AddSourceIntent.SetColorIcon(state.draft.colorId, FinTrackSourceIcons.icons[index].id))
                            pickingCardIcon = false
                        }
                    )
                }
            }
            item {
                SourceTypeSelector(
                    selectedType = state.draft.type,
                    onTypeSelected = { onIntent(AddSourceIntent.UpdateType(it)) }
                )
            }

            item {
                Field(label = stringResource(Res.string.source_name_label), required = true) {
                    TextField(
                        value = state.draft.name,
                        onValueChange = { onIntent(AddSourceIntent.UpdateName(it)) },
                        placeholder = {
                            FintrackBodyMediumText(
                                text = stringResource(Res.string.hint_source_name_placeholder),
                                color = surfaceColors.text3
                            )
                        },
                        colors = fintrackTextFieldColors(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = surfaceColors.text,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Field(label = stringResource(Res.string.initial_balance_label)) {
                        val balanceColor = when {
                            state.draft.balance < 0L -> MaterialTheme.colorScheme.error
                            state.draft.balance == 0L -> surfaceColors.text2
                            else -> FintrackGreen
                        }
                        TextField(
                            value = balanceInput,
                            onValueChange = { input ->
                                parseSourceBalance(input.text)?.let { amount ->
                                    balanceInput = input
                                    onIntent(AddSourceIntent.UpdateBalance(amount))
                                }
                            },
                            visualTransformation = SourceBalanceTransformation(),
                            placeholder = {
                                FintrackBodyMediumText(
                                    text = stringResource(Res.string.label_zero),
                                    color = surfaceColors.text3
                                )
                            },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = balanceColor
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = balanceColor,
                                fontWeight = FontWeight.Bold,
                                textDirection = androidx.compose.ui.text.style.TextDirection.Ltr
                            ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        suffix = {
                            FintrackLabelSmallText(
                                text = sourceCurrency(state.draft.currencyCode).symbol,
                                color = surfaceColors.text3
                            )
                        }
                    )
                }
            }

            if (state.draft.type == TypeSource.CREDIT) {
                item {
                    FintrackCard(padding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FintrackLabelSmallText(
                                text = stringResource(Res.string.label_card_info) + " (" + stringResource(
                                    Res.string.label_optional
                                ) + ")",
                                color = surfaceColors.text3
                            )

                            TextField(
                                value = state.draft.cardNumber.orEmpty(),
                                onValueChange = { onIntent(AddSourceIntent.UpdateCardNumber(it)) },
                                placeholder = {
                                    FintrackBodyMediumText(
                                        text = stringResource(Res.string.label_card_16_digits),
                                        color = surfaceColors.text3
                                    )
                                },
                                visualTransformation = FourDigitGroupingTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                colors = fintrackTextFieldColors()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(
                                    value = state.draft.cvv2.orEmpty(),
                                    onValueChange = { onIntent(AddSourceIntent.UpdateCvv2(it)) },
                                    placeholder = {
                                        FintrackBodyMediumText(
                                            text = stringResource(Res.string.label_cvv2),
                                            color = surfaceColors.text3
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    colors = fintrackTextFieldColors()
                                )
                                TextField(
                                    value = state.draft.expirationMonth.orEmpty(),
                                    onValueChange = {
                                        onIntent(
                                            AddSourceIntent.UpdateExpirationMonth(
                                                it
                                            )
                                        )
                                    },
                                    placeholder = {
                                        FintrackBodyMediumText(
                                            text = stringResource(Res.string.label_exp_month),
                                            color = surfaceColors.text3
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.5f),
                                    colors = fintrackTextFieldColors()
                                )
                                TextField(
                                    value = state.draft.expirationYear.orEmpty(),
                                    onValueChange = {
                                        onIntent(
                                            AddSourceIntent.UpdateExpirationYear(
                                                it
                                            )
                                        )
                                    },
                                    placeholder = {
                                        FintrackBodyMediumText(
                                            text = stringResource(Res.string.label_exp_year),
                                            color = surfaceColors.text3
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.5f),
                                    colors = fintrackTextFieldColors()
                                )
                            }
                        }
                    }
                }

                item {
                    FintrackCard(padding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FintrackLabelSmallText(
                                text = stringResource(Res.string.label_account_shaba) + " (" + stringResource(
                                    Res.string.label_optional
                                ) + ")",
                                color = surfaceColors.text3
                            )
                            TextField(
                                value = state.draft.shabaNumber.orEmpty(),
                                onValueChange = { onIntent(AddSourceIntent.UpdateShabaNumber(it)) },
                                placeholder = {
                                    FintrackBodyMediumText(
                                        text = stringResource(Res.string.label_shaba_no_ir),
                                        color = surfaceColors.text3
                                    )
                                },
                                visualTransformation = FourDigitGroupingTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                colors = fintrackTextFieldColors()
                            )
                            TextField(
                                value = state.draft.accountNumber.orEmpty(),
                                onValueChange = { onIntent(AddSourceIntent.UpdateAccountNumber(it)) },
                                placeholder = {
                                    FintrackBodyMediumText(
                                        text = stringResource(Res.string.label_account_number),
                                        color = surfaceColors.text3
                                    )
                                },
                                visualTransformation = FourDigitGroupingTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                colors = fintrackTextFieldColors()
                            )
                        }
                    }
                }

                item {
                    FintrackCard(padding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val bankSenders = listOf(
                                "blubank" to stringResource(Res.string.bank_blu),
                                "BankMellat" to stringResource(Res.string.bank_mellat),
                                "SaderatBank" to stringResource(Res.string.bank_saderat),
                                "Pasargad" to stringResource(Res.string.bank_pasargad),
                                "SamanBank" to stringResource(Res.string.bank_saman)
                            )
                            val selectedBankParser = remember(state.draft.smsSender) {
                                bankSenders.find { it.first == state.draft.smsSender }
                            }
                            Field(
                                label = stringResource(Res.string.onboarding_perm_sms_title),
                                onClick = { showSmsSenderPicker.value = true }
                            ) {
                                FintrackBodyMediumText(
                                    text = selectedBankParser?.second
                                        ?: stringResource(Res.string.label_auto_detect),
                                    color = surfaceColors.text3
                                )
                            }

                            FintrackLabelSmallText(
                                text = stringResource(Res.string.label_branch) + " (" + stringResource(
                                    Res.string.label_optional
                                ) + ")",
                                color = surfaceColors.text3
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(
                                    value = state.draft.branchCode.orEmpty(),
                                    onValueChange = { onIntent(AddSourceIntent.UpdateBranchCode(it)) },
                                    placeholder = {
                                        FintrackBodyMediumText(
                                            text = stringResource(Res.string.label_branch_code),
                                            color = surfaceColors.text3
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    colors = fintrackTextFieldColors()
                                )
                                TextField(
                                    value = state.draft.branchName.orEmpty(),
                                    onValueChange = { onIntent(AddSourceIntent.UpdateBranchName(it)) },
                                    placeholder = {
                                        FintrackBodyMediumText(
                                            text = stringResource(Res.string.label_branch_name),
                                            color = surfaceColors.text3
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = fintrackTextFieldColors()
                                )
                            }
                        }
                    }
                }
            }

            if (editingCard && !state.draft.cardNumber.isNullOrBlank()) {
                item {
                    val number = state.draft.cardNumber.orEmpty()
                    CardItem(
                        name = state.draft.name,
                        cardNumber = number,
                        bank = remember(number) { Bank.fromCardNumber(number) },
                        iconId = state.draft.iconId
                    )
                }
            }
            if (!editingCard) item {
                val isCredit = state.draft.type == TypeSource.CREDIT
                val iconList = if (isCredit) FinTrackSourceIcons.icons else FinTrackIcons.icons
                com.kazemieh.designsystem.component.surface.CollapsibleColorIconPickers(
                    colors = colors,
                    selectedColorIndex = selectedColorIndex,
                    onColorPick = {
                        onIntent(
                            AddSourceIntent.SetColorIcon(
                                rainbowColors[it].id,
                                state.draft.iconId
                            )
                        )
                    },
                    icons = iconList,
                    selectedIconIndex = selectedIconIndex.coerceAtLeast(0),
                    onIconPick = {
                        onIntent(
                            AddSourceIntent.SetColorIcon(
                                state.draft.colorId,
                                iconList[it].id
                            )
                        )
                    },
                    showColorPicker = !isCredit,
                    showIconPicker = true
                )
            }
            if (onDeleteClick != null) {
                item {
                    EntityDeleteButton(
                        label = stringResource(Res.string.entity_delete_source),
                        onClick = onDeleteClick
                    )
                }
            }
        }
    }

    if (showSmsSenderPicker.value) {
        val bankSenders = listOf(
            "blubank" to stringResource(Res.string.bank_blu),
            "BankMellat" to stringResource(Res.string.bank_mellat),
            "SaderatBank" to stringResource(Res.string.bank_saderat),
            "Pasargad" to stringResource(Res.string.bank_pasargad),
            "SamanBank" to stringResource(Res.string.bank_saman)
        )
        val items = remember {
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
