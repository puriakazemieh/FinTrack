package com.kazemieh.utilities.ui.converter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackDisplayLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.ListAddButton
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.SearchBar
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.utilities.ui.fx.MarketRateBadge
import com.kazemieh.utilities.ui.fx.normalizedMarketText
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.round

@Composable
fun CurrencyConverterScreen(
    initialMarketCode: String? = null,
    viewModel: CurrencyConverterViewModel = koinViewModel(),
    onBackClick: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var initialized by rememberSaveable(initialMarketCode) { mutableStateOf(false) }
    LaunchedEffect(initialMarketCode, state.availableRates) {
        if (!initialized && initialMarketCode != null) {
            state.availableRates.firstOrNull { it.code.equals(initialMarketCode, ignoreCase = true) }?.let {
                viewModel.onIntent(CurrencyConverterIntent.SelectFromRate(it))
                initialized = true
            }
        }
    }
    val inset = LocalSpacing.current.pageInset
    val colors = LocalFintrackColors.current
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var picker by rememberSaveable { mutableStateOf<ConverterSide?>(null) }
    val from = state.fromRate
    val to = state.toRate
    val ready = from != null && to != null && from.price > 0 && to.price > 0 && state.availableRates.size > 1

    FintrackScreen(
        title = stringResource(Res.string.title_currency_converter),
        trailingContent = {
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreHoriz, stringResource(Res.string.converter_options))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { FintrackBodyMediumText(stringResource(Res.string.action_refresh)) },
                        enabled = !state.isLoading,
                        onClick = { showMenu = false; viewModel.onIntent(CurrencyConverterIntent.RefreshRates) }
                    )
                }
            }
        },
        onBack = onBackClick
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = inset, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!ready) item {
                        FintrackCard(Modifier.fillMaxWidth()) {
                            if (state.isLoading) CircularProgressIndicator()
                            else FintrackBodyMediumText(stringResource(Res.string.msg_rates_unavailable))
                        }
                    }
                    item {
                        ConversionCard(state, ready,
                            onAmount = { viewModel.onIntent(CurrencyConverterIntent.InputAmount(it)) },
                            onSwap = { viewModel.onIntent(CurrencyConverterIntent.SwapRates) },
                            onPick = { side ->
                                viewModel.onIntent(CurrencyConverterIntent.OpenPicker(side.name.lowercase()))
                                picker = side
                            })
                    }
                    if (ready && from != null && to != null && from.code != to.code) item {
                        val timestamp = when {
                            from.code == "irt" -> to.lastUpdate
                            to.code == "irt" -> from.lastUpdate
                            else -> minOf(from.lastUpdate, to.lastUpdate)
                        }
                        val rate = localizedDigits(conversionNumber(from.price.toDouble() / to.price))
                        val clock = localizedDigits(DateUtils.formatTime(timestamp.toEpochMilliseconds()))
                        Box(Modifier.fillMaxWidth().background(colors.accentSoft, RoundedCornerShape(24.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)) {
                            FintrackLabelMediumText(
                                stringResource(Res.string.converter_rate_with_time, from.name, rate, to.name, clock),
                                color = colors.accentDeep, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (state.favoritePairs.isNotEmpty()) {
                        item { FintrackTitleSmallText(stringResource(Res.string.pair_title), fontWeight = FontWeight.Bold) }
                        item {
                            RecordGroup {
                                state.favoritePairs.forEach { pair ->
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                            .clickable { viewModel.onIntent(CurrencyConverterIntent.SelectFavoritePair(pair)) },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(Modifier.size(38.dp).background(colors.accentSoft, RoundedCornerShape(14.dp)),
                                            contentAlignment = Alignment.Center) {
                                            Icon(DesignIcons.Star, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                        }
                                        FintrackBodyMediumText(
                                            stringResource(Res.string.currency_converter_pair_names, pair.fromName, pair.toName),
                                            modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(DesignIcons.ChevronRight, null, tint = colors.text2, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                if (ready && from?.code != to?.code) {
                    val favorite = state.favoritePairs.any { it.fromCode == from?.code && it.toCode == to?.code }
                    ListAddButton(
                        label = stringResource(if (favorite) Res.string.pair_remove else Res.string.pair_add),
                        onClick = { viewModel.onIntent(CurrencyConverterIntent.ToggleFavorite) }
                    )
                }
            }
        }
    }

    picker?.let { side ->
        CurrencyPickerSheet(
            rates = state.availableRates,
            onSelect = {
                viewModel.onIntent(if (side == ConverterSide.From) CurrencyConverterIntent.SelectFromRate(it)
                    else CurrencyConverterIntent.SelectToRate(it))
                picker = null
            },
            onDismiss = { picker = null }
        )
    }
}

private enum class ConverterSide { From, To }

@Composable
private fun ConversionCard(
    state: CurrencyConverterState, ready: Boolean,
    onAmount: (String) -> Unit, onSwap: () -> Unit, onPick: (ConverterSide) -> Unit
) {
    val colors = LocalFintrackColors.current
    val digits = localizedDigits("0123456789")
    val amountLabel = stringResource(Res.string.amount)
    val choose = stringResource(Res.string.label_select_currency)
    Column(
        Modifier.fillMaxWidth().background(colors.balanceSurface, RoundedCornerShape(22.dp)).padding(20.dp)
    ) {
        FintrackBodyMediumText(
            stringResource(Res.string.converter_from_rate, state.fromRate?.name ?: choose),
            color = colors.onBalance, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).clickable { onPick(ConverterSide.From) }
        )
        BasicTextField(
            value = state.amount,
            onValueChange = { raw -> normalizeConversionInput(raw)?.let(onAmount) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            visualTransformation = VisualTransformation { input ->
                TransformedText(AnnotatedString(input.text.map { char ->
                    char.digitToIntOrNull()?.let { digits[it] } ?: if (char == '.' && digits[0] != '0') '٫' else char
                }.joinToString("")), OffsetMapping.Identity)
            },
            singleLine = true,
            cursorBrush = SolidColor(colors.onBalance),
            textStyle = MaterialTheme.typography.headlineLarge.copy(color = colors.onBalance, fontWeight = FontWeight.Bold),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = amountLabel },
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                    if (state.amount.isEmpty()) FintrackDisplayLargeText(localizedDigits("0"), color = colors.onBalance)
                    field()
                }
            }
        )
        IconButton(onClick = onSwap, enabled = ready, modifier = Modifier.align(Alignment.End)) {
            Icon(Icons.Default.SwapVert, stringResource(Res.string.action_swap_currencies), tint = colors.highlight)
        }
        Column(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable { onPick(ConverterSide.To) },
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FintrackBodyMediumText(stringResource(Res.string.converter_to_rate, state.toRate?.name ?: choose),
                color = colors.onBalance, fontWeight = FontWeight.SemiBold)
            FintrackDisplayLargeText(if (ready) localizedDigits(conversionNumber(state.result)) else "—",
                color = colors.onBalance)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyPickerSheet(rates: List<AssetRate>, onSelect: (AssetRate) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val term = query.normalizedMarketText().trim()
    val results = rates.filter { it.name.normalizedMarketText().contains(term) || it.code.normalizedMarketText().contains(term) }
    SheetFrame(
        title = stringResource(Res.string.label_select_currency),
        onDismiss = onDismiss,
        modifier = Modifier.fillMaxHeight(0.76f).navigationBarsPadding(),
        isFullScreen = true,
        closeAtEnd = true
    ) {
        SearchBar(query, { query = it }, placeholder = stringResource(Res.string.market_rates_search))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(results, key = { it.code }) { rate ->
                RecordGroup {
                    RecordRow(rate.name, onClick = { onSelect(rate) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FintrackLabelMediumText(rate.code.uppercase())
                            MarketRateBadge(rate)
                        }
                    }
                }
            }
            if (results.isEmpty()) item { FintrackBodyMediumText(stringResource(Res.string.msg_no_rate_results)) }
        }
    }
}

private fun normalizeConversionInput(raw: String): String? {
    if (raw.length > 19) return null
    val number = buildString {
        for (char in raw) {
            when {
                char.digitToIntOrNull() != null -> append(char.digitToInt().digitToChar())
                char == '.' || char == '٫' || char == ',' -> append('.')
                else -> return null
            }
        }
    }
    if (number.count { it == '.' } > 1) return null
    val integer = number.substringBefore('.')
    val fraction = number.substringAfter('.', "")
    if (integer.length > 12 || fraction.length > 8) return null
    val whole = integer.trimStart('0').ifEmpty { if (number.isEmpty()) "" else "0" }
    return if ('.' in number) "$whole.$fraction" else whole
}

private fun conversionNumber(value: Double): String {
    if (!value.isFinite()) return "—"
    if (value >= Long.MAX_VALUE.toDouble() || value < 0) return value.toString()
    val whole = value.toLong()
    val fraction = round((value - whole) * 100_000_000).toLong()
    if (fraction == 100_000_000L) return (whole + 1).toPersianPrice()
    val decimal = fraction.toString().padStart(8, '0').trimEnd('0')
    return if (decimal.isEmpty()) whole.toPersianPrice() else whole.toPersianPrice() + "." + decimal
}
