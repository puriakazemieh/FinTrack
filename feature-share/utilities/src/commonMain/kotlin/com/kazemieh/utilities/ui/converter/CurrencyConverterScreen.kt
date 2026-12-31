package com.kazemieh.utilities.ui.converter

import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.toEnglishDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackDisplayLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.NumberCommaTransformation
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.ListAddButton
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CurrencyConverterScreen(
    initialMarketCode: String? = null,
    viewModel: CurrencyConverterViewModel = koinViewModel(),
    onBackClick: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var initialized by androidx.compose.runtime.saveable.rememberSaveable(initialMarketCode) {
        mutableStateOf(false)
    }
    androidx.compose.runtime.LaunchedEffect(initialMarketCode, state.availableRates) {
        if (!initialized && initialMarketCode != null) {
            state.availableRates.firstOrNull { it.code == initialMarketCode }?.let {
                viewModel.onIntent(CurrencyConverterIntent.SelectFromRate(it))
                initialized = true
            }
        }
    }
    val space = LocalSpacing.current
    val surfaceColors = LocalFintrackColors.current

    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }

    FintrackScreen(
        title = stringResource(Res.string.title_currency_converter),
        trailingContent = {
            IconButton(enabled = !state.isLoading, onClick = { viewModel.onIntent(CurrencyConverterIntent.RefreshRates) }) {
                Icon(DesignIcons.RotateCcw, stringResource(Res.string.label_retry))
            }
        },
        onBack = onBackClick
    ) {
        if (state.isLoading && state.availableRates.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                ) {
                    // Live market rates come from an online source; when only the built-in Toman
                    // fallback is present, conversions aren't meaningful, so we say so and offer retry
                    // instead of showing a misleading 1:1 rate.
                    if (!state.isLoading && state.availableRates.size <= 1) {
                        FintrackCard(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = space.pageInset, vertical = space.large),
                            onClick = { viewModel.onIntent(CurrencyConverterIntent.RefreshRates) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(space.medium),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FintrackBodyMediumText(
                                    text = stringResource(Res.string.msg_rates_unavailable),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(space.small))
                                FintrackLabelMediumText(
                                    text = stringResource(Res.string.label_retry),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val from = state.fromRate
                    val to = state.toRate
                    val ink = surfaceColors.onBalance
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = space.pageInset, vertical = 8.dp)
                            .background(surfaceColors.balanceSurface, MaterialTheme.shapes.large)
                            .padding(space.pageInset)
                    ) {
                        FintrackBodyMediumText(from?.name.orEmpty(), color = ink,
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.onIntent(CurrencyConverterIntent.OpenPicker("from"))
                                showFromPicker = true
                            }.padding(vertical = 10.dp))
                        val amount = stringResource(Res.string.amount)
                        BasicTextField(
                            value = state.amount,
                            onValueChange = { raw ->
                                val digits = raw.toEnglishDigits().filter { it in '0'..'9' }
                                if (digits.isEmpty() || digits.toLongOrNull() != null) {
                                    viewModel.onIntent(CurrencyConverterIntent.InputAmount(
                                        digits.trimStart('0').ifEmpty { if (digits.isEmpty()) "" else "0" }
                                    ))
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = NumberCommaTransformation(),
                            singleLine = true,
                            cursorBrush = SolidColor(ink),
                            textStyle = MaterialTheme.typography.headlineLarge.copy(color = ink, fontWeight = FontWeight.Bold),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = amount }
                        )
                        IconButton(
                            onClick = { viewModel.onIntent(CurrencyConverterIntent.SwapRates) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Default.SwapVert, stringResource(Res.string.action_swap_currencies),
                                tint = surfaceColors.onBalance)
                        }
                        Column(Modifier.fillMaxWidth().clickable {
                            viewModel.onIntent(CurrencyConverterIntent.OpenPicker("to"))
                            showToPicker = true
                        }) {
                            FintrackBodyMediumText(to?.name.orEmpty(), color = ink)
                            FintrackDisplayLargeText(localizedDigits(state.result.toLong().toPersianPrice()), color = ink)
                        }
                    }
                    if (from != null && to != null && to.price > 0 && from.code != to.code) {
                        val rate = from.price.toDouble() / to.price
                        val displayRate = if (rate == rate.toLong().toDouble()) rate.toLong().toString() else rate.toString()
                        FintrackCard(Modifier.fillMaxWidth().padding(horizontal = space.pageInset, vertical = 8.dp),
                            tone = CardTone.Strong, padding = 16.dp) {
                            FintrackBodyMediumText(
                                stringResource(Res.string.currency_converter_rate_equation,
                                    from.code.uppercase(), localizedDigits(displayRate), to.name),
                                color = surfaceColors.accent
                            )
                        }
                    }
                    if (state.favoritePairs.isNotEmpty()) {
                        FintrackTitleMediumText(stringResource(Res.string.pair_title),
                            modifier = Modifier.padding(space.pageInset), fontWeight = FontWeight.Bold)
                        FintrackCard(Modifier.fillMaxWidth().padding(horizontal = space.pageInset), padding = 0.dp) {
                            Column {
                                state.favoritePairs.forEach { pair ->
                                    Row(Modifier.fillMaxWidth().clickable {
                                        viewModel.onIntent(CurrencyConverterIntent.SelectFavoritePair(pair))
                                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(DesignIcons.Star, null, tint = surfaceColors.accent)
                                        FintrackBodyMediumText(
                                            stringResource(Res.string.currency_converter_pair_names, pair.fromName, pair.toName),
                                            modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold
                                        )
                                        Icon(DesignIcons.ChevronRight, null, tint = surfaceColors.text2)
                                    }
                                }
                            }
                        }
                    }
                }
                if (state.fromRate != null && state.toRate != null && state.fromRate?.code != state.toRate?.code) {
                    val favorite = state.favoritePairs.any {
                        it.fromCode == state.fromRate?.code && it.toCode == state.toRate?.code
                    }
                    ListAddButton(
                        label = stringResource(if (favorite) Res.string.pair_remove else Res.string.pair_add),
                        onClick = { viewModel.onIntent(CurrencyConverterIntent.ToggleFavorite) }
                    )
                }
            }
        }
    }

    if (showFromPicker) {
        CurrencyPickerSheet(
            rates = state.availableRates,
            onSelect = {
                viewModel.onIntent(CurrencyConverterIntent.SelectFromRate(it))
                showFromPicker = false
            },
            onDismiss = { showFromPicker = false }
        )
    }

    if (showToPicker) {
        CurrencyPickerSheet(
            rates = state.availableRates,
            onSelect = {
                viewModel.onIntent(CurrencyConverterIntent.SelectToRate(it))
                showToPicker = false
            },
            onDismiss = { showToPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyPickerSheet(
    rates: List<AssetRate>,
    onSelect: (AssetRate) -> Unit,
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
        Column(modifier = Modifier.padding(16.dp)) {
            FintrackTitleMediumText(
                text = stringResource(Res.string.label_select_currency),
                modifier = Modifier.padding(bottom = 16.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rates) { rate ->
                    FintrackCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelect(rate) }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FintrackTitleMediumText(text = rate.name)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FintrackLabelMediumText(text = getFlag(rate.code) + " ")
                                FintrackLabelMediumText(text = rate.code.uppercase())
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

private fun getFlag(code: String): String {
    return when (code.lowercase()) {
        "usd" -> "🇺🇸"
        "eur" -> "🇪🇺"
        "gbp" -> "🇬🇧"
        "irt", "irr" -> "🇮🇷"
        "btc" -> "₿"
        "eth" -> "Ξ"
        "gold_18k" -> "🟡"
        else -> "💰"
    }
}


