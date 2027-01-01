package com.kazemieh.composeApp.navigation.navigationBar

import com.kazemieh.installment.ui.add.LoanCalculatorScreen
import com.kazemieh.utilities.ui.calendar.FinancialCalendarScreen
import com.kazemieh.notes.ui.NotesListScreen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import androidx.navigation.toRoute
import androidx.navigation.navDeepLink
import com.kazemieh.asset.ui.add.AddAssetScreen
import com.kazemieh.asset.ui.list.AssetsListScreen
import com.kazemieh.budget.ui.list.BudgetScreen
import com.kazemieh.category.ui.list.CategoriesScreen
import com.kazemieh.check.ui.list.CheckListScreen
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.composeApp.navigation.Screen
import com.kazemieh.dashboard.DashboardScreen
import com.kazemieh.debt.ui.list.DebtsScreen
import com.kazemieh.financialsource.ui.list.SourcesScreen
import com.kazemieh.fixed_expense.ui.list.FixedExpenseListScreen
import com.kazemieh.goals.presentation.GoalScreen
import com.kazemieh.gamification.ui.AchievementsScreen
import com.kazemieh.ai_insights.ui.AIAdvisorScreen
import com.kazemieh.installment.ui.list.InstallmentsScreen
import com.kazemieh.notes.ui.edit.NoteEditScreen
import com.kazemieh.notifications.ui.NotificationSettingsScreen
import com.kazemieh.person.ui.detail.PersonDetailScreen
import com.kazemieh.person.ui.list.PersonsScreen
import com.kazemieh.settings.CurrencySettingsScreen
import com.kazemieh.settings.ManageToolsScreen
import com.kazemieh.settings.ProfileEditScreen
import com.kazemieh.settings.SettingsScreen
import com.kazemieh.settings.SettingsPage
import com.kazemieh.settings.ThemeSettingsScreen
import com.kazemieh.search.ui.SearchScreen
import com.kazemieh.shopping.ui.ShoppingListScreen
import com.kazemieh.tag.ui.list.TagsScreen
import com.kazemieh.tools.ToolsScreen
import com.kazemieh.transaction.ui.detail.TransactionReceiptFlow
import com.kazemieh.transactions.TransactionsScreen
import com.kazemieh.transactions.ExpenseReportScreen
import com.kazemieh.domain.usecase.DueKind
import com.kazemieh.utilities.ui.planning.GroupSplitScreen
import com.kazemieh.utilities.ui.planning.BalanceForecastScreen
import com.kazemieh.utilities.ui.converter.CurrencyConverterScreen
import com.kazemieh.utilities.ui.events.EventsScreen
import com.kazemieh.utilities.ui.faq.FAQScreen
import com.kazemieh.utilities.ui.fx.FxRatesScreen
import com.kazemieh.utilities.ui.news.ArticleReaderScreen
import com.kazemieh.utilities.ui.news.NewsListScreen
import com.kazemieh.utilities.ui.support.SupportScreen

fun NavGraphBuilder.bottomBarNavGraph(
    navController: NavHostController,
    onCustomizeBar: () -> Unit,
    bottomTabCount: Int
) {
    val navigateToTransactions: (Any?) -> Unit = { data ->
        navController.popBackStack()
        val route = when (data) {
            is Category -> Screen.Transactions(categoryId = data.id)
            is Source -> Screen.Transactions(sourceId = data.id)
            is Tag -> Screen.Transactions(tagId = data.id)
            is Person -> Screen.Transactions(personId = data.id)
            is TransactionType -> Screen.Transactions(transactionType = data.name)
            is String -> Screen.Transactions(query = data)
            is Boolean -> Screen.Transactions(resetFilters = data)
            else -> Screen.Transactions()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
        }
    }

    navigation<Screen.BottomBarGraph>(startDestination = Screen.Dashboard()) {

        composable<Screen.Dashboard>(
            deepLinks = listOf(
                // Query params carry route defaults, so a URI omitting smsDraftId still matches.
                navDeepLink { uriPattern = "fintrack://dashboard?showAddTransaction={showAddTransaction}&smsDraftId={smsDraftId}" }
            )
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.Dashboard>()
            DashboardScreen(
                onOpenSource = { navController.navigate(Screen.SourceDetail(it)) },
                customizeHome = args.customizeHome,
                showAddTransaction = args.showAddTransaction,
                smsDraftId = args.smsDraftId,
                initialTransactionAmount = args.initialTransactionAmount,
                initialTransactionDescription = args.initialTransactionDescription,
                initialTransactionType = args.initialTransactionType,
                onNavigateToTransactions = { filter ->
                    if (filter == true) {
                        navController.navigate(Screen.Transactions(history = true, resetFilters = true))
                    } else {
                        navigateToTransactions(filter)
                    }
                },
                onNavigateToBudget = { navController.navigate(Screen.Budget) },
                onNavigateToGoal = { navController.navigate(Screen.Goal) },
                onNavigateToCheck = { navController.navigate(Screen.Check) },
                onNavigateToFixedExpense = { navController.navigate(Screen.FixedExpense) },
                onNavigateToInstallment = { navController.navigate(Screen.Installment) },
                onNavigateToAIAdvisor = { navController.navigate(Screen.AIAdvisor) },
                onNavigateToAssets = { navController.navigate(Screen.Assets) },
                onNavigateToAchievements = { navController.navigate(Screen.Achievements) },
                onNavigateToShopping = { navController.navigate(Screen.Shopping) },
                onNavigateToNotes = { navController.navigate(Screen.Notes) },
                onNavigateToProfileEdit = { navController.navigate(Screen.EditProfile) },
                onNavigateToNotifications = { navController.navigate(Screen.NotificationSettings) }
            )
        }

        composable<Screen.Transactions> { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.Transactions>()
            TransactionsScreen(
                exportSheet = { filter, dismiss ->
                    com.kazemieh.backup_export.ui.ExportSheet(filter = filter, onClose = dismiss)
                },
                resetFilters = args.resetFilters,
                query = args.query,
                onBackFromHistory = if (args.history) ({ navController.popBackStack() }) else null,
                categoryId = args.categoryId,
                sourceId = args.sourceId,
                tagId = args.tagId,
                personId = args.personId,
                transactionType = args.transactionType
                    ?.let { typeName -> runCatching { TransactionType.valueOf(typeName) }.getOrNull() },
                onNavigateToSearch = { navController.navigate(Screen.Search) },
                onOpenExpenseReport = { navController.navigate(Screen.ExpenseReport) }
            )
        }

        composable<Screen.ExpenseReport> {
            ExpenseReportScreen(
                onBack = { navController.popBackStack() },
                exportSheet = { filter, dismiss ->
                    com.kazemieh.backup_export.ui.ExportSheet(filter = filter, onClose = dismiss)
                }
            )
        }

        composable<Screen.Tools> { backStackEntry ->
            ToolsScreen(
                onNavigateToManageTools = { navController.navigate(Screen.ManageTools) },
                onNavigateToBudget = { navController.navigate(Screen.Budget) },
                onNavigateToGoal = { navController.navigate(Screen.Goal) },
                onNavigateToInstallment = { navController.navigate(Screen.Installment) },
                onNavigateToPerson = { navController.navigate(Screen.Person) },
                onNavigateToDebt = { navController.navigate(Screen.Debt) },
                onNavigateToCheck = { navController.navigate(Screen.Check) },
                onNavigateToFixedExpense = { navController.navigate(Screen.FixedExpense) },
                onNavigateToAssets = { navController.navigate(Screen.Assets) },
                onNavigateToAchievements = { navController.navigate(Screen.Achievements) },
                onNavigateToShopping = { navController.navigate(Screen.Shopping) },
                onNavigateToNotes = { navController.navigate(Screen.Notes) },
                onNavigateToSource = { navController.navigate(Screen.Sources) },
                onNavigateToCategory = { navController.navigate(Screen.Categories) },
                onNavigateToTag = { navController.navigate(Screen.Tags) },
                onNavigateToAIAdvisor = { navController.navigate(Screen.AIAdvisor) },
                onNavigateToFxRates = { navController.navigate(Screen.FxRates) },
                onOpenSplit = { navController.navigate(Screen.GroupSplit) },
                onOpenForecast = { navController.navigate(Screen.BalanceForecast()) },
                onNavigateToCurrencyConverter = { navController.navigate(Screen.CurrencyConverter()) },
                onNavigateToNews = { navController.navigate(Screen.News) },
                onNavigateToFAQ = { navController.navigate(Screen.FAQ) },
                onNavigateToSupport = { navController.navigate(Screen.Support) },
                onNavigateToLoanCalculator = { navController.navigate(Screen.LoanCalculator) },
                onNavigateToFinancialCalendar = { navController.navigate(Screen.FinancialCalendar) },
                onNavigateToEvents = { navController.navigate(Screen.Events) }
            )
        }

        composable<Screen.FxRates> {
            FxRatesScreen(
                onConvert = { rate -> navController.navigate(Screen.CurrencyConverter(rate?.code)) },
                onBackClick = { navController.popBackStack() },
                onAddAssetClick = { rate ->
                    navController.navigate(Screen.AddAsset(marketCode = rate.code))
                }
            )
        }

        composable<Screen.CurrencyConverter> { backStackEntry ->
            CurrencyConverterScreen(
                initialMarketCode = backStackEntry.toRoute<Screen.CurrencyConverter>().marketCode,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.GroupSplit> {
            GroupSplitScreen { navController.popBackStack() }
        }

        composable<Screen.BalanceForecast>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://forecast?showAlert={showAlert}" })
        ) { entry ->
            BalanceForecastScreen(showAlert = entry.toRoute<Screen.BalanceForecast>().showAlert, onDue = { event ->
                when (event.kind) {
                    DueKind.CHECK -> navController.navigate(Screen.CheckEdit(event.recordId))
                    DueKind.DEBT -> navController.navigate(Screen.DebtEdit(event.recordId))
                    DueKind.FIXED -> navController.navigate(Screen.FixedExpenseEdit(event.recordId))
                    DueKind.INSTALLMENT -> navController.navigate(Screen.InstallmentEdit(event.recordId))
                }
            }, permissionLauncher = { trigger, result ->
                com.kazemieh.notifications.ui.NotificationPermissionLauncher(trigger, result)
            }) { navController.popBackStack() }
        }

        composable<Screen.News> {
            NewsListScreen(
                onArticleClick = { id -> navController.navigate(Screen.ArticleReader(id)) },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.ArticleReader> { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.ArticleReader>()
            ArticleReaderScreen(
                articleId = args.articleId,
                onOpenGoals = { navController.navigate(Screen.Goal) },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.FAQ> {
            FAQScreen(
                onSupportClick = {
                    if (!navController.popBackStack<Screen.Support>(inclusive = false)) {
                        navController.navigate(Screen.Support)
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.Support> {
            SupportScreen(
                onFaqClick = {
                    if (!navController.popBackStack<Screen.FAQ>(inclusive = false)) {
                        navController.navigate(Screen.FAQ)
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.LoanCalculator> {
            LoanCalculatorScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.FinancialCalendar> {
            FinancialCalendarScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.Events> {
            EventsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.AIAdvisor> {
            AIAdvisorScreen(
                onOpenBudget = { navController.navigate(Screen.BudgetDetail(it, showEditor = false)) },
                onBack = { navController.popBackStack() },
                onAddTransaction = {
                    navController.navigate(Screen.Dashboard(showAddTransaction = true)) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<Screen.Achievements> {
            AchievementsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Sources> {
            SourcesScreen(
                onBack = { navController.popBackStack() },
                onNavigateToTransactions = { source ->
                    navigateToTransactions(source)
                },
                onNavigateToDetail = { source ->
                    source.id?.let { navController.navigate(Screen.SourceDetail(it)) }
                }
            )
        }

        composable<Screen.Categories> {
            CategoriesScreen(
                onBack = { navController.popBackStack() },
                onNavigateToTransactions = { category ->
                    navigateToTransactions(category)
                },
                onNavigateToDetail = { category ->
                    category.id?.let { navController.navigate(Screen.CategoryDetail(it)) }
                }
            )
        }

        composable<Screen.Tags> {
            TagsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToTransactions = { tag ->
                    navigateToTransactions(tag)
                },
                onNavigateToDetail = { tag ->
                    tag.id?.let { navController.navigate(Screen.TagDetail(it)) }
                }
            )
        }

        composable<Screen.TagDetail> { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.TagDetail>()
            var selectedTx by remember { mutableStateOf<TransactionWithRelations?>(null) }
            com.kazemieh.tag.ui.detail.TagDetailScreen(
                onViewAllTransactions = { navigateToTransactions(it) },
                transactionSheet = { record, dismiss ->
                    com.kazemieh.transaction.ui.add.AddTransactionBottomSheet(
                        initialTag = record,
                        onDismiss = dismiss,
                        transactionAdded = dismiss
                    )
                },
                tagId = args.tagId,
                onBack = { navController.popBackStack() },
                onNavigateToNoteEdit = { noteId ->
                    navController.navigate(Screen.NoteEdit(noteId))
                },
                onTransactionClick = { selectedTx = it },
                onShoppingClick = { navController.navigate(Screen.ShoppingEdit(it)) },
                onDebtClick = { navController.navigate(Screen.DebtEdit(it)) },
                onInstallmentClick = { navController.navigate(Screen.InstallmentEdit(it)) },
                onCheckClick = { navController.navigate(Screen.CheckEdit(it)) },
                onFixedExpenseClick = { navController.navigate(Screen.FixedExpenseEdit(it)) },
                onBudgetClick = { navController.navigate(Screen.BudgetDetail(it)) }
            )
            TransactionReceiptFlow(selectedTx, onDismiss = { selectedTx = null })
        }

        composable<Screen.CategoryDetail> { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.CategoryDetail>()
            var selectedTx by remember { mutableStateOf<TransactionWithRelations?>(null) }
            com.kazemieh.category.ui.detail.CategoryDetailScreen(
                onViewAllTransactions = { navigateToTransactions(it) },
                transactionSheet = { record, dismiss ->
                    com.kazemieh.transaction.ui.add.AddTransactionBottomSheet(
                        initialCategory = record,
                        initialType = record.type,
                        onDismiss = dismiss,
                        transactionAdded = dismiss
                    )
                },
                categoryId = args.categoryId,
                onBack = { navController.popBackStack() },
                onTransactionClick = { selectedTx = it },
                onDebtClick = { navController.navigate(Screen.DebtEdit(it)) },
                onInstallmentClick = { navController.navigate(Screen.InstallmentEdit(it)) },
                onCheckClick = { navController.navigate(Screen.CheckEdit(it)) },
                onFixedExpenseClick = { navController.navigate(Screen.FixedExpenseEdit(it)) },
                onShoppingClick = { navController.navigate(Screen.ShoppingEdit(it)) },
                onBudgetClick = { navController.navigate(Screen.BudgetDetail(it)) }
            )
            TransactionReceiptFlow(selectedTx, onDismiss = { selectedTx = null })
        }

        composable<Screen.SourceDetail> { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.SourceDetail>()
            var selectedTx by remember { mutableStateOf<TransactionWithRelations?>(null) }
            com.kazemieh.financialsource.ui.detail.SourceDetailScreen(
                onViewAllTransactions = { navigateToTransactions(it) },
                transactionSheet = { record, dismiss ->
                    com.kazemieh.transaction.ui.add.AddTransactionBottomSheet(
                        initialSource = record,
                        onDismiss = dismiss,
                        transactionAdded = dismiss
                    )
                },
                sourceId = args.sourceId,
                onBack = { navController.popBackStack() },
                onTransactionClick = { selectedTx = it },
                onDebtClick = { navController.navigate(Screen.DebtEdit(it)) },
                onInstallmentClick = { navController.navigate(Screen.InstallmentEdit(it)) },
                onCheckClick = { navController.navigate(Screen.CheckEdit(it)) },
                onFixedExpenseClick = { navController.navigate(Screen.FixedExpenseEdit(it)) },
                onBudgetClick = { navController.navigate(Screen.BudgetDetail(it)) }
            )
            TransactionReceiptFlow(selectedTx, onDismiss = { selectedTx = null })
        }

        composable<Screen.Budget>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://budget" })
        ) {
            var selectedTx by remember { mutableStateOf<TransactionWithRelations?>(null) }
            BudgetScreen(
                onBack = { navController.popBackStack() },
                onTransactionClick = { selectedTx = it },
                onNavigateToTransactions = { category ->
                    navigateToTransactions(category)
                }
            )
            TransactionReceiptFlow(selectedTx, onDismiss = { selectedTx = null })
        }

        composable<Screen.BudgetDetail>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://budget/detail?budgetId={budgetId}" })
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.BudgetDetail>()
            var selectedTx by remember { mutableStateOf<TransactionWithRelations?>(null) }
            BudgetScreen(
                onBack = { navController.popBackStack() },
                onTransactionClick = { selectedTx = it },
                onNavigateToTransactions = { category ->
                    navigateToTransactions(category)
                },
                initialBudgetId = args.budgetId,
                showInitialBudgetEditor = args.showEditor
            )
            TransactionReceiptFlow(selectedTx, onDismiss = { selectedTx = null })
        }

        composable<Screen.Goal> {
            GoalScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Installment>(
            deepLinks = listOf(
                navDeepLink { uriPattern = "fintrack://installment" }
            )
        ) {
            InstallmentsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.InstallmentEdit>(
            deepLinks = listOf(
                navDeepLink { uriPattern = "fintrack://installment/detail?installmentId={installmentId}" }
            )
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.InstallmentEdit>()
            InstallmentsScreen(
                onBack = { navController.popBackStack() },
                initialInstallmentId = args.installmentId
            )
        }

        composable<Screen.Person> {
            PersonsScreen(
                onNavigateToDetail = { person ->
                    navController.navigate(Screen.PersonDetail(person.id ?: 0L))
                },
                onBack = { navController.popBackStack() },
                onNavigateToTransactions = { person ->
                    navigateToTransactions(person)
                }
            )
        }

        composable<Screen.PersonDetail> { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.PersonDetail>()
            var selectedTx by remember { mutableStateOf<TransactionWithRelations?>(null) }
            PersonDetailScreen(
                onViewAllTransactions = { navigateToTransactions(it) },
                transactionSheet = { record, dismiss ->
                    com.kazemieh.transaction.ui.add.AddTransactionBottomSheet(
                        initialPerson = record,
                        onDismiss = dismiss,
                        transactionAdded = dismiss
                    )
                },
                personId = args.personId,
                onBack = { navController.popBackStack() },
                addDebtSheet = { personId, debtId, onDismiss ->
                    com.kazemieh.debt.ui.add.AddDebtBottomSheet(
                        onDismiss = onDismiss,
                        personId = personId,
                        debtId = debtId
                    )
                },
                onTransactionClick = { selectedTx = it },
                onInstallmentClick = { navController.navigate(Screen.InstallmentEdit(it)) },
                onCheckClick = { navController.navigate(Screen.CheckEdit(it)) },
                onFixedExpenseClick = { navController.navigate(Screen.FixedExpenseEdit(it)) },
                onBudgetClick = { navController.navigate(Screen.BudgetDetail(it)) }
            )
            TransactionReceiptFlow(selectedTx, onDismiss = { selectedTx = null })
        }

        composable<Screen.Debt>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://debt" })
        ) {
            DebtsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToPersonDetail = { personId ->
                    navController.navigate(Screen.PersonDetail(personId))
                }
            )
        }

        composable<Screen.DebtEdit>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://debt/detail?debtId={debtId}" })
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.DebtEdit>()
            DebtsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToPersonDetail = { personId ->
                    navController.navigate(Screen.PersonDetail(personId))
                },
                initialDebtId = args.debtId
            )
        }

        composable<Screen.Check>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://check" })
        ) {
            CheckListScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.CheckEdit>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://check/detail?checkId={checkId}" })
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.CheckEdit>()
            CheckListScreen(
                onBack = { navController.popBackStack() },
                initialCheckId = args.checkId
            )
        }

        composable<Screen.FixedExpense>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://fixed-expense" })
        ) {
            FixedExpenseListScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.FixedExpenseEdit>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://fixed-expense/detail?expenseId={expenseId}" })
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.FixedExpenseEdit>()
            FixedExpenseListScreen(
                onBack = { navController.popBackStack() },
                initialExpenseId = args.expenseId
            )
        }

        composable<Screen.Assets> {
            AssetsListScreen(
                onAddAsset = { id: Long? -> navController.navigate(Screen.AddAsset(id)) },
                onBack = { navController.popBackStack() },
                onNavigateToTransactions = { query: String ->
                    navigateToTransactions(query)
                }
            )
        }

        composable<Screen.AddAsset> { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.AddAsset>()
            AddAssetScreen(
                assetId = args.assetId,
                initialMarketCode = args.marketCode,
                onBack = { navController.popBackStack() },
                onRegisterTransaction = { asset, description, transactionType ->
                    // Remove the completed editor before opening the prefilled transaction form.
                    navController.popBackStack()
                    navController.navigate(
                        Screen.Dashboard(
                            showAddTransaction = true,
                            initialTransactionAmount = asset.totalPurchaseValue,
                            initialTransactionDescription = description,
                            initialTransactionType = transactionType.name
                        )
                    )
                }
            )
        }

        composable<Screen.Shopping>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://shopping" })
        ) {
            ShoppingListScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.ShoppingEdit>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://shopping/detail?shoppingId={shoppingId}" })
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.ShoppingEdit>()
            ShoppingListScreen(
                onBack = { navController.popBackStack() },
                initialShoppingId = args.shoppingId
            )
        }

        composable<Screen.Notes>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://notes" })
        ) {
            NotesListScreen(
                onAddNote = { navController.navigate(Screen.NoteEdit(0L)) },
                onEditNote = { id: Long -> navController.navigate(Screen.NoteEdit(id)) },
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.NoteEdit>(
            deepLinks = listOf(navDeepLink { uriPattern = "fintrack://note?noteId={noteId}" })
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.NoteEdit>()
            NoteEditScreen(
                noteId = args.noteId,
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Profile> {
            SettingsDestination(SettingsPage.MAIN, navController, onCustomizeBar, bottomTabCount)
        }

        composable<Screen.SettingsMore> {
            SettingsDestination(SettingsPage.MORE, navController, onCustomizeBar, bottomTabCount)
        }

        composable<Screen.SettingsPrivacy> {
            SettingsDestination(SettingsPage.PRIVACY, navController, onCustomizeBar, bottomTabCount)
        }

        composable<Screen.EditProfile> { backStackEntry ->
            ProfileEditScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.NotificationSettings> {
            NotificationSettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.ManageTools> {
            ManageToolsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.ThemeSettings> { backStackEntry ->
            ThemeSettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.CurrencySettings> { backStackEntry ->
            CurrencySettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Search> {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onNavigateToCategory = { cat -> cat.id?.let { navController.navigate(Screen.CategoryDetail(it)) } },
                onNavigateToSource = { src -> src.id?.let { navController.navigate(Screen.SourceDetail(it)) } },
                onNavigateToPerson = { person -> person.id?.let { navController.navigate(Screen.PersonDetail(it)) } },
                onNavigateToTag = { tag -> tag.id?.let { navController.navigate(Screen.TagDetail(it)) } },
                onNavigateToTransactionType = { type -> navigateToTransactions(type) }
            )
        }

    }
}

@Composable
private fun SettingsDestination(
    page: SettingsPage,
    navController: NavHostController,
    onCustomizeBar: () -> Unit,
    bottomTabCount: Int
) {
    SettingsScreen(
        page = page,
        bottomTabCount = bottomTabCount,
        onBack = { navController.popBackStack() },
        onOpenMore = { navController.navigate(Screen.SettingsMore) },
        onOpenPrivacy = { navController.navigate(Screen.SettingsPrivacy) },
        onCustomizeHome = { navController.navigate(Screen.Dashboard(customizeHome = true)) },
        onCustomizeBar = onCustomizeBar,
        onNavigateToThemeSettings = { navController.navigate(Screen.ThemeSettings) },
        onNavigateToCurrencySettings = { navController.navigate(Screen.CurrencySettings) },
        onNavigateToProfileEdit = { navController.navigate(Screen.EditProfile) },
        onNavigateToNotifications = { navController.navigate(Screen.NotificationSettings) },
        onNavigateToFAQ = { navController.navigate(Screen.FAQ) },
        onNavigateToSupport = { navController.navigate(Screen.Support) },
        onNavigateToBackupRestore = { navController.navigate(Screen.BackupRestore) },
        onNavigateToManageTools = { navController.navigate(Screen.ManageTools) }
    )
}
