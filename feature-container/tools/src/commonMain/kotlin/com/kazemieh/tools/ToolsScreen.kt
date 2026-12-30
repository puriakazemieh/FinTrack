package com.kazemieh.tools

import com.kazemieh.designsystem.component.localizedInteger
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import com.kazemieh.designsystem.component.surface.FintrackCard
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.ToolFeature
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.SearchBar
import com.kazemieh.designsystem.component.surface.ToolEntry
import com.kazemieh.designsystem.component.surface.ToolTone
import com.kazemieh.designsystem.component.surface.ToolGroupSection
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.preferences.FinTrackPreferences
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private data class ToolGroup(
    val title: String,
    val tone: ToolTone = ToolTone.Default,
    val items: List<ToolEntry>
)

@Composable
fun ToolsScreen(
    onNavigateToBudget: () -> Unit,
    onNavigateToGoal: () -> Unit,
    onNavigateToInstallment: () -> Unit,
    onNavigateToPerson: () -> Unit,
    onNavigateToDebt: () -> Unit,
    onNavigateToCheck: () -> Unit,
    onNavigateToFixedExpense: () -> Unit,
    onNavigateToAssets: () -> Unit,
    onNavigateToShopping: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onNavigateToSource: () -> Unit,
    onNavigateToCategory: () -> Unit,
    onNavigateToTag: () -> Unit,
    onNavigateToAIAdvisor: () -> Unit,
    onNavigateToAchievements: () -> Unit,
    onNavigateToFxRates: () -> Unit,
    onNavigateToCurrencyConverter: () -> Unit,
    onNavigateToNews: () -> Unit,
    onNavigateToFAQ: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onNavigateToEvents: () -> Unit,
    onNavigateToManageTools: () -> Unit
) {
    val space = LocalSpacing.current
    val surfaceColors = LocalFintrackColors.current

    val preferenceUseCases = koinInject<PreferenceUseCases>()
    val analytics = koinInject<com.kazemieh.common.analytics.AnalyticsService>()
    androidx.compose.runtime.LaunchedEffect(Unit) {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureOpened("tools_hub"))
    }
    
    val disabledToolsCsv by preferenceUseCases
        .getStringFlow(FinTrackPreferences.PREF_DISABLED_TOOLS, "")
        .collectAsStateWithLifecycle("")
    val disabledTools = remember(disabledToolsCsv) { ToolFeature.parseDisabled(disabledToolsCsv) }
    fun ToolEntry.visibleIf(feature: ToolFeature): ToolEntry? = if (feature in disabledTools) null else this

    // Individual tools, defined once and referenced from both their category and
    // the curated "frequently used" section.
    val sources = ToolEntry(stringResource(Res.string.financial_sources), Icons.Default.Wallet, onNavigateToSource)
    val categories = ToolEntry(
        stringResource(Res.string.tool_short_category), Icons.Default.Category, onNavigateToCategory,
        searchLabel = stringResource(Res.string.category)
    )
    val tags = ToolEntry(stringResource(Res.string.tags), Icons.Default.Tag, onNavigateToTag)
    val persons = ToolEntry(stringResource(Res.string.persons), Icons.Default.Person, onNavigateToPerson)
    val budgets = ToolEntry(stringResource(Res.string.label_budgets), Icons.Default.PieChart, onNavigateToBudget)
    val goals = ToolEntry(
        stringResource(Res.string.tool_short_title_savings_goals), Icons.Default.TrackChanges, onNavigateToGoal,
        searchLabel = stringResource(Res.string.title_savings_goals)
    )
    val fixedExpense = ToolEntry(
        stringResource(Res.string.tool_short_title_fixed_expense_management), Icons.Default.Autorenew, onNavigateToFixedExpense,
        searchLabel = stringResource(Res.string.title_fixed_expense_management)
    )
    val shopping = ToolEntry(stringResource(Res.string.shopping_list), Icons.Default.ShoppingCart, onNavigateToShopping)
    val notes = ToolEntry(stringResource(Res.string.notes), Icons.AutoMirrored.Filled.Note, onNavigateToNotes)

    val installment = ToolEntry(stringResource(Res.string.navigation_installment), Icons.AutoMirrored.Filled.ReceiptLong, onNavigateToInstallment)
    val debt = ToolEntry(stringResource(Res.string.navigation_debts), Icons.Default.Handshake, onNavigateToDebt)
    val check = ToolEntry(
        stringResource(Res.string.tool_short_title_check_management), Icons.Default.Description, onNavigateToCheck,
        searchLabel = stringResource(Res.string.title_check_management)
    )

    val assets = ToolEntry(stringResource(Res.string.title_assets_management), Icons.Default.AccountBalance, onNavigateToAssets)
    val fxRates = ToolEntry(
        stringResource(Res.string.tool_short_title_fx_rates), Icons.Default.Language, onNavigateToFxRates,
        searchLabel = stringResource(Res.string.title_fx_rates)
    )
    val converter = ToolEntry(
        stringResource(Res.string.tool_short_title_currency_converter), Icons.Default.Transform, onNavigateToCurrencyConverter,
        searchLabel = stringResource(Res.string.title_currency_converter)
    )
    val news = ToolEntry(
        stringResource(Res.string.tool_short_title_news), Icons.Default.Newspaper, onNavigateToNews,
        searchLabel = stringResource(Res.string.title_news)
    )

    val aiAdvisor = ToolEntry(
        stringResource(Res.string.tool_short_ai_advisor_title), Icons.Default.AutoAwesome, onNavigateToAIAdvisor,
        searchLabel = stringResource(Res.string.ai_advisor_title)
    )
    val achievements = ToolEntry(stringResource(Res.string.achievements_title), Icons.Default.EmojiEvents, onNavigateToAchievements)
    val events = ToolEntry(
        stringResource(Res.string.tool_short_title_events), Icons.Default.Event, onNavigateToEvents,
        searchLabel = stringResource(Res.string.title_events)
    )

    val faq = ToolEntry(
        stringResource(Res.string.tool_short_title_faq), Icons.Default.Quiz, onNavigateToFAQ,
        searchLabel = stringResource(Res.string.title_faq)
    )
    val support = ToolEntry(stringResource(Res.string.title_support), Icons.Default.SupportAgent, onNavigateToSupport)

    val favorites = ToolGroup(
        title = stringResource(Res.string.tools_group_favorites),
        items = listOfNotNull(
            budgets.visibleIf(ToolFeature.BUDGETS),
            goals.visibleIf(ToolFeature.GOALS),
            sources.visibleIf(ToolFeature.SOURCES),
            aiAdvisor.visibleIf(ToolFeature.AI_ADVISOR),
            converter.visibleIf(ToolFeature.CONVERTER),
            shopping.visibleIf(ToolFeature.SHOPPING)
        )
    )
    val groups = listOf(
        ToolGroup(
            title = stringResource(Res.string.tools_group_money),
            items = listOfNotNull(
                sources.visibleIf(ToolFeature.SOURCES),
                categories.visibleIf(ToolFeature.CATEGORIES),
                tags.visibleIf(ToolFeature.TAGS),
                persons.visibleIf(ToolFeature.PERSONS),
                budgets.visibleIf(ToolFeature.BUDGETS),
                goals.visibleIf(ToolFeature.GOALS),
                fixedExpense.visibleIf(ToolFeature.FIXED_EXPENSE),
                shopping.visibleIf(ToolFeature.SHOPPING),
                notes.visibleIf(ToolFeature.NOTES),
                news.visibleIf(ToolFeature.NEWS)
            )
        ),
        ToolGroup(
            title = stringResource(Res.string.tools_group_debt),
            tone = ToolTone.Debt,
            items = listOfNotNull(
                installment.visibleIf(ToolFeature.INSTALLMENT),
                debt.visibleIf(ToolFeature.DEBT),
                check.visibleIf(ToolFeature.CHECK)
            )
        ),
        ToolGroup(
            title = stringResource(Res.string.tools_group_assets),
            tone = ToolTone.Assets,
            items = listOfNotNull(
                assets.visibleIf(ToolFeature.ASSETS),
                fxRates.visibleIf(ToolFeature.FX_RATES),
                converter.visibleIf(ToolFeature.CONVERTER)
            )
        ),
        ToolGroup(
            title = stringResource(Res.string.tools_group_insights),
            tone = ToolTone.Insights,
            items = listOfNotNull(
                aiAdvisor.visibleIf(ToolFeature.AI_ADVISOR),
                achievements.visibleIf(ToolFeature.ACHIEVEMENTS),
                events.visibleIf(ToolFeature.EVENTS)
            )
        ),
        ToolGroup(
            title = stringResource(Res.string.tools_group_support),
            items = listOfNotNull(
                faq.visibleIf(ToolFeature.FAQ),
                support.visibleIf(ToolFeature.SUPPORT)
            )
        )
    )

    var recent by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var query by rememberSaveable { mutableStateOf("") }

    FintrackScreen(
        title = stringResource(Res.string.navigation_tools),
        trailingContent = {
            IconButton(onClick = onNavigateToManageTools) {
                Icon(Icons.Default.Tune, stringResource(Res.string.manage_tools_title), tint = surfaceColors.accent)
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = space.pageInset)
        ) {
            SearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = stringResource(Res.string.tools_search_placeholder),
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
            )

            if (query.isBlank()) {
                ToolGroupSection(
                    title = favorites.title,
                    items = favorites.items,
                    action = {
                        TextButton(onClick = onNavigateToManageTools) {
                            FintrackBodyMediumText(
                                text = stringResource(Res.string.manage_tools_title),
                                color = surfaceColors.accent
                            )
                        }
                    }
                )
                groups.forEach { group ->
                    ToolGroupSection(
                        title = group.title,
                        tone = group.tone,
                        items = group.items
                    )
                }
            } else {
                ToolSearchResults(
                    query = query,
                    entries = groups.flatMap { it.items },
                    recent = recent,
                    favorites = favorites.items,
                    onSearch = { query = it },
                    onClear = { recent = emptyList() },
                    onOpen = { term ->
                        recent = (listOf(term) + recent).distinct().take(5)
                    }
                )
            }

            Box(modifier = Modifier.padding(bottom = 100.dp))
        }
    }
}

@Composable
fun ToolSearchResults(
    query: String,
    entries: List<ToolEntry>,
    recent: List<String>,
    onSearch: (String) -> Unit,
    onClear: () -> Unit,
    onOpen: (String) -> Unit,
    favorites: List<ToolEntry> = emptyList()
) {
    val colors = LocalFintrackColors.current
    val term = query.trim()
    val results = entries.distinctBy { it.label }
        .filter { it.label.contains(term, ignoreCase = true) || it.searchLabel.contains(term, ignoreCase = true) }
        .map { entry ->
            entry.copy(onClick = {
                onOpen(term)
                entry.onClick()
            })
        }
    Column(Modifier.fillMaxWidth()) {
        if (results.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                FintrackBodyMediumText(stringResource(Res.string.tools_no_results), color = colors.text3)
            }
        } else {
            ToolGroupSection(
                title = stringResource(Res.string.tools_results),
                items = results,
                action = {
                    FintrackBodyMediumText(localizedInteger(results.size), color = colors.accent)
                }
            )
        }
        if (recent.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FintrackBodyMediumText(stringResource(Res.string.title_recent_searches))
                TextButton(onClick = onClear) {
                    FintrackBodyMediumText(stringResource(Res.string.btn_clear_all), color = colors.accent)
                }
            }
            FintrackCard(Modifier.fillMaxWidth(), padding = 10.dp) {
                Column {
                    recent.forEach { previous ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 54.dp)
                                .clickable { onSearch(previous) }.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.History, null, tint = colors.accent)
                            FintrackBodyMediumText(previous, Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.text2)
                        }
                    }
                }
            }
        }
        if (favorites.isNotEmpty()) {
            ToolGroupSection(title = stringResource(Res.string.tools_group_favorites), items = favorites)
        }
    }
}
