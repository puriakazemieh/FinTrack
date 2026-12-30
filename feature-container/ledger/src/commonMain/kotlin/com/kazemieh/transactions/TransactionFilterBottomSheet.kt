package com.kazemieh.transactions

import androidx.compose.material3.rememberModalBottomSheetState
import com.kazemieh.designsystem.component.surface.DesignEffects
import fintrack.core.designsystem.generated.resources.entity_view_transactions
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import fintrack.core.designsystem.generated.resources.label_transactions_plural
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.category.ui.list.CategoryFilterSelectionContent
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.model.ToolFeature
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackRangeSlider
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.financialsource.ui.list.SourceFilterSelectionContent
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.all
import fintrack.core.designsystem.generated.resources.amount
import fintrack.core.designsystem.generated.resources.btn_clear_all
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.custom_range
import fintrack.core.designsystem.generated.resources.date
import fintrack.core.designsystem.generated.resources.financial_sources
import fintrack.core.designsystem.generated.resources.label_custom_range_selected
import fintrack.core.designsystem.generated.resources.label_this_year
import fintrack.core.designsystem.generated.resources.label_type
import fintrack.core.designsystem.generated.resources.msg_filters_combined
import fintrack.core.designsystem.generated.resources.persons
import fintrack.core.designsystem.generated.resources.report
import fintrack.core.designsystem.generated.resources.tags
import fintrack.core.designsystem.generated.resources.this_month
import fintrack.core.designsystem.generated.resources.this_week
import fintrack.core.designsystem.generated.resources.today
import fintrack.core.designsystem.generated.resources.type_expense
import fintrack.core.designsystem.generated.resources.type_income
import fintrack.core.designsystem.generated.resources.type_transfer
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFilterBottomSheet(
    state: TransactionsState,
    onIntent: (TransactionsIntent) -> Unit,
    onDismiss: () -> Unit,
) {
    val scrollState = rememberScrollState()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val height by animateFloatAsState(if (expanded) 1f else 0.70f)
    if (!expanded && scrollState.value > 0) {
        LaunchedEffect(Unit) { expanded = true }
    }
    SheetFrame(
        title = stringResource(Res.string.label_transactions_plural),
        sub = stringResource(Res.string.msg_filters_combined),
        onDismiss = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        scrimColor = DesignEffects.filterScrim,
        // Leave the transaction summary visible above the filter panel.
        modifier = Modifier.fillMaxHeight(height).semantics {
            if (!expanded) {
                expand {
                    expanded = true
                    true
                }
            }
        },
        isFullScreen = true,
        primaryButtonText = stringResource(Res.string.entity_view_transactions),
        onPrimaryClick = onDismiss,
        trailingContent = {
            TextButton(onClick = { onIntent(TransactionsIntent.ResetFilters) }) {
                FintrackLabelMediumText(
                    text = stringResource(Res.string.btn_clear_all),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.large)
        ) {
            // Period Section
            FilterSection(title = stringResource(Res.string.date)) {
                val periods = listOf(
                    DateFilterType.TODAY to stringResource(Res.string.today),
                    DateFilterType.THIS_WEEK to stringResource(Res.string.this_week),
                    DateFilterType.THIS_MONTH to stringResource(Res.string.this_month),
                    DateFilterType.THIS_YEAR to stringResource(Res.string.label_this_year)
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    periods.forEach { (type, label) ->
                        val active = state.dateFilterType == type
                        Chip(
                            active = active,
                            filledSelection = true,
                            onClick = { onIntent(TransactionsIntent.OnDateRange(type)) }
                        ) {
                            FintrackLabelMediumText(
                                text = label,
                                color = if (active) LocalFintrackColors.current.onAction else LocalFintrackColors.current.text
                            )
                        }
                    }
                    Chip(
                        active = state.dateFilterType == DateFilterType.CUSTOM_RANGE,
                        filledSelection = true,
                        onClick = { onIntent(TransactionsIntent.OnToggleCustomDateSheet) }
                    ) {
                        FintrackLabelMediumText(
                            text = stringResource(Res.string.custom_range),
                            color = if (state.dateFilterType == DateFilterType.CUSTOM_RANGE) LocalFintrackColors.current.onAction else LocalFintrackColors.current.text
                        )
                    }
                    if (state.textPeriodRange.asString()
                            .isNotEmpty() || state.dateFilterType == DateFilterType.CUSTOM_RANGE
                    ) {
                        val label = if (state.dateFilterType == DateFilterType.CUSTOM_RANGE) {
                            stringResource(
                                Res.string.label_custom_range_selected,
                                state.textDate.asString()
                            )
                        } else {
                            state.textPeriodRange.asString()
                        }
                        FintrackLabelSmallText(
                            text = label,
                            modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            color = LocalFintrackColors.current.text,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Transaction Type Section
            FilterSection(title = stringResource(Res.string.label_type)) {
                val types = listOf(
                    TransactionType.ALL to stringResource(Res.string.all),
                    TransactionType.EXPENSE to stringResource(Res.string.type_expense),
                    TransactionType.INCOME to stringResource(Res.string.type_income),
                    TransactionType.TRANSFER to stringResource(Res.string.type_transfer)
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    types.forEach { (type, label) ->
                        val active = state.selectedTransactionType == type
                        Chip(
                            active = active,
                            filledSelection = true,
                            onClick = { onIntent(TransactionsIntent.OnTransactionTypeSelected(type)) }
                        ) {
                            FintrackLabelMediumText(
                                text = label,
                                color = if (active) LocalFintrackColors.current.onAction else LocalFintrackColors.current.text
                            )
                        }
                    }
                }
            }

            FilterSection(title = stringResource(Res.string.amount)) {
                // Amount Range Section
                FintrackRangeSlider(
                    value = state.selectedMinAmount..state.selectedMaxAmount,
                    onValueChange = { range ->
                        onIntent(
                            TransactionsIntent.OnAmountRangeChanged(
                                range.start,
                                range.endInclusive
                            )
                        )
                    },
                    valueRange = state.minAmountLimit..state.maxAmountLimit
                )
            }
            // Sources Section
            if (ToolFeature.SOURCES !in state.disabledTools) {
                FilterSection(title = stringResource(Res.string.financial_sources)) {
                    SourceFilterSelectionContent(
                        selectedSources = state.selectedSources,
                        isAllSelected = state.isAllSourceSelected,
                        onSelectionChanged = { sources, isAll ->
                            onIntent(TransactionsIntent.OnSourcesSelected(sources, isAll))
                        }
                    )
                }
            }
            // Categories Section
            if (ToolFeature.CATEGORIES !in state.disabledTools) {
                FilterSection(title = stringResource(Res.string.category)) {
                    CategoryFilterSelectionContent(
                        selectedCategories = state.selectedCategories,
                        selectedTransactionType = state.selectedTransactionType,
                        isAllSelected = state.isAllCategorySelected,
                        onSelectionChanged = { categories, isAll ->
                            onIntent(TransactionsIntent.OnCategoriesSelected(categories, isAll))
                        }
                    )
                }
            }

            // Persons Section
            if (ToolFeature.PERSONS !in state.disabledTools) {
                FilterSection(title = stringResource(Res.string.persons)) {
                    PersonFilterSelectionContent(
                        selectedPersons = state.selectedPerson,
                        isAllSelected = state.isAllPersonSelected,
                        onSelectionChanged = { persons, isAll ->
                            onIntent(TransactionsIntent.OnPersonSelected(persons, isAll))
                        }
                    )
                }
            }
            // Tags Section
            if (ToolFeature.TAGS !in state.disabledTools) {
                FilterSection(title = stringResource(Res.string.tags)) {
                    TagFilterSelectionContent(
                        selectedTags = state.selectedTag,
                        isAllSelected = state.isAllTAgSelected,
                        onSelectionChanged = { tags, isAll ->
                            onIntent(TransactionsIntent.OnTagSelected(tags, isAll))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit
) {
    FintrackCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.rowGap)
        ) {
            FintrackTitleLargeText(text = title, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
