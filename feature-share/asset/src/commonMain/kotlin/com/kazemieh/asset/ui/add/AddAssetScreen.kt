package com.kazemieh.asset.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.asset.ui.AssetEffect
import com.kazemieh.asset.ui.AssetIntent
import com.kazemieh.asset.ui.AssetViewModel
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackGreenDark
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.NumberCommaTransformation
import com.kazemieh.designsystem.component.PersianNumberTransformation
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.RecordChoice
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordInput
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.RecordSwitch
import com.kazemieh.designsystem.component.surface.RemovableChip
import com.kazemieh.designsystem.component.surface.SectionContainer
import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.jalali.JalaliCalendar
import com.kazemieh.money.Currency
import com.kazemieh.person.ui.list.PersonPickerBottomSheet
import com.kazemieh.tag.ui.list.TagPickerBottomSheet
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.Res
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAssetScreen(
    assetId: Long?,
    initialMarketCode: String? = null,
    onBack: () -> Unit,
    onRegisterTransaction: (Asset, String, TransactionType) -> Unit,
    viewModel: AssetViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.onIntent(AssetIntent.LoadFormData)
    }
    val surfaceColors = LocalFintrackColors.current
    val isEdit = assetId != null && assetId != 0L
    val dismissForm = {
        viewModel.onIntent(AssetIntent.AssetFormDismissed(isEdit))
        onBack()
    }

    val existing = state.selectedAsset?.takeIf { isEdit && it.id == assetId }
    var description by rememberSaveable(assetId) { mutableStateOf<String?>(null) }
    var name by rememberSaveable(assetId) { mutableStateOf("") }
    var type by rememberSaveable(assetId) { mutableStateOf(AssetType.GOLD) }
    var quantity by rememberSaveable(assetId) { mutableStateOf("") }
    var purchasePrice by rememberSaveable(assetId) { mutableStateOf("") }
    var marketCode by rememberSaveable(assetId) { mutableStateOf(initialMarketCode) }
    var isBuy by rememberSaveable(assetId) { mutableStateOf(true) }
    var showMarketPicker by remember { mutableStateOf(false) }
    var showQuantityCalc by remember { mutableStateOf(false) }
    var showPriceCalc by remember { mutableStateOf(false) }
    var showTypePicker by remember { mutableStateOf(false) }

    val now = remember { Clock.System.now().toEpochMilliseconds() }
    var purchaseDate by rememberSaveable(assetId) { mutableStateOf(if (isEdit) null else now) }
    val showDate = remember { mutableStateOf(false) }
    val priceFocus = remember { FocusRequester() }
    val calendar = LocalCalendarSystem.current
    val currency = LocalCurrency.current
    val selectedMarketRate = state.marketRates.firstOrNull { it.code == marketCode }

    // Transaction Registration
    var registerTransaction by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var selectedSource by remember { mutableStateOf<Source?>(null) }
    var selectedPersons by remember { mutableStateOf<Set<Person>>(emptySet()) }
    var selectedTags by remember { mutableStateOf<Set<Tag>>(emptySet()) }

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showSourcePicker by remember { mutableStateOf(false) }
    var showPersonPicker by remember { mutableStateOf(false) }
    var showTagPicker by remember { mutableStateOf(false) }

    LaunchedEffect(
        state.defaultIncomeCategory,
        state.defaultExpenseCategory,
        state.defaultSource,
        isBuy
    ) {
        if (selectedCategory == null || state.defaultIncomeCategory != null || state.defaultExpenseCategory != null) {
            selectedCategory =
                if (isBuy) state.defaultExpenseCategory else state.defaultIncomeCategory
        }
        if (!isEdit && selectedSource == null) {
            selectedSource = state.defaultSource
        }
    }

    LaunchedEffect(assetId) {
        viewModel.onIntent(AssetIntent.AssetFormOpened(isEdit))
        if (assetId != null && assetId != 0L) {
            viewModel.onIntent(AssetIntent.LoadAsset(assetId))
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onIntent(AssetIntent.SyncRates(com.kazemieh.common.analytics.RefreshTrigger.INITIAL))
    }

    LaunchedEffect(initialMarketCode, state.marketRates) {
        if ((assetId != null && assetId != 0L) || initialMarketCode == null) return@LaunchedEffect
        state.marketRates.firstOrNull { it.code.equals(initialMarketCode, ignoreCase = true) }?.let { rate ->
            viewModel.onIntent(AssetIntent.MarketRateSelected(rate))
            type = rate.type
            marketCode = rate.code
            if (name.isBlank()) name = rate.name
            if (purchasePrice.isBlank()) purchasePrice = rate.price.toString()
        }
    }

    LaunchedEffect(existing) {
        existing?.let { asset ->
            description = asset.description
            name = asset.name
            type = asset.type
            quantity = kotlin.math.abs(asset.quantity).toString()
            purchasePrice = asset.purchasePrice.toString()
            marketCode = asset.marketCode
            isBuy = asset.quantity >= 0
            purchaseDate = asset.purchaseDate
            selectedSource = state.selectedAssetSource
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AssetEffect.AssetAdded -> {
                    onBack()
                }

                is AssetEffect.ShowMessage -> {}
            }
        }
    }

    val q = quantity.toDoubleOrNull() ?: 0.0
    val price = purchasePrice.toLongOrNull()
    val p = price ?: 0L
    val total = q * p
    val totalPrice = total.toLong()
    val canSave = name.isNotBlank() && q.isFinite() && q > 0 && price != null &&
        total < Long.MAX_VALUE.toDouble() && (!registerTransaction || selectedCategory?.id != null && selectedSource?.id != null)
    val quantityUnit = type.quantityUnit(marketCode)

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = { if (!state.isSavingAsset) dismissForm() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        val focusManager = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        fun closeKeyboard() {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }

        AddFrame(
            title = if (isEdit) stringResource(Res.string.title_edit_asset) else stringResource(Res.string.title_add_asset),
            backInsteadOfClose = true,
            showCloseAction = true,
            showHero = false,
            primaryLabel = stringResource(if (isEdit) Res.string.action_save else Res.string.record_save_asset),
            primaryEnabled = canSave && !state.isSavingAsset && (!isEdit || existing != null),
            isLoading = state.isSavingAsset,
            feedbackText = if (state.assetSaveFailed) stringResource(Res.string.entity_save_failed) else null,
            onPrimaryClick = {
                val draft = existing ?: Asset(
                    name = name, type = type, quantity = q, purchasePrice = p, currency = currency.code, colorId = 1, iconId = 1
                )
                val sameMarket = draft.marketCode == marketCode && draft.type == type
                val asset = draft.copy(
                    description = description,
                    name = name.trim(),
                    type = type,
                    quantity = if (isBuy) q else -q,
                    purchasePrice = p,
                    marketCode = marketCode,
                    purchaseDate = purchaseDate,
                    purchaseSourceId = selectedSource?.id ?: existing?.purchaseSourceId,
                    currentPrice = draft.currentPrice.takeIf { sameMarket },
                    lastUpdate = draft.lastUpdate.takeIf { sameMarket }
                )
                viewModel.onIntent(
                    AssetIntent.AddAsset(
                        asset = asset,
                        registerTransaction = registerTransaction,
                        category = selectedCategory,
                        source = selectedSource,
                        persons = selectedPersons,
                        tags = selectedTags,
                        isBuy = isBuy
                    )
                )
            },
            onClose = { if (!state.isSavingAsset) dismissForm() },
            onFilterClick = null
        ) {
            val details = rememberRecordDetails(record = assetId)
            var focusPrice by remember { mutableStateOf(false) }
            LaunchedEffect(focusPrice) {
                if (focusPrice && details.list.layoutInfo.visibleItemsInfo.none { it.index == 1 }) {
                    details.list.scrollToItem(1)
                }
            }
            LazyColumn(
                state = details.list,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    FinancialSummaryCard(
                        title = stringResource(if (isBuy) Res.string.asset_buy_value else Res.string.asset_sell_value),
                        value = totalPrice.toPersianPrice(),
                        unit = if (existing == null) localizedCurrencyUnit() else localizedCurrencyUnit(Currency.valueOf(existing.currency)),
                        modifier = Modifier.clickable { focusPrice = true },
                        titleIcon = {
                            Icon(when (type) {
                                AssetType.GOLD -> DesignIcons.Gem
                                AssetType.FX -> DesignIcons.Banknote
                                AssetType.CRYPTO -> DesignIcons.Coins
                                AssetType.STOCK -> DesignIcons.ChartLine
                                AssetType.CUSTOM -> DesignIcons.Wallet
                            }, null, tint = surfaceColors.onBalance)
                        }
                    )
                }
                item {
                    LaunchedEffect(focusPrice) {
                        if (focusPrice) {
                            priceFocus.requestFocus()
                            withFrameNanos { }
                            keyboard?.show()
                            focusPrice = false
                        }
                    }
                    RecordGroup {
                        RecordRow(stringResource(Res.string.label_type), onClick = {
                            closeKeyboard()
                            if (type == AssetType.CUSTOM || marketCode == null) {
                                showTypePicker = true
                            } else {
                                viewModel.onIntent(AssetIntent.MarketPickerOpened(type))
                                showMarketPicker = true
                            }
                        }) {
                            FintrackBodyMediumText(selectedMarketRate?.name ?: marketCode ?: type.label(),
                                fontWeight = FontWeight.SemiBold)
                        }
                        RecordInput(
                            label = stringResource(Res.string.label_quantity),
                            value = quantity,
                            placeholder = stringResource(Res.string.label_zero) + " " + quantityUnit,
                            keyboard = KeyboardType.Decimal,
                            transformation = PersianNumberTransformation(),
                            showKeyboardOnRowTap = true
                        ) { normalizeAssetNumber(it, fractional = true)?.let { value -> quantity = value } }
                        RecordInput(
                            label = stringResource(if (quantityUnit == stringResource(Res.string.asset_unit_gram))
                                Res.string.asset_price_per_gram else Res.string.label_unit_price),
                            value = purchasePrice,
                            placeholder = stringResource(Res.string.label_zero),
                            keyboard = KeyboardType.Number,
                            transformation = NumberCommaTransformation(),
                            focus = priceFocus,
                            showKeyboardOnRowTap = true
                        ) { normalizeAssetNumber(it, fractional = false)?.let { value -> purchasePrice = value } }
                        RecordRow(stringResource(if (isBuy) Res.string.asset_payment_source else Res.string.asset_receiving_source),
                            onClick = { closeKeyboard(); showSourcePicker = true }) {
                            FintrackBodyMediumText(selectedSource?.name ?: stringResource(Res.string.select_source))
                        }
                        RecordRow(stringResource(if (isBuy) Res.string.asset_trade_date_buy else Res.string.asset_trade_date_sell),
                            onClick = { closeKeyboard(); showDate.value = true }) {
                            FintrackBodyMediumText(purchaseDate?.let {
                                localizedDigits(formatCalendarDate(it, calendar).replace(" / ", " "))
                            } ?: stringResource(Res.string.label_optional))
                        }
                        if (!isEdit) {
                            RecordSwitch(stringResource(Res.string.label_register_as_transaction), registerTransaction) {
                                closeKeyboard()
                                registerTransaction = it
                                viewModel.onIntent(AssetIntent.AssetTransactionPromptAnswered(it))
                            }
                        }
                        if (marketCode == null || type == AssetType.CUSTOM) {
                            RecordInput(
                                label = stringResource(Res.string.label_asset_name), value = name,
                                placeholder = stringResource(Res.string.hint_asset_example_gold),
                                showKeyboardOnRowTap = true
                            ) { name = it }
                        }
                        if (registerTransaction) {
                            RecordRow(stringResource(Res.string.category),
                                onClick = { closeKeyboard(); showCategoryPicker = true }) {
                                FintrackBodyMediumText(selectedCategory?.name ?: stringResource(Res.string.select_category))
                            }
                        }
                    }
                }
                recordDetailsHeader(details)
                if (!details.expanded) return@LazyColumn
                item {
                    RecordGroup {
                        RecordRow(stringResource(Res.string.label_asset_type), onClick = {
                            closeKeyboard()
                            showTypePicker = true
                        }) { FintrackBodyMediumText(type.label()) }
                        if (type != AssetType.CUSTOM) {
                            RecordRow(stringResource(Res.string.asset_market), onClick = {
                                closeKeyboard()
                                viewModel.onIntent(AssetIntent.MarketPickerOpened(type))
                                showMarketPicker = true
                            }) { FintrackBodyMediumText(selectedMarketRate?.name ?: marketCode.orEmpty()) }
                            if (marketCode != null) {
                                RecordInput(
                                    label = stringResource(Res.string.label_asset_name), value = name,
                                    showKeyboardOnRowTap = true
                                ) { name = it }
                            }
                        }
                        RecordChoice(
                            label = stringResource(Res.string.asset_trade_side),
                            options = listOf(true to stringResource(Res.string.label_asset_purchase),
                                false to stringResource(Res.string.label_asset_sale)),
                            selected = isBuy,
                            onSelect = { isBuy = it }
                        )
                        RecordRow(stringResource(Res.string.label_quantity), onClick = {
                            closeKeyboard()
                            showQuantityCalc = true
                        }) { FintrackBodyMediumText(stringResource(Res.string.label_calculator)) }
                        RecordRow(stringResource(Res.string.label_unit_price), onClick = {
                            closeKeyboard()
                            showPriceCalc = true
                        }) { FintrackBodyMediumText(stringResource(Res.string.label_calculator)) }
                        RecordInput(
                            label = stringResource(Res.string.description_label),
                            value = description.orEmpty(),
                            placeholder = stringResource(Res.string.hint_optional_note),
                            multiline = true
                        ) { description = it }
                    }
                }
                if (!isEdit && registerTransaction) {
                    item {
                        val categories = if (isBuy) state.mostUsedExpenseCategories else state.mostUsedIncomeCategories
                        AssetFieldShortcuts(categories, selectedCategory, { it.name }) { selectedCategory = it }
                        AssetFieldShortcuts(state.mostUsedSources, selectedSource, { it.name }) { selectedSource = it }
                    }
                    // Persons
                    item {
                        SectionContainer(
                            title = stringResource(Res.string.label_related_persons),
                            sub = stringResource(Res.string.title_person_management),
                            onAddClick = { showPersonPicker = true },
                            addLabel = stringResource(Res.string.btn_add_person)
                        ) {
                            selectedPersons.forEach { person ->
                                RemovableChip(
                                    label = person.name, color = FintrackGreen,
                                    onRemove = {
                                        selectedPersons =
                                            selectedPersons.filter { it.id != person.id }
                                                .toSet()
                                    },
                                    icon = {
                                        Box(
                                            modifier = Modifier.size(18.dp).clip(CircleShape)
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
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.mostUsedPersons) { p ->
                                    val selected = selectedPersons.contains(p)
                                    Chip(
                                        active = selected,
                                        color = FintrackGreen,
                                        onClick = {
                                            selectedPersons =
                                                if (selected) selectedPersons - p else selectedPersons + p
                                        }
                                    ) {
                                        FintrackBodyMediumText(
                                            text = p.name,
                                            color = if (selected) FintrackGreen else surfaceColors.text
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tags
                    item {
                        SectionContainer(
                            title = stringResource(Res.string.tags),
                            sub = stringResource(Res.string.title_tag_management),
                            onAddClick = { showTagPicker = true },
                            addLabel = stringResource(Res.string.btn_add_tag)
                        ) {
                            val colors = FinTrackPickerColors.rainbow()
                            selectedTags.forEach { tag ->
                                val color = colors.firstOrNull { it.id == tag.colorId }?.color
                                    ?: FintrackBlue
                                RemovableChip(
                                    label = stringResource(
                                        Res.string.label_tag_prefix,
                                        tag.name
                                    ), color = color,
                                    onRemove = {
                                        selectedTags =
                                            selectedTags.filter { it.id != tag.id }.toSet()
                                    }
                                )
                            }
                        }
                        if (state.mostUsedTags.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.mostUsedTags) { t ->
                                    val selected = selectedTags.contains(t)
                                    Chip(
                                        active = selected,
                                        color = FintrackGreen,
                                        onClick = {
                                            selectedTags =
                                                if (selected) selectedTags - t else selectedTags + t
                                        }
                                    ) {
                                        FintrackBodyMediumText(
                                            text = t.name,
                                            color = if (selected) FintrackGreen else surfaceColors.text
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDate.value) {
        JalaliDatePickerBottomSheet(
            openSheet = showDate,
            initialDate = JalaliCalendar.fromTimestamp(purchaseDate ?: now),
            onConfirm = { purchaseDate = it.toTimestamp() }
        )
    }

    if (showQuantityCalc) {
        CalculatorBottomSheet(
            initialAmount = quantity,
            onConfirm = { normalizeAssetNumber(it, fractional = true)?.let { value -> quantity = value }; showQuantityCalc = false },
            onDismiss = { showQuantityCalc = false }
        )
    }

    if (showPriceCalc) {
        CalculatorBottomSheet(
            initialAmount = purchasePrice,
            onConfirm = { normalizeAssetNumber(it, fractional = false)?.let { value -> purchasePrice = value }; showPriceCalc = false },
            onDismiss = { showPriceCalc = false }
        )
    }

    if (showCategoryPicker) {
        CategoryPickerBottomSheet(
            transactionType = if (isBuy) TransactionType.EXPENSE else TransactionType.INCOME,
            onCategoryClick = { selectedCategory = it; showCategoryPicker = false },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showSourcePicker) {
        SourcePickerBottomSheet(
            onSourceClick = { selectedSource = it; showSourcePicker = false },
            onDismiss = { showSourcePicker = false }
        )
    }

    if (showPersonPicker) {
        PersonPickerBottomSheet(
            selectedPersons = selectedPersons,
            onSubmitClick = { selectedPersons = it ?: emptySet(); showPersonPicker = false },
            onDismiss = { showPersonPicker = false }
        )
    }

    if (showTagPicker) {
        TagPickerBottomSheet(
            selectedTags = selectedTags,
            onSubmitClick = { selectedTags = it ?: emptySet(); showTagPicker = false },
            onDismiss = { showTagPicker = false }
        )
    }

    if (showTypePicker) {
        AssetTypePickerBottomSheet(
            onSelect = { selectedType ->
                viewModel.onIntent(AssetIntent.AssetTypeSelected(selectedType))
                if (type != selectedType) {
                    type = selectedType
                    marketCode = null
                    name = ""
                    purchasePrice = ""
                }
                showTypePicker = false
                if (selectedType != AssetType.CUSTOM) {
                    viewModel.onIntent(AssetIntent.MarketPickerOpened(selectedType))
                    showMarketPicker = true
                }
            },
            onDismiss = { showTypePicker = false }
        )
    }

    if (showMarketPicker) {
        MarketRatePickerSheet(
            type = type,
            rates = state.marketRates,
            isLoading = state.isLoading,
            onDismiss = { showMarketPicker = false },
            onRefresh = { viewModel.onIntent(AssetIntent.SyncRates(com.kazemieh.common.analytics.RefreshTrigger.MANUAL)) },
            onSelect = {
                viewModel.onIntent(AssetIntent.MarketRateSelected(it))
                marketCode = it.code
                name = it.name
                purchasePrice = it.price.toString()
                showMarketPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketRatePickerSheet(
    type: AssetType,
    rates: List<AssetRate>,
    isLoading: Boolean,
    onSelect: (AssetRate) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val availableRates = rates.filter { it.type == type }
    val surfaceColors = LocalFintrackColors.current

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = surfaceColors.bg0,
        dragHandle = null
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            FintrackTitleLargeText(stringResource(Res.string.title_select_asset_market))
            Spacer(Modifier.height(8.dp))
            if (isLoading && availableRates.isEmpty()) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
            }
            if (availableRates.isEmpty()) {
                FintrackBodyMediumText(stringResource(Res.string.msg_market_rates_unavailable))
                TextButton(onClick = onRefresh) {
                    FintrackLabelMediumText(stringResource(Res.string.label_retry))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableRates, key = { it.code }) { rate ->
                        FintrackCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelect(rate) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssetSymbolBadge(marketCode = rate.code, type = rate.type, size = 30.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    FintrackBodyMediumText(rate.name, maxLines = 1)
                                    FintrackLabelMediumText(
                                        rate.code.uppercase(),
                                        color = surfaceColors.text3,
                                        maxLines = 1
                                    )
                                }
                                FintrackLabelMediumText(
                                    rate.price.toSignedPersianPrice(),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AssetSymbolBadge(
    marketCode: String?,
    type: AssetType,
    size: androidx.compose.ui.unit.Dp = 64.dp
) {
    val symbol = when (marketCode?.lowercase()) {
        "btc" -> "₿"
        "eth" -> "Ξ"
        "usdt" -> "₮"
        "trx" -> "TRX"
        "doge" -> "Ð"
        "xrp" -> "XRP"
        "ton" -> "TON"
        "sol" -> "SOL"
        "gold_18k", "gold_24k", "coin_emami" -> "Au"
        "silver_999", "silver_925" -> "Ag"
        "usd" -> "$"
        "eur" -> "€"
        "gbp" -> "£"
        else -> when (type) {
            AssetType.GOLD -> "Au"
            AssetType.FX -> "¤"
            AssetType.CRYPTO -> "₿"
            AssetType.STOCK -> "▥"
            AssetType.CUSTOM -> "•"
        }
    }
    Box(
        modifier = Modifier.size(size).clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        FintrackTitleMediumText(
            text = symbol,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AssetType.label(): String = stringResource(
    when (this) {
        AssetType.GOLD -> Res.string.asset_type_gold
        AssetType.FX -> Res.string.asset_type_fx
        AssetType.STOCK -> Res.string.asset_type_stock
        AssetType.CRYPTO -> Res.string.asset_type_crypto
        AssetType.CUSTOM -> Res.string.asset_type_custom
    }
)

@Composable
internal fun AssetType.quantityUnit(marketCode: String?): String = when {
    this == AssetType.GOLD && marketCode?.lowercase()?.startsWith("coin_") == true ->
        stringResource(Res.string.asset_unit_count)
    this == AssetType.GOLD -> stringResource(Res.string.asset_unit_gram)
    this == AssetType.STOCK -> stringResource(Res.string.asset_unit_share)
    else -> marketCode?.uppercase() ?: stringResource(Res.string.asset_unit_count)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetTypePickerBottomSheet(
    onSelect: (AssetType) -> Unit,
    onDismiss: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = surfaceColors.bg0,
        dragHandle = null
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            FintrackTitleLargeText(stringResource(Res.string.label_asset_type))
            Spacer(Modifier.height(16.dp))
            AssetType.entries.filter { it != AssetType.STOCK }.forEach { t ->
                FintrackCard(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    onClick = { onSelect(t) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FintrackTitleMediumText(text = t.label())
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun <T> AssetFieldShortcuts(values: List<T>, selected: T?, label: (T) -> String, onClick: (T) -> Unit) {
    if (values.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(values) { value ->
            Chip(active = value == selected, color = FintrackGreen, onClick = { onClick(value) }) {
                FintrackBodyMediumText(label(value))
            }
        }
    }
}

private fun normalizeAssetNumber(input: String, fractional: Boolean): String? {
    val normalized = buildString {
        for (char in input) {
            when {
                char.digitToIntOrNull() != null -> append(char.digitToInt().digitToChar())
                fractional && (char == '.' || char == '٫' || char == ',') -> append('.')
                else -> return null
            }
        }
    }
    return normalized.takeIf { it.length <= 12 && it.count { char -> char == '.' } <= 1 }
}
