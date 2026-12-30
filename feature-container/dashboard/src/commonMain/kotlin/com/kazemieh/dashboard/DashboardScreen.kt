@file:Suppress("COMPOSE_APPLIER_CALL_MISMATCH")

package com.kazemieh.dashboard

import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import fintrack.core.designsystem.generated.resources.first_source_heading
import fintrack.core.designsystem.generated.resources.first_source_hint
import fintrack.core.designsystem.generated.resources.add_source
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.TxRowMinimal
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import fintrack.core.designsystem.generated.resources.sms_duplicate_title
import fintrack.core.designsystem.generated.resources.sms_duplicate_review
import fintrack.core.designsystem.generated.resources.sms_duplicate_reason
import fintrack.core.designsystem.generated.resources.sms_duplicate_ignore
import kotlin.time.Clock
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kazemieh.ai_insights.ui.AIAdvisorWidget
import com.kazemieh.asset.ui.component.AssetWidget
import com.kazemieh.budget.ui.add.AddBudgetBottomSheet
import com.kazemieh.budget.ui.component.BudgetWidget
import com.kazemieh.check.ui.add.AddCheckBottomSheet
import com.kazemieh.check.ui.widget.CheckWidget
import com.kazemieh.common.MoneyPrivacy
import com.kazemieh.common.toPersianDigits
import com.kazemieh.dashboard.component.QuickActions
import com.kazemieh.dashboard.component.RecentTransactionsWidget
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.financialsource.ui.add.AddSourceBottomSheet
import com.kazemieh.fixed_expense.ui.detail.AddFixedExpenseBottomSheet
import com.kazemieh.fixed_expense.ui.widget.FixedExpenseWidget
import com.kazemieh.gamification.ui.AchievementWidget
import com.kazemieh.goals.presentation.add.AddGoalBottomSheet
import com.kazemieh.goals.presentation.component.GoalWidget
import com.kazemieh.installment.ui.add.AddInstallmentBottomSheet
import com.kazemieh.installment.ui.widget.InstallmentWidget
import com.kazemieh.notes.ui.NotesWidget
import com.kazemieh.notes.ui.edit.AddNoteBottomSheet
import com.kazemieh.shopping.ui.AddShoppingBottomSheet
import com.kazemieh.shopping.ui.ShoppingWidget
import com.kazemieh.sms_reader.ui.SmsBanner
import com.kazemieh.sms_reader.ui.SmsDetectionSheet
import com.kazemieh.transaction.ui.add.AddTransactionBottomSheet
import com.kazemieh.transaction.ui.delete.DeleteTransactionBottomSheet
import com.kazemieh.transaction.ui.main.BalanceHero
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.sms_delete_messages
import fintrack.core.designsystem.generated.resources.sms_delete_question
import fintrack.core.designsystem.generated.resources.sms_delete_note
import fintrack.core.designsystem.generated.resources.sms_ignored_list
import fintrack.core.designsystem.generated.resources.sms_cancel
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.designsystem.component.model.asString
import fintrack.core.designsystem.generated.resources.add_new_item
import fintrack.core.designsystem.generated.resources.dashboard_customize_hint
import fintrack.core.designsystem.generated.resources.dashboard_customize_title
import fintrack.core.designsystem.generated.resources.dashboard_widget_hide
import fintrack.core.designsystem.generated.resources.msg_hello
import fintrack.core.designsystem.generated.resources.view_all
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    showAddTransaction: Boolean = false,
    smsDraftId: Long = -1L,
    initialTransactionAmount: Long? = null,
    initialTransactionDescription: String? = null,
    initialTransactionType: String? = null,
    customizeHome: Boolean = false,
    viewModel: DashboardViewModel = koinViewModel(),
    onNavigateToTransactions: (Any?) -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToBudget: () -> Unit = {},
    onNavigateToGoal: () -> Unit = {},
    onNavigateToInstallment: () -> Unit = {},
    onNavigateToCheck: () -> Unit = {},
    onNavigateToFixedExpense: () -> Unit = {},
    onNavigateToAIAdvisor: () -> Unit = {},
    onNavigateToAssets: () -> Unit = {},
    onNavigateToShopping: () -> Unit = {},
    onNavigateToNotes: () -> Unit = {},
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToProfileEdit: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current
    val globallyHidden = LocalHideBalance.current
    LifecycleResumeEffect(viewModel) {
        onPauseOrDispose {
            viewModel.onIntent(DashboardIntent.ResetTemporaryBalanceReveal)
        }
    }
    // The dashboard eye is a page-level privacy control: hiding it must mask every
    // financial amount rendered by dashboard widgets, not only the balance hero.
    DisposableEffect(state.isBalanceVisible) {
        MoneyPrivacy.maskAmounts = !state.isBalanceVisible
        onDispose { MoneyPrivacy.maskAmounts = globallyHidden }
    }
    var handledCustomize by rememberSaveable(customizeHome) { mutableStateOf(false) }
    LaunchedEffect(customizeHome) {
        if (customizeHome && !handledCustomize) {
            handledCustomize = true
            if (!state.showCustomizeSheet) viewModel.onIntent(DashboardIntent.ToggleCustomizeSheet)
        }
    }
    val listState = rememberLazyListState()
    val assetWidgetVisible = remember(state.dashboardWidgets, state.disabledTools) {
        state.dashboardWidgets.any { cfg ->
            cfg.visible &&
                cfg.widget == DashboardWidget.ASSET &&
                cfg.widget.toolFeature()?.let { it in state.disabledTools } != true
        }
    }
    if (assetWidgetVisible) {
        // Pre-warm the lightweight AssetViewModel before the user scrolls down to the widget.
        koinViewModel<com.kazemieh.asset.ui.AssetViewModel>()
    }
    var repeatTemplate by remember {
        mutableStateOf<com.kazemieh.common.model.TransactionWithRelations?>(null)
    }

    LaunchedEffect(showAddTransaction, smsDraftId, initialTransactionType) {
        if (smsDraftId > 0L) {
            viewModel.onIntent(DashboardIntent.OpenSmsDraftTransaction(smsDraftId))
        } else if (showAddTransaction) {
            viewModel.onIntent(
                DashboardIntent.ShowTransactionBottomSheet(
                    type = initialTransactionType?.let { name ->
                        com.kazemieh.common.model.TransactionType.entries.find { it.name == name }
                    }
                )
            )
        }
    }


    // Revealing the balance from the dashboard is deliberately scoped to this
    // composition. Leaving the screen restores the persisted privacy choice.
    CompositionLocalProvider(
        LocalHideBalance provides (!state.isBalanceVisible)
    ) {
        FintrackScreen {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp) // Space for NavigationBar
            ) {
                item {
                    DashboardHeader(
                        userName = state.userName,
                        userInitial = state.userInitial,
                        level = state.streak.level,
                        onNavigateToSearch = onNavigateToSearch,
                        onNotificationsClick = onNavigateToNotifications,
                        onProfileClick = onNavigateToProfileEdit,
                        onCustomizeClick = { viewModel.onIntent(DashboardIntent.ToggleCustomizeSheet) },
                        modifier = Modifier.padding(
                            horizontal = space.pageInset,
                            vertical = space.mediumSmall
                        )
                    )
                }

                item {
                    BalanceHero(
                        isBalanceVisible = state.isBalanceVisible,
                        onToggleVisibility = { viewModel.onIntent(DashboardIntent.ToggleBalanceVisibility) },
                        onAddSourceClick = { viewModel.onIntent(DashboardIntent.ShowAddSource()) },
                        onSourceClick = { source ->
                            viewModel.onIntent(DashboardIntent.ShowAddSource(source))
                        },
                        modifier = Modifier.padding(horizontal = space.pageInset)
                    )
                }

                if (state.sourcesLoaded && state.sources.isEmpty()) {
                    item {
                        FirstSourcePrompt { viewModel.onIntent(DashboardIntent.ShowAddSource()) }
                    }
                }

                if (state.smsDrafts.isNotEmpty()) {

                    item { Spacer(Modifier.height(space.mediumSmall)) }
                    item {
                        SmsBanner(
                            count = state.smsDrafts.size,
                            onClick = { viewModel.onIntent(DashboardIntent.ToggleSmsDetectionSheet) },
                            modifier = Modifier.padding(
                                horizontal = space.pageInset,
                                vertical = space.small
                            )
                        )
                    }
                }

                if (state.ignoredSmsDrafts.isNotEmpty()) {
                    item {
                        androidx.compose.material3.OutlinedButton(
                            onClick = { viewModel.onIntent(DashboardIntent.SelectSmsList(ignored = true, open = true)) },
                            modifier = Modifier.padding(horizontal = space.pageInset).fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            com.kazemieh.designsystem.component.FintrackLabelMediumText(
                                stringResource(Res.string.sms_ignored_list, localizedInteger(state.ignoredSmsDrafts.size)))
                        }
                    }
                }

                item(key = "quick-actions") {
                    QuickActions(
                        onActionClick = { type ->
                            viewModel.onIntent(DashboardIntent.ShowTransactionBottomSheet(type = type))
                        },
                        onSearchClick = onNavigateToSearch,
                        modifier = Modifier.padding(horizontal = space.pageInset, vertical = space.medium)
                    )
                }

                state.dashboardWidgets.forEach { cfg ->
                    if (!cfg.visible) return@forEach
                    if (cfg.widget.toolFeature()
                            ?.let { it in state.disabledTools } == true
                    ) return@forEach
                    item(key = cfg.widget.name) {
                        DashboardWidgetContent(
                            onAddSource = { viewModel.onIntent(DashboardIntent.ShowAddSource()) },
                            widget = cfg.widget,
                            state = state,
                            onEditTransaction = { twr ->
                                viewModel.onIntent(DashboardIntent.ShowTransactionBottomSheet(twr))
                            },
                            onDeleteTransaction = { twr ->
                                viewModel.onIntent(DashboardIntent.DeleteTransactionBottomSheet(twr))
                            },
                            onRepeatTransaction = { twr ->
                                repeatTemplate = twr
                                viewModel.onIntent(DashboardIntent.ShowTransactionBottomSheet())
                            },
                            onAdd = {
                                when (it) {
                                    DashboardWidget.RECENT_TRANSACTIONS -> viewModel.onIntent(
                                        DashboardIntent.ShowTransactionBottomSheet()
                                    )

                                    DashboardWidget.BUDGET -> viewModel.onIntent(DashboardIntent.ToggleBudgetSheet())
                                    DashboardWidget.NOTES -> viewModel.onIntent(DashboardIntent.ToggleNoteSheet())
                                    DashboardWidget.SHOPPING -> viewModel.onIntent(DashboardIntent.ToggleShoppingSheet())
                                    DashboardWidget.FIXED_EXPENSE -> viewModel.onIntent(
                                        DashboardIntent.ToggleFixedExpenseSheet()
                                    )

                                    DashboardWidget.GOAL -> viewModel.onIntent(DashboardIntent.ToggleGoalSheet())
                                    DashboardWidget.INSTALLMENT -> viewModel.onIntent(
                                        DashboardIntent.ToggleInstallmentSheet()
                                    )

                                    DashboardWidget.CHECK -> viewModel.onIntent(DashboardIntent.ToggleCheckSheet())
                                    else -> {}
                                }
                            },
                            onEditBudget = { budget ->
                                viewModel.onIntent(DashboardIntent.ToggleBudgetSheet(budget))
                            },
                            onEditNote = { note ->
                                viewModel.onIntent(DashboardIntent.ToggleNoteSheet(note))
                            },
                            onEditFixedExpense = { id ->
                                viewModel.onIntent(DashboardIntent.ToggleFixedExpenseSheet(id))
                            },
                            onEditShopping = { item ->
                                viewModel.onIntent(DashboardIntent.ToggleShoppingSheet(item))
                            },
                            onNavigateToTransactions = onNavigateToTransactions,
                            onNavigateToBudget = onNavigateToBudget,
                            onNavigateToGoal = onNavigateToGoal,
                            onNavigateToInstallment = onNavigateToInstallment,
                            onNavigateToCheck = onNavigateToCheck,
                            onNavigateToFixedExpense = onNavigateToFixedExpense,
                            onNavigateToAIAdvisor = onNavigateToAIAdvisor,
                            onNavigateToAssets = onNavigateToAssets,
                            onNavigateToShopping = onNavigateToShopping,
                            onNavigateToNotes = onNavigateToNotes,
                            onNavigateToAchievements = onNavigateToAchievements,
                            onMenu = { viewModel.onIntent(DashboardIntent.ShowWidgetMenu(cfg.widget)) }
                        )
                        Spacer(Modifier.height(space.sectionGap))
                    }
                }
                item(key = "customize-dashboard") {
                    FintrackButton(
                        text = stringResource(Res.string.dashboard_customize_title),
                        modifier = Modifier.padding(horizontal = space.pageInset)
                            .fillMaxWidth().heightIn(min = 54.dp),
                        onClick = { viewModel.onIntent(DashboardIntent.ToggleCustomizeSheet) }
                    )
                }
            }

            // The global add-transaction FAB lives in the bottom navigation bar; the dashboard
            // no longer draws its own to avoid two overlapping add buttons.

            if (state.showSmsDetection) {
                val readyIds = remember(state.readySmsDraftIds, state.currentSmsDrafts) {
                    state.readySmsDraftIds.intersect(state.currentSmsDrafts.map { it.id }.toSet())
                }
                SmsDetectionSheet(
                    drafts = state.currentSmsDrafts,
                    pendingCount = state.smsDrafts.size, ignoredCount = state.ignoredSmsDrafts.size,
                    showingIgnored = state.showIgnoredSms,
                    onSelectList = { viewModel.onIntent(DashboardIntent.SelectSmsList(it)) },
                    categories = state.categories,
                    sources = state.sources,
                    mostUsedCategories = state.mostUsedCategories,
                    mostUsedSources = state.mostUsedSources,
                    currency = state.currency,
                    readyIds = readyIds,
                    isBusy = state.isSmsRegistering || state.isSmsDeleting,
                    isRegistering = state.isSmsRegistering,
                    progress = state.smsBatchProgress,
                    errors = state.smsRegistrationErrors,
                    generalError = state.smsGeneralError,
                    deletedCount = state.smsDeletedCount,
                    onRegisterAll = { viewModel.onIntent(DashboardIntent.RegisterAllSmsDrafts) },
                    onDismissSummary = { viewModel.onIntent(DashboardIntent.DismissSmsSummary) },
                    onQuickRegister = { draft ->
                        viewModel.onIntent(DashboardIntent.QuickRegisterSms(draft))
                    },
                    onEdit = { draft ->
                        viewModel.onIntent(
                            DashboardIntent.ShowTransactionBottomSheet(
                                smsDraft = draft,
                                type = draft.type
                            )
                        )
                    },
                    onDelete = { draft ->
                        viewModel.onIntent(DashboardIntent.ShowDeleteSmsConfirmation(true, draft))
                    },
                    onDeleteAll = {
                        viewModel.onIntent(DashboardIntent.ShowDeleteAllSmsConfirmation(true))
                    },
                    onUpdateDraft = { viewModel.onIntent(DashboardIntent.UpdateSmsDraft(it)) },
                    onDismiss = { viewModel.onIntent(DashboardIntent.ToggleSmsDetectionSheet) }
                )
            }

            state.smsMatch?.let { match ->
                val dismiss = { viewModel.onIntent(DashboardIntent.DismissSmsMatch) }
                val review = {
                    dismiss()
                    viewModel.onIntent(DashboardIntent.ToggleSmsDetectionSheet)
                    viewModel.onIntent(DashboardIntent.ShowTransactionBottomSheet(match.previous))
                }
                SheetFrame(
                    title = stringResource(Res.string.sms_duplicate_title),
                    onDismiss = dismiss,
                    primaryButtonText = stringResource(Res.string.sms_duplicate_review),
                    onPrimaryClick = review,
                    secondaryButtonText = stringResource(Res.string.sms_duplicate_ignore),
                    onSecondaryClick = {
                        dismiss()
                        viewModel.onIntent(DashboardIntent.ShowDeleteSmsConfirmation(true, match.draft))
                    }
                ) {
                    FintrackCard(tone = CardTone.Error, padding = 14.dp) {
                        FintrackBodyMediumText(
                            stringResource(Res.string.sms_duplicate_reason),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    TxRowMinimal(item = match.previous, onClick = review)
                }
            }

            if (state.showDeleteSmsConfirmation && state.smsDraftToDelete != null) {
                com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet(
                    title = stringResource(Res.string.sms_delete_messages),
                    message = stringResource(Res.string.sms_delete_question, localizedInteger(1)) + "\n" + stringResource(Res.string.sms_delete_note),
                    confirmButtonText = stringResource(Res.string.sms_delete_messages),
                    dismissButtonText = stringResource(Res.string.sms_cancel),
                    isLoading = state.isSmsDeleting,
                    errorText = state.smsDeleteError?.asString(),
                    dismissClicked = {
                        viewModel.onIntent(
                            DashboardIntent.ShowDeleteSmsConfirmation(
                                false
                            )
                        )
                    },
                    confirmClicked = {
                        viewModel.onIntent(DashboardIntent.IgnoreSmsDraft(state.smsDraftToDelete!!))
                    }
                )
            }

            if (state.showDeleteAllSmsConfirmation) {
                com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet(
                    title = stringResource(Res.string.sms_delete_messages),
                    message = stringResource(Res.string.sms_delete_question,
                        localizedInteger(state.currentSmsDrafts.count { it.id in state.smsDeleteIds })) + "\n" + stringResource(Res.string.sms_delete_note),
                    confirmButtonText = stringResource(Res.string.sms_delete_messages),
                    dismissButtonText = stringResource(Res.string.sms_cancel),
                    confirmEnabled = state.currentSmsDrafts.any { it.id in state.smsDeleteIds } && !state.isSmsRegistering,
                    errorText = state.smsDeleteError?.asString(),
                    dismissClicked = {
                        viewModel.onIntent(
                            DashboardIntent.ShowDeleteAllSmsConfirmation(
                                false
                            )
                        )
                    },
                    confirmClicked = {
                        viewModel.onIntent(DashboardIntent.IgnoreAllSmsDrafts)
                    },
                    isLoading = state.isSmsDeleting
                )
            }

            if (state.showAddTransaction) {
                AddTransactionBottomSheet(
                    transactionWithRelations = state.transactionWithRelations,
                    template = repeatTemplate,
                    initialType = state.initialTransactionType,
                    initialAmount = initialTransactionAmount?.toString(),
                    initialDescription = initialTransactionDescription,
                    smsDraft = state.smsDraft,
                    onDismiss = {
                        repeatTemplate = null
                        viewModel.onIntent(DashboardIntent.ShowTransactionBottomSheet())
                    },
                    transactionAdded = {
                        repeatTemplate = null
                        viewModel.onIntent(DashboardIntent.AnimationEnabled)
                    },
                )
            }

            if (state.showDeleteTransaction) {
                DeleteTransactionBottomSheet(
                    transactionWithRelations = state.transactionWithRelations,
                    onDismiss = { viewModel.onIntent(DashboardIntent.DeleteTransactionBottomSheet()) },
                    transactionDeleted = { viewModel.onIntent(DashboardIntent.DeleteTransactionBottomSheet()) },
                )
            }

            if (state.showCustomizeSheet) {
                DashboardCustomizeSheet(
                    items = state.dashboardWidgets,
                    onApply = { viewModel.onIntent(DashboardIntent.SetWidgetLayout(it)) },
                    onDismiss = { viewModel.onIntent(DashboardIntent.ToggleCustomizeSheet) }
                )
            }

            state.widgetMenu?.let { widget ->
                val onAddItem: (() -> Unit)? = when (widget) {
                    DashboardWidget.RECENT_TRANSACTIONS -> {
                        {
                            viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                            viewModel.onIntent(DashboardIntent.ShowTransactionBottomSheet())
                        }
                    }
                    DashboardWidget.BUDGET -> {
                        {
                            viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                            viewModel.onIntent(DashboardIntent.ToggleBudgetSheet())
                        }
                    }
                    DashboardWidget.NOTES -> {
                        {
                            viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                            viewModel.onIntent(DashboardIntent.ToggleNoteSheet())
                        }
                    }
                    DashboardWidget.SHOPPING -> {
                        {
                            viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                            viewModel.onIntent(DashboardIntent.ToggleShoppingSheet())
                        }
                    }
                    DashboardWidget.FIXED_EXPENSE -> {
                        {
                            viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                            viewModel.onIntent(DashboardIntent.ToggleFixedExpenseSheet())
                        }
                    }
                    DashboardWidget.GOAL -> {
                        {
                            viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                            viewModel.onIntent(DashboardIntent.ToggleGoalSheet())
                        }
                    }
                    DashboardWidget.INSTALLMENT -> {
                        {
                            viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                            viewModel.onIntent(DashboardIntent.ToggleInstallmentSheet())
                        }
                    }
                    DashboardWidget.CHECK -> {
                        {
                            viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                            viewModel.onIntent(DashboardIntent.ToggleCheckSheet())
                        }
                    }
                    else -> null
                }
                DashboardWidgetMenu(
                    widget = widget,
                    onDismiss = { viewModel.onIntent(DashboardIntent.ShowWidgetMenu()) },
                    onAddItem = onAddItem,
                    onOpenList = {
                        viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                        when (widget) {
                            DashboardWidget.RECENT_TRANSACTIONS -> onNavigateToTransactions(true)
                            DashboardWidget.ACHIEVEMENTS -> onNavigateToAchievements()
                            DashboardWidget.BUDGET -> onNavigateToBudget()
                            DashboardWidget.GOAL -> onNavigateToGoal()
                            DashboardWidget.INSTALLMENT -> onNavigateToInstallment()
                            DashboardWidget.CHECK -> onNavigateToCheck()
                            DashboardWidget.FIXED_EXPENSE -> onNavigateToFixedExpense()
                            DashboardWidget.AI_ADVISOR -> onNavigateToAIAdvisor()
                            DashboardWidget.ASSET -> onNavigateToAssets()
                            DashboardWidget.SHOPPING -> onNavigateToShopping()
                            DashboardWidget.NOTES -> onNavigateToNotes()
                        }
                    },
                    onOpenSettings = {
                        viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                        viewModel.onIntent(DashboardIntent.ToggleCustomizeSheet)
                    },
                    onHide = {
                        viewModel.onIntent(DashboardIntent.ShowWidgetMenu())
                        viewModel.onIntent(
                            DashboardIntent.SetWidgetLayout(
                                state.dashboardWidgets.map {
                                    if (it.widget == widget) it.copy(visible = false) else it
                                }
                            )
                        )
                    }
                )
            }

            if (state.showAddSource) {
                AddSourceBottomSheet(
                    selectedSource = state.selectedSource,
                    onDismiss = { viewModel.onIntent(DashboardIntent.ShowAddSource()) },
                    onNavigateToTransactions = { source ->
                        viewModel.onIntent(DashboardIntent.ShowAddSource())
                        onNavigateToTransactions(source)
                    },
                    setSource = { viewModel.onIntent(DashboardIntent.ShowAddSource()) }
                )
            }

            if (state.showBudgetSheet) {
                AddBudgetBottomSheet(
                    budgetWithProgress = state.selectedBudget,
                    onDismiss = {
                        viewModel.onIntent(DashboardIntent.ToggleBudgetSheet())
                        viewModel.onIntent(DashboardIntent.AnimationEnabled)
                    }
                )
            }

            if (state.showGoalSheet) {
                AddGoalBottomSheet(
                    goal = state.selectedGoal,
                    onDismiss = {
                        viewModel.onIntent(DashboardIntent.ToggleGoalSheet())
                        viewModel.onIntent(DashboardIntent.AnimationEnabled)
                    }
                )
            }

            if (state.showInstallmentSheet) {
                AddInstallmentBottomSheet(
                    installmentId = state.selectedInstallmentId,
                    onDismiss = {
                        viewModel.onIntent(DashboardIntent.ToggleInstallmentSheet())
                    },
                    onSuccess = {
                        viewModel.onIntent(DashboardIntent.AnimationEnabled)
                    }
                )
            }

            if (state.showCheckSheet) {
                AddCheckBottomSheet(
                    checkId = state.selectedCheckId,
                    onDismiss = {
                        viewModel.onIntent(DashboardIntent.ToggleCheckSheet())
                        viewModel.onIntent(DashboardIntent.AnimationEnabled)
                    }
                )
            }

            if (state.showFixedExpenseSheet) {
                AddFixedExpenseBottomSheet(
                    expenseId = state.selectedFixedExpenseId,
                    onDismiss = {
                        viewModel.onIntent(DashboardIntent.ToggleFixedExpenseSheet())
                        viewModel.onIntent(DashboardIntent.AnimationEnabled)
                    }
                )
            }

            if (state.showNoteSheet) {
                AddNoteBottomSheet(
                    note = state.selectedNote,
                    onDismiss = {
                        viewModel.onIntent(DashboardIntent.ToggleNoteSheet())
                        viewModel.onIntent(DashboardIntent.AnimationEnabled)
                    }
                )
            }

            if (state.showShoppingSheet) {
                AddShoppingBottomSheet(
                    item = state.selectedShoppingItem,
                    onDismiss = {
                        viewModel.onIntent(DashboardIntent.ToggleShoppingSheet())
                        viewModel.onIntent(DashboardIntent.AnimationEnabled)
                    }
                )
            }
        }
    }
}

@Composable
private fun DashboardWidgetContent(
    onAddSource: () -> Unit,
    widget: DashboardWidget,
    state: DashboardState,
    onEditTransaction: (com.kazemieh.common.model.TransactionWithRelations) -> Unit,
    onDeleteTransaction: (com.kazemieh.common.model.TransactionWithRelations) -> Unit,
    onRepeatTransaction: (com.kazemieh.common.model.TransactionWithRelations) -> Unit,
    onAdd: (DashboardWidget) -> Unit,
    onEditBudget: (com.kazemieh.common.model.BudgetWithProgress) -> Unit,
    onEditNote: (com.kazemieh.common.model.Note) -> Unit,
    onEditFixedExpense: (Long) -> Unit,
    onEditShopping: (com.kazemieh.common.model.ShoppingItem) -> Unit,
    onNavigateToTransactions: (Any?) -> Unit,
    onNavigateToBudget: () -> Unit,
    onNavigateToGoal: () -> Unit,
    onNavigateToInstallment: () -> Unit,
    onNavigateToCheck: () -> Unit,
    onNavigateToFixedExpense: () -> Unit,
    onNavigateToAIAdvisor: () -> Unit,
    onNavigateToAssets: () -> Unit,
    onNavigateToShopping: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onNavigateToAchievements: () -> Unit,
    onMenu: () -> Unit
) {
    val padding = Modifier.padding(horizontal = LocalSpacing.current.pageInset)
    when (widget) {
        DashboardWidget.RECENT_TRANSACTIONS -> RecentTransactionsWidget(
            onAddSource = onAddSource,
            onMore = { onNavigateToTransactions(true) },
            onMenu = onMenu,
            onAdd = { onAdd(DashboardWidget.RECENT_TRANSACTIONS) },
            onEdit = onEditTransaction,
            onDelete = onDeleteTransaction,
            onRepeat = onRepeatTransaction,
            modifier = padding
        )

        DashboardWidget.ACHIEVEMENTS -> AchievementWidget(
            streak = state.streak,
            achievements = state.achievements,
            onMore = onNavigateToAchievements,
            modifier = padding
        )

        DashboardWidget.BUDGET -> BudgetWidget(
            onMore = onNavigateToBudget,
            onMenu = onMenu,
            onAdd = { onAdd(DashboardWidget.BUDGET) },
            onEditBudget = onEditBudget,
            modifier = padding
        )

        DashboardWidget.GOAL -> GoalWidget(
            onMore = onNavigateToGoal,
            onMenu = onMenu,
            onAdd = { onAdd(DashboardWidget.GOAL) },
            modifier = padding
        )

        DashboardWidget.INSTALLMENT -> InstallmentWidget(
            onMore = onNavigateToInstallment,
            onMenu = onMenu,
            onAdd = { onAdd(DashboardWidget.INSTALLMENT) },
            modifier = padding
        )

        DashboardWidget.CHECK -> CheckWidget(
            onMore = onNavigateToCheck,
            onMenu = onMenu,
            onAdd = { onAdd(DashboardWidget.CHECK) },
            modifier = padding
        )

        DashboardWidget.FIXED_EXPENSE -> FixedExpenseWidget(
            onMore = onNavigateToFixedExpense,
            onMenu = onMenu,
            onAdd = { onAdd(DashboardWidget.FIXED_EXPENSE) },
            onEdit = onEditFixedExpense,
            modifier = padding
        )

        DashboardWidget.AI_ADVISOR -> AIAdvisorWidget(
            onMore = onNavigateToAIAdvisor,
            onMenu = onMenu,
            modifier = padding
        )

        DashboardWidget.ASSET -> AssetWidget(
            onMore = onNavigateToAssets,
            onMenu = onMenu,
            modifier = padding
        )

        DashboardWidget.SHOPPING -> ShoppingWidget(
            onMore = onNavigateToShopping,
            onMenu = onMenu,
            onAdd = { onAdd(DashboardWidget.SHOPPING) },
            onEdit = onEditShopping,
            modifier = padding
        )

        DashboardWidget.NOTES -> NotesWidget(
            onMore = onNavigateToNotes,
            onMenu = onMenu,
            onAdd = { onAdd(DashboardWidget.NOTES) },
            onEditNote = onEditNote,
            modifier = padding
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardWidgetMenu(
    widget: DashboardWidget,
    onDismiss: () -> Unit,
    onAddItem: (() -> Unit)? = null,
    onOpenList: () -> Unit,
    onOpenSettings: () -> Unit,
    onHide: () -> Unit
) {
    SheetFrame(
        title = stringResource(widget.label),
        sub = stringResource(Res.string.dashboard_customize_hint),
        onDismiss = onDismiss,
        isFullScreen = false,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onAddItem != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddItem)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    com.kazemieh.designsystem.component.FintrackBodyLargeText(
                        text = stringResource(Res.string.add_new_item),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenList)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                com.kazemieh.designsystem.component.FintrackBodyLargeText(
                    text = stringResource(Res.string.view_all),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                com.kazemieh.designsystem.component.FintrackBodyLargeText(
                    text = stringResource(Res.string.dashboard_customize_title),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onHide)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                com.kazemieh.designsystem.component.FintrackBodyLargeText(
                    text = stringResource(Res.string.dashboard_widget_hide),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    modifier: Modifier = Modifier,
    userName: String,
    userInitial: String,
    level: Int = 1,
    onNavigateToSearch: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onCustomizeClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onProfileClick
            )
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                FintrackLabelMediumText(
                    text = userInitial,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                // Level small badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = level.toString().toPersianDigits(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column {
                FintrackTitleMediumText(
                    text = listOf(stringResource(Res.string.msg_hello), userName).joinToString(" "),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                FintrackLabelSmallText(
                    text = formatCalendarDate(Clock.System.now().toEpochMilliseconds(), LocalCalendarSystem.current),
                    fontSize = 13.sp
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeaderIconButton(icon = Icons.Default.Tune, onClick = onCustomizeClick)
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(surfaceColors.cardSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(Res.string.dashboard_customize_title),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
    }
}


@Composable
fun FirstSourcePrompt(onCreate: () -> Unit) {
    val space = LocalSpacing.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(space.pageInset),
        verticalArrangement = Arrangement.spacedBy(space.large),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FintrackTitleLargeText(stringResource(Res.string.first_source_heading))
        FintrackBodyMediumText(
            text = stringResource(Res.string.first_source_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FintrackButton(
            text = stringResource(Res.string.add_source),
            modifier = Modifier.fillMaxWidth(),
            onClick = onCreate
        )
    }
}
