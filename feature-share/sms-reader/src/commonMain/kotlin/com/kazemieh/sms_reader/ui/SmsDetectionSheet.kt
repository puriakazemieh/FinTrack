package com.kazemieh.sms_reader.ui

import com.kazemieh.designsystem.component.surface.DesignEffects
import com.kazemieh.designsystem.LocalSpacing
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackInlineFeedback
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.domain.usecase.SmsBatchProgress
import fintrack.core.designsystem.generated.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.SmsDraft
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDayAndMonth
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.sms_reader.smsBank
import com.kazemieh.sms_reader.smsDisplayCurrency
import com.kazemieh.sms_reader.smsFormattedAmount
import com.kazemieh.domain.usecase.reviewSmsAmount
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackHeadlineSmallText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.currency_toman_full
import fintrack.core.designsystem.generated.resources.currency_rial_full
import fintrack.core.designsystem.generated.resources.sms_review_amount
import fintrack.core.designsystem.generated.resources.card_suffix_label
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.edit
import fintrack.core.designsystem.generated.resources.notif_action_register
import fintrack.core.designsystem.generated.resources.action_delete_all
import fintrack.core.designsystem.generated.resources.select_category
import fintrack.core.designsystem.generated.resources.select_source
import fintrack.core.designsystem.generated.resources.sms_sheet_sub
import fintrack.core.designsystem.generated.resources.sms_sheet_title
import fintrack.core.designsystem.generated.resources.source
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsDetectionSheet(
    drafts: List<SmsDraft>,
    pendingCount: Int,
    ignoredCount: Int,
    showingIgnored: Boolean,
    onSelectList: (Boolean) -> Unit,
    categories: List<Category>,
    sources: List<Source>,
    mostUsedCategories: List<Category>,
    mostUsedSources: List<Source>,
    currency: String,
    onQuickRegister: (SmsDraft) -> Unit,
    onEdit: (SmsDraft) -> Unit,
    onIgnore: (SmsDraft) -> Unit,
    onRestore: (SmsDraft) -> Unit,
    onDelete: (SmsDraft) -> Unit,
    onDeleteAll: () -> Unit,
    onUpdateDraft: (SmsDraft) -> Unit,
    onDismiss: () -> Unit,
    readyIds: Set<Long>,
    isBusy: Boolean,
    isRegistering: Boolean,
    progress: SmsBatchProgress?,
    errors: Map<Long, UiText>,
    generalError: UiText?,
    deletedCount: Int?,
    onRegisterAll: () -> Unit,
    onDismissSummary: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val singlePending = if (showingIgnored) null else drafts.singleOrNull()

    var pickingDraft by remember { mutableStateOf<SmsDraft?>(null) }
    var pickingType by remember { mutableStateOf<PickerType?>(null) }

    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val sourcesById = remember(sources) { sources.associateBy { it.id } }
    val displayCurrency = remember(currency) { smsDisplayCurrency(currency) }
    val unitLabel = stringResource(
        if (displayCurrency.code == "IRT") Res.string.currency_toman_full else Res.string.currency_rial_full
    )
    val mostUsedCategoriesByType = remember(mostUsedCategories) { mostUsedCategories.groupBy { it.type } }
    val banksByName = remember(drafts) {
        drafts.asSequence().map { it.bankName }.distinct().associateWith { smsBank(it) }
    }
    val uniqueBanks = remember(banksByName) { banksByName.values.distinct() }
    val bankPainters = uniqueBanks.associateWith { painterResource(it.logo) }
    val bankTitles = uniqueBanks.associateWith { stringResource(it.title) }

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        shape = DesignEffects.sheetShape,
        onDismissRequest = { if (!isBusy) onDismiss() },
        sheetState = sheetState,
        dragHandle = if (singlePending == null) ({ DesignEffects.SheetHandle() }) else null,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val scrollHeading = maxWidth / LocalDensity.current.fontScale < 360.dp
                Column(Modifier.fillMaxSize()) {
                    SmsSheetHeader(
                        titleInToolbar = !scrollHeading,
                        singleReview = singlePending != null,
                        canDelete = drafts.isNotEmpty() && !isBusy,
                        canDismiss = !isBusy,
                        onDeleteAll = onDeleteAll,
                        onDismiss = onDismiss
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = LocalSpacing.current.pageInset, vertical = 12.dp)
                    ) {
                        if (scrollHeading) item(key = "sms_heading") {
                            SmsSheetHeading(Modifier.fillMaxWidth(), singleReview = singlePending != null)
                        }
                        item(key = "sms_actions") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Tabs(
                                    tabs = listOf(
                                        stringResource(Res.string.sms_pending_list, localizedInteger(pendingCount)),
                                        stringResource(Res.string.sms_ignored_list, localizedInteger(ignoredCount))
                                    ),
                                    active = if (showingIgnored) 1 else 0,
                                    enabled = !isBusy,
                                    onChange = { index ->
                                        val ignored = index == 1
                                        if (ignored != showingIgnored) onSelectList(ignored)
                                    }
                                )
                                if (showingIgnored) FintrackBodyMediumText(stringResource(Res.string.sms_ignored_retention))
                                if (drafts.size > 1) {
                                    FintrackBodyMediumText(stringResource(Res.string.sms_ready_count,
                                        localizedInteger(drafts.size), localizedInteger(readyIds.size)))
                                    FintrackButton(text = stringResource(Res.string.sms_register_all, localizedInteger(readyIds.size)),
                                        enabled = readyIds.isNotEmpty() && !isBusy,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), onClick = onRegisterAll)
                                }
                                if (isRegistering) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    progress?.let { FintrackBodyMediumText(stringResource(Res.string.sms_registration_progress,
                                        localizedInteger(it.processed), localizedInteger(it.total))) }
                                } else if (progress != null) {
                                    FintrackInlineFeedback(stringResource(Res.string.sms_registration_summary,
                                        localizedInteger(progress.posted), localizedInteger(progress.incomplete),
                                        localizedInteger(progress.failed), localizedInteger(progress.unavailable)),
                                        isError = progress.failed > 0)
                                }
                                deletedCount?.let { FintrackInlineFeedback(stringResource(Res.string.sms_delete_complete, localizedInteger(it))) }
                                generalError?.let { FintrackInlineFeedback(it.asString(), isError = true) }
                                if (!isBusy && (progress != null || deletedCount != null || generalError != null)) {
                                    TextButton(onClick = onDismissSummary) {
                                        FintrackLabelMediumText(stringResource(Res.string.sms_dismiss_summary), color = LocalContentColor.current)
                                    }
                                }
                                if (drafts.isEmpty()) FintrackBodyMediumText(stringResource(if (showingIgnored) Res.string.sms_no_ignored else Res.string.sms_no_pending))
                            }
                        }
                        items(drafts, key = { it.id }) { draft ->
                            val bank = banksByName[draft.bankName] ?: smsBank(draft.bankName)
                            SmsDraftItem(
                                draft = draft,
                                bankPainter = bankPainters[bank],
                                bankTitle = bankTitles[bank] ?: stringResource(bank.title),
                                categoriesById = categoriesById,
                                sourcesById = sourcesById,
                                mostUsedCategories = mostUsedCategoriesByType[draft.type].orEmpty(),
                                mostUsedSources = mostUsedSources,
                                displayCurrency = displayCurrency,
                                unitLabel = unitLabel,
                                singleReview = draft.id == singlePending?.id,
                                isReady = draft.id in readyIds, enabled = !isBusy, error = errors[draft.id],
                                onQuickRegister = { onQuickRegister(draft) },
                                onEdit = { onEdit(draft) },
                                showingIgnored = showingIgnored,
                                onChangeIgnored = { if (showingIgnored) onRestore(draft) else onIgnore(draft) },
                                onDelete = { onDelete(draft) },
                                onUpdate = onUpdateDraft,
                                onPick = { type ->
                                    pickingDraft = draft
                                    pickingType = type
                                }
                            )
                        }

                        if (singlePending == null) item { Spacer(Modifier.height(32.dp)) }
                    }
                    if (singlePending != null) {
                        SmsDraftPrimaryAction(
                            draft = singlePending,
                            ready = singlePending.id in readyIds,
                            enabled = !isBusy,
                            failed = errors[singlePending.id] != null,
                            docked = true,
                            onClick = { onQuickRegister(singlePending) },
                            modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset)
                                .padding(top = 8.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }
    }

    pickingDraft?.let { draft ->
        val dismissPicker = {
            pickingDraft = null
            pickingType = null
        }
        when (pickingType) {
            PickerType.Category -> CategoryPickerBottomSheet(
                transactionType = draft.type,
                selectedId = draft.categoryId,
                onCategoryClick = { category ->
                    onUpdateDraft(draft.copy(categoryId = category.id))
                    dismissPicker()
                },
                onDismiss = dismissPicker
            )
            PickerType.Source -> SourcePickerBottomSheet(
                selectedId = draft.sourceId,
                onSourceClick = { source ->
                    onUpdateDraft(draft.copy(sourceId = source.id))
                    dismissPicker()
                },
                onDismiss = dismissPicker
            )
            null -> Unit
        }
    }
}

private enum class PickerType { Category, Source }

@Composable
private fun SmsDraftItem(
    draft: SmsDraft,
    bankPainter: androidx.compose.ui.graphics.painter.Painter? = null,
    bankTitle: String? = null,
    categoriesById: Map<Long?, Category>,
    sourcesById: Map<Long?, Source>,
    mostUsedCategories: List<Category>,
    mostUsedSources: List<Source>,
    displayCurrency: com.kazemieh.money.Currency,
    unitLabel: String,
    singleReview: Boolean,
    onQuickRegister: () -> Unit,
    onEdit: () -> Unit,
    showingIgnored: Boolean,
    onChangeIgnored: () -> Unit,
    onDelete: () -> Unit,
    onUpdate: (SmsDraft) -> Unit,
    onPick: (PickerType) -> Unit,
    isReady: Boolean,
    enabled: Boolean,
    error: UiText?
) {
    val surfaceColors = LocalFintrackColors.current
    val bank = remember(draft.bankName) { smsBank(draft.bankName) }
    val hideBalance = LocalHideBalance.current
    val amountReview = remember(draft.id, draft.amount, draft.body, draft.type) { reviewSmsAmount(draft) }
    val formattedAmount = remember(draft.amount, displayCurrency, unitLabel) {
        smsFormattedAmount(draft.amount, displayCurrency, unitLabel)
    }
    var messageExpanded by rememberSaveable(draft.id) { mutableStateOf(false) }
    val bodyModifier = if (singleReview) Modifier else Modifier
        .background(surfaceColors.cardSurface, RoundedCornerShape(22.dp))
        .padding(16.dp)
    Column(Modifier.fillMaxWidth().then(bodyModifier), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(surfaceColors.balanceSurface, RoundedCornerShape(if (singleReview) 22.dp else 18.dp))
                .heightIn(min = if (singleReview) 116.dp else 0.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = bankPainter ?: painterResource(bank.logo),
                contentDescription = null,
                modifier = Modifier.size(36.dp)
                    .background(surfaceColors.cardSurface, RoundedCornerShape(10.dp))
                    .padding(4.dp)
            )
            Column(Modifier.weight(1f)) {
                FintrackLabelMediumText(
                    text = if (singleReview) stringResource(
                        if (draft.type == TransactionType.INCOME) Res.string.sms_deposit_draft else Res.string.sms_withdrawal_draft,
                        unitLabel
                    ) else bankTitle ?: stringResource(bank.title),
                    fontWeight = FontWeight.Bold,
                    color = surfaceColors.onBalance
                )
                FintrackHeadlineSmallText(
                    text = if (hideBalance) "••••••" else if (singleReview) {
                        localizedDigits(smsFormattedAmount(draft.amount, displayCurrency, "").trim())
                    } else formattedAmount,
                    fontSize = if (singleReview) 32.sp else TextUnit.Unspecified,
                    color = surfaceColors.onBalance,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            if (singleReview && !hideBalance) {
                IconButton(onClick = { messageExpanded = !messageExpanded }) {
                    Icon(
                        DesignIcons.MessageSquareText,
                        stringResource(if (messageExpanded) Res.string.sms_hide_text else Res.string.sms_show_text),
                        tint = surfaceColors.onBalance
                    )
                }
            }
            IconButton(onClick = onDelete, enabled = enabled) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(Res.string.delete),
                    tint = surfaceColors.onBalance,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (singleReview && !hideBalance && messageExpanded) {
            FintrackCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                SelectionContainer {
                    FintrackBodyMediumText(draft.body, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        if (!hideBalance && !singleReview) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val preview = listOfNotNull(
                    draft.sourceIdentifier?.let { stringResource(Res.string.card_suffix_label, it) },
                    draft.body.take(60)
                ).joinToString(" ")
                FintrackLabelSmallText(preview, modifier = Modifier.weight(1f),
                    maxLines = 1, color = surfaceColors.text2)
                FintrackLabelSmallText(
                    text = stringResource(Res.string.sms_confidence, localizedInteger(draft.confidence)),
                    color = if (draft.confidence >= 90) surfaceColors.accent else surfaceColors.text2,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (!hideBalance && !singleReview) SmsDraftMessage(draft)
        error?.let { FintrackInlineFeedback(it.asString(), isError = true, announce = false) }
        if (amountReview != null) {
            FintrackLabelSmallText(text = stringResource(Res.string.sms_review_amount), color = FintrackRed)
        }
        val selectedSource = sourcesById[draft.sourceId]
        val sourceChoice: @Composable () -> Unit = {
            val sourceName = selectedSource?.name ?: stringResource(Res.string.select_source)
            val matchedSuffix = draft.sourceIdentifier?.takeIf {
                singleReview && !hideBalance && selectedSource?.cardNumber?.endsWith(it) == true
            }
            SmsDraftChoice(
                label = stringResource(Res.string.source),
                value = matchedSuffix?.let { "$sourceName • ${localizedDigits(it)}" } ?: sourceName,
                onClick = if (enabled) ({ onPick(PickerType.Source) }) else null
            )
            RecordQuickChoices(
                items = mostUsedSources,
                name = { it.name },
                selected = { it.id == draft.sourceId },
                enabled = enabled
            ) { source -> onUpdate(draft.copy(sourceId = source.id)) }
        }
        RecordGroup(inset = singleReview) {
            if (singleReview) {
                sourceChoice()
                HorizontalDivider(color = surfaceColors.divider)
                val date = localizedDigits(formatCalendarDayAndMonth(draft.timeStamp, LocalCalendarSystem.current))
                val time = localizedDigits(DateUtils.timeOfDay(draft.timeStamp))
                RecordRow(stringResource(Res.string.sms_review_time)) {
                    FintrackLabelMediumText("$date • $time", fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = surfaceColors.divider)
            }
            SmsDraftChoice(
                label = stringResource(Res.string.category),
                value = categoriesById[draft.categoryId]?.name ?: stringResource(Res.string.select_category),
                onClick = if (enabled) ({ onPick(PickerType.Category) }) else null
            )
            RecordQuickChoices(
                items = mostUsedCategories,
                name = { it.name },
                selected = { it.id == draft.categoryId },
                enabled = enabled
            ) { category -> onUpdate(draft.copy(categoryId = category.id)) }

            if (!singleReview) sourceChoice()
        }

        if (singleReview) {
            FintrackCard(
                Modifier.fillMaxWidth(),
                tone = CardTone.Strong,
                padding = 14.dp
            ) {
                FintrackBodyMediumText(
                    stringResource(
                        if (draft.type == TransactionType.INCOME) Res.string.sms_review_deposit_not_posted
                        else Res.string.sms_review_not_posted
                    ),
                    color = surfaceColors.accent
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onEdit,
                enabled = enabled,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                FintrackLabelMediumText(stringResource(Res.string.edit), color = LocalContentColor.current)
            }
            FilledTonalButton(
                onClick = onChangeIgnored,
                enabled = enabled,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = surfaceColors.divider,
                    contentColor = surfaceColors.text
                )
            ) {
                FintrackLabelMediumText(
                    text = stringResource(
                        if (showingIgnored) Res.string.sms_restore_pending else Res.string.notif_action_ignore
                    ),
                    color = LocalContentColor.current
                )
            }
        }
        if (!singleReview) {
            SmsDraftPrimaryAction(draft, isReady, enabled, error != null, docked = false, onClick = onQuickRegister)
        }
    }
}

@Composable
private fun SmsDraftMessage(draft: SmsDraft) {
    var expanded by rememberSaveable(draft.id) { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }) {
        FintrackLabelMediumText(
            stringResource(if (expanded) Res.string.sms_hide_text else Res.string.sms_show_text),
            color = LocalContentColor.current
        )
    }
    if (expanded) SelectionContainer {
        FintrackBodyMediumText(draft.body, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SmsDraftPrimaryAction(
    draft: SmsDraft,
    ready: Boolean,
    enabled: Boolean,
    failed: Boolean,
    docked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when {
        ready && failed -> Res.string.sms_retry
        ready && docked && draft.type == TransactionType.EXPENSE -> Res.string.sms_confirm_expense
        ready && docked && draft.type == TransactionType.INCOME -> Res.string.sms_confirm_income
        ready -> Res.string.notif_action_register
        reviewSmsAmount(draft) != null -> Res.string.sms_review_amount
        else -> Res.string.sms_complete_details
    }
    FintrackButton(
        text = stringResource(label),
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp)
    )
}

@Composable
private fun SmsDraftChoice(label: String, value: String, onClick: (() -> Unit)?) {
    RecordRow(label = label, onClick = onClick, required = true) {
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalFintrackColors.current.text,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Physical action positions are invariant; narrow/large-text headings scroll with the list. */
@Composable
private fun SmsSheetHeader(
    titleInToolbar: Boolean,
    singleReview: Boolean,
    canDelete: Boolean,
    canDismiss: Boolean,
    onDeleteAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val direction = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                OutlinedButton(onClick = onDeleteAll, enabled = canDelete,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    FintrackLabelMediumText(stringResource(Res.string.action_delete_all),
                        color = LocalContentColor.current)
                }
                if (titleInToolbar) SmsSheetHeading(Modifier.weight(1f).padding(horizontal = 8.dp), singleReview)
                else Spacer(Modifier.weight(1f))
            }
            IconButton(onClick = onDismiss, enabled = canDismiss) {
                Icon(Icons.Default.Close, stringResource(Res.string.sms_cancel))
            }
        }
    }
}

@Composable
private fun SmsSheetHeading(modifier: Modifier = Modifier, singleReview: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.Start) {
        FintrackHeadlineSmallText(stringResource(if (singleReview) Res.string.sms_review_title else Res.string.sms_sheet_title),
            fontSize = 18.sp, fontWeight = FontWeight.W700,
            color = MaterialTheme.colorScheme.onBackground)
        if (!singleReview) FintrackLabelSmallText(stringResource(Res.string.sms_sheet_sub),
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
