package com.kazemieh.search.ui

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.compose.material3.TextButton
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.component.surface.TransactionSummary
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.SearchBar
import com.kazemieh.transaction.ui.add.AddTransactionBottomSheet
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SearchScreen(
    viewModel: SearchViewModel = koinViewModel(),
    onBack: () -> Unit,
    onNavigateToCategory: (Category) -> Unit = {},
    onNavigateToSource: (Source) -> Unit = {},
    onNavigateToPerson: (Person) -> Unit = {},
    onNavigateToTag: (Tag) -> Unit = {},
    onNavigateToTransactionType: (com.kazemieh.common.model.TransactionType) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current

    LaunchedEffect(Unit) {
        viewModel.onIntent(SearchIntent.ClearQuery(""))
        viewModel.effect.collect { effect ->
            when (effect) {
                is SearchEffect.GoBack -> onBack()
                is SearchEffect.NavigateToTransaction -> {
                    viewModel.onIntent(SearchIntent.ShowTransactionBottomSheet(effect.transaction))
                }
                is SearchEffect.NavigateToCategory -> onNavigateToCategory(effect.category)
                is SearchEffect.NavigateToSource -> onNavigateToSource(effect.source)
                is SearchEffect.NavigateToPerson -> onNavigateToPerson(effect.person)
                is SearchEffect.NavigateToTag -> onNavigateToTag(effect.tag)
                is SearchEffect.NavigateToTransactionType -> onNavigateToTransactionType(effect.type)
            }
        }
    }

    val clear = { viewModel.onIntent(SearchIntent.ClearQuery()) }
    FintrackScreen(
        title = stringResource(if (state.noMatches) Res.string.search_no_results_title else Res.string.label_search),
        onBack = onBack,
        trailingContent = {
            if (state.query.isNotEmpty()) {
                IconButton(onClick = clear) {
                    Icon(DesignIcons.X, stringResource(Res.string.action_clear))
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SearchBar(
                query = state.query,
                onQueryChange = { viewModel.onIntent(SearchIntent.UpdateQuery(it)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = space.pageInset)
            )
            if (state.query.isNotBlank()) {
                Tabs(
                    tabs = listOf(
                        stringResource(Res.string.all),
                        stringResource(Res.string.transaction).trim(),
                        stringResource(Res.string.review_expense_category),
                        stringResource(Res.string.review_expense_tag)
                    ),
                    active = state.scope.ordinal,
                    onChange = { viewModel.onIntent(SearchIntent.SelectScope(SearchScope.entries[it])) },
                    modifier = Modifier.padding(horizontal = space.pageInset, vertical = 14.dp)
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                if (state.query.isBlank()) {
                    SearchEmptyState(
                        recentSearches = state.recentSearches,
                        quickFilters = state.quickFilters,
                        mostUsedCategories = state.mostUsedCategories,
                        mostUsedSources = state.mostUsedSources,
                        mostUsedPersons = state.mostUsedPersons,
                        mostUsedTags = state.mostUsedTags,
                        onRecentClick = { viewModel.onIntent(SearchIntent.SelectRecentSearch(it)) },
                        onDeleteRecent = { viewModel.onIntent(SearchIntent.DeleteRecentSearch(it)) },
                        onQuickFilterClick = { viewModel.onIntent(SearchIntent.SelectQuickFilter(it)) },
                        onCategoryClick = onNavigateToCategory,
                        onSourceClick = onNavigateToSource,
                        onPersonClick = onNavigateToPerson,
                        onTagClick = onNavigateToTag
                    )
                } else {
                    SearchResultList(
                        state = state,
                        onClear = clear,
                        onShowTransactions = { viewModel.onIntent(SearchIntent.SelectScope(SearchScope.TRANSACTIONS)) },
                        onTransactionClick = { tx ->
                            viewModel.onIntent(
                                SearchIntent.SelectRecentSearch(
                                    tx.transaction.description ?: ""
                                )
                            )
                            viewModel.onIntent(SearchIntent.ShowTransactionBottomSheet(tx))
                        },
                        onCategoryClick = { cat ->
                            viewModel.onIntent(SearchIntent.SelectRecentSearch(cat.name))
                            onNavigateToCategory(cat)
                        },
                        onSourceClick = { src ->
                            viewModel.onIntent(SearchIntent.SelectRecentSearch(src.name))
                            onNavigateToSource(src)
                        },
                        onPersonClick = { p ->
                            viewModel.onIntent(SearchIntent.SelectRecentSearch(p.name))
                            onNavigateToPerson(p)
                        },
                        onTagClick = { t ->
                            viewModel.onIntent(SearchIntent.SelectRecentSearch(t.name))
                            onNavigateToTag(t)
                        }
                    )
                }

                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
        }

        if (state.showAddTransaction) {
            AddTransactionBottomSheet(
                transactionWithRelations = state.transactionWithRelations,
                onDismiss = { viewModel.onIntent(SearchIntent.ShowTransactionBottomSheet()) },
                transactionAdded = { viewModel.onIntent(SearchIntent.ShowTransactionBottomSheet()) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchEmptyState(
    recentSearches: List<String>,
    quickFilters: List<QuickFilter>,
    mostUsedCategories: List<Category>,
    mostUsedSources: List<Source>,
    mostUsedPersons: List<Person>,
    mostUsedTags: List<Tag>,
    onRecentClick: (String) -> Unit,
    onDeleteRecent: (String) -> Unit,
    onQuickFilterClick: (QuickFilter) -> Unit,
    onCategoryClick: (Category) -> Unit,
    onSourceClick: (Source) -> Unit,
    onPersonClick: (Person) -> Unit,
    onTagClick: (Tag) -> Unit
) {
    val space = LocalSpacing.current
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = space.pageInset)) {
        if (recentSearches.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(space.large))
                FintrackTitleMediumText(text = stringResource(Res.string.title_recent_searches), fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(space.medium))
            }
            items(recentSearches) { search ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRecentClick(search) }
                        .padding(vertical = space.small),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            DesignIcons.History,
                            contentDescription = null,
                            tint = LocalFintrackColors.current.text2,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(space.small))
                        FintrackBodyMediumText(text = search)
                    }
                    IconButton(onClick = { onDeleteRecent(search) }) {
                        Icon(
                            DesignIcons.X,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(space.large))
            FintrackTitleMediumText(text = stringResource(Res.string.title_quick_filters), fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(space.medium))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(space.small),
                verticalArrangement = Arrangement.spacedBy(space.small)
            ) {
                quickFilters.forEach { filter ->
                    val label = when (filter) {
                        QuickFilter.INCOME -> stringResource(Res.string.incoming)
                        QuickFilter.EXPENSE -> stringResource(Res.string.outcoming)
                        QuickFilter.TRANSFER -> stringResource(Res.string.transfer)
                        QuickFilter.RECENT_TRANSACTIONS -> stringResource(Res.string.recent_transactions)
                    }
                    Chip(onClick = { onQuickFilterClick(filter) }) {
                        FintrackLabelMediumText(text = label)
                    }
                }

                mostUsedCategories.forEach { category ->
                    Chip(onClick = { onCategoryClick(category) }) {
                        FintrackLabelMediumText(text = category.name)
                    }
                }

                mostUsedSources.forEach { source ->
                    Chip(onClick = { onSourceClick(source) }) {
                        FintrackLabelMediumText(text = source.name)
                    }
                }

                mostUsedPersons.forEach { person ->
                    Chip(onClick = { onPersonClick(person) }) {
                        FintrackLabelMediumText(text = person.name)
                    }
                }

                mostUsedTags.forEach { tag ->
                    Chip(onClick = { onTagClick(tag) }) {
                        FintrackLabelMediumText(text = tag.name)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(space.large)) }
    }
}

@Composable
private fun SearchResultList(
    state: SearchState,
    onClear: () -> Unit,
    onShowTransactions: () -> Unit,
    onTransactionClick: (TransactionWithRelations) -> Unit,
    onCategoryClick: (Category) -> Unit,
    onSourceClick: (Source) -> Unit,
    onPersonClick: (Person) -> Unit,
    onTagClick: (Tag) -> Unit
) {
    val colors = LocalFintrackColors.current
    val all = state.scope == SearchScope.ALL
    val categories = if (all || state.scope == SearchScope.CATEGORIES) state.categories else emptyList()
    val transactions = if (all || state.scope == SearchScope.TRANSACTIONS) state.transactions else emptyList()
    val tags = if (all || state.scope == SearchScope.TAGS) state.tags else emptyList()
    val sources = if (all) state.sources else emptyList()
    val persons = if (all) state.persons else emptyList()
    val inset = LocalSpacing.current.pageInset
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = inset, end = inset, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.noMatches) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(DesignIcons.SearchX, null, Modifier.size(42.dp), tint = colors.accent)
                    FintrackTitleMediumText(stringResource(Res.string.search_no_match), fontWeight = FontWeight.Bold)
                    FintrackBodyMediumText(stringResource(Res.string.search_retry_hint), color = colors.text2)
                    TextButton(onClick = onClear,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).heightIn(min = 54.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )) {
                        FintrackLabelMediumText(stringResource(Res.string.search_clear_filters), color = colors.accent)
                    }
                }
            }
        }
        results(Res.string.entity_categories, DesignIcons.Shapes, categories, state.query, { it.name }, onCategoryClick)
        if (transactions.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FintrackTitleMediumText(stringResource(Res.string.search_matching_transactions),
                        Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    if (all) {
                        TextButton(onClick = onShowTransactions) {
                            FintrackLabelMediumText(stringResource(Res.string.view_all), color = colors.accent)
                        }
                    }
                }
            }
            item {
                RecordGroup {
                    transactions.forEach { tx ->
                        TransactionSummary(tx, Modifier.clickable { onTransactionClick(tx) })
                    }
                }
            }
        }
        results(Res.string.financial_sources, DesignIcons.Wallet, sources, state.query, { it.name }, onSourceClick)
        results(Res.string.persons, DesignIcons.Users, persons, state.query, { it.name }, onPersonClick)
        results(Res.string.tags, DesignIcons.Tag, tags, state.query, { it.name }, onTagClick)
    }
}

private fun <T> LazyListScope.results(
    label: org.jetbrains.compose.resources.StringResource,
    icon: ImageVector,
    rows: List<T>,
    query: String,
    name: (T) -> String,
    onClick: (T) -> Unit
) {
    if (rows.isEmpty()) return
    item { FintrackTitleMediumText(stringResource(label), fontWeight = FontWeight.Bold) }
    items(rows) { row ->
        val colors = LocalFintrackColors.current
        RecordGroup {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 62.dp).clickable { onClick(row) },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(17.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, Modifier.size(21.dp), tint = colors.accent)
                }
                FintrackBodyMediumText(highlightText(name(row), query), Modifier.weight(1f), fontSize = 15.sp)
                Icon(DesignIcons.ChevronRight, null, Modifier.size(18.dp), tint = colors.text2)
            }
        }
    }
}

@Composable
private fun highlightText(text: String, query: String): AnnotatedString = buildAnnotatedString {
    var start = 0
    while (start < text.length) {
        val index = if (query.isEmpty()) -1 else text.indexOf(query, start, ignoreCase = true)
        if (index < 0) {
            append(text.substring(start))
            break
        }
        append(text.substring(start, index))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)) {
            append(text.substring(index, index + query.length))
        }
        start = index + query.length
    }
}
