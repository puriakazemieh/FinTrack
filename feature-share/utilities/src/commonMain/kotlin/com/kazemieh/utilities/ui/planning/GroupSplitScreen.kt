package com.kazemieh.utilities.ui.planning

import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.kazemieh.domain.usecase.BillShare
import com.kazemieh.common.model.GroupBill
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.domain.usecase.ShareMode
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GroupSplitScreen(vm: GroupSplitViewModel = koinViewModel(), onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val current = state.groups.find { it.id == state.detail }
    val draft = state.draft
    val title = stringResource(Res.string.plan_groups)
    val send = vm::onIntent
    val snackbar = remember { SnackbarHostState() }
    val failed = stringResource(Res.string.plan_failed)
    LaunchedEffect(vm) { vm.effect.collect { snackbar.showSnackbar(failed) } }
    Box(Modifier.fillMaxSize()) {
    key(state.detail, draft != null) {
        when {
            state.failed -> PlanPage(title, onBack) { PlanHint(stringResource(Res.string.plan_error)) }
            !state.ready -> PlanPage(title, onBack) { CircularProgressIndicator() }
            draft != null -> SplitForm(state, draft, send)
            current != null -> BillDetail(current, send)
            else -> PlanPage(title, onBack, stringResource(Res.string.plan_split).takeIf { state.accounts.isNotEmpty() },
                { send(SplitIntent.Start(true)) }) {
                Tabs(listOf(stringResource(Res.string.plan_list), stringResource(Res.string.plan_history)),
                    if (state.history) 1 else 0, { send(SplitIntent.Tab(it == 1)) })
                val currencies = state.groups.map { it.currency }.distinct()
                val currency = state.currency ?: currencies.firstOrNull() ?: LocalCurrency.current.code
                val groups = state.groups.filter { it.currency == currency }
                if (currencies.size > 1) PlanCard {
                    PlanChoice(stringResource(Res.string.plan_currency), currencies, currency,
                        { localizedCurrencyUnit(Currency.valueOf(it)) }) { send(SplitIntent.Currency(it)) }
                }
                val net = runCatching {
                    groups.fold(0L) { sum, bill ->
                        val next = sum + bill.personalBalance
                        require((sum xor next) and (bill.personalBalance xor next) >= 0)
                        next
                    }
                }.getOrNull()
                if (net != null) FinancialSummaryCard(
                    stringResource(if (net < 0) Res.string.plan_owed else Res.string.plan_owing),
                    amountText(net), localizedCurrencyUnit(Currency.valueOf(currency)),
                    titleIcon = { Icon(DesignIcons.Users, null, tint = LocalFintrackColors.current.onBalance) })
                else PlanHint(stringResource(Res.string.plan_error))
                if (state.accounts.isEmpty()) PlanHint(stringResource(Res.string.plan_account_empty))
                if (state.history) {
                    val receipts = groups.flatMap { bill -> bill.received.map { (i, date) -> Triple(bill, i, date) } }
                    if (receipts.isEmpty()) PlanHint()
                    else PlanCard {
                        receipts.sortedByDescending { it.third }.forEach { (bill, i, date) ->
                            PlanRow(bill.name, amountText(bill.shares[i]), bill.members[i].ifBlank {
                                stringResource(Res.string.plan_me) } + " • " + planDate(date)) { send(SplitIntent.Show(bill.id)) }
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        FintrackTitleMediumText(stringResource(Res.string.plan_my_groups), Modifier.weight(1f))
                        if (state.accounts.isNotEmpty()) TextButton(onClick = { send(SplitIntent.Start(false)) }) {
                            Text(stringResource(Res.string.plan_new_group))
                        }
                    }
                    if (groups.isEmpty()) PlanHint()
                    else {
                        PlanCard {
                            groups.forEach { group ->
                                PlanRow(group.name, amountText(group.personalBalance),
                                    localizedInteger(group.members.size) + " • " + if (group.outstanding.isEmpty())
                                        stringResource(Res.string.plan_paid) else planDate(group.timestamp)) {
                                    send(SplitIntent.Show(group.id))
                                }
                            }
                        }
                        FintrackTitleMediumText(stringResource(Res.string.plan_last))
                        val last = groups.maxBy { it.timestamp }
                        PlanCard {
                            PlanRow(last.title, amountText(last.total), last.members[last.payer].ifBlank {
                                stringResource(Res.string.plan_me) }) { send(SplitIntent.Show(last.id)) }
                        }
                    }
                }
                PlanHint(stringResource(Res.string.plan_tracking))
            }
        }
    }
    if (state.saving) CircularProgressIndicator(Modifier.align(Alignment.Center))
    SnackbarHost(snackbar, Modifier.align(Alignment.Center))
    }
}

@Composable
private fun exactShare(part: BillShare): String {
    if (LocalHideBalance.current || part.numerator == 0L) return amountText(part.whole)
    var a = part.numerator
    var b = part.denominator
    while (b != 0L) {
        val remainder = a % b
        a = b
        b = remainder
    }
    val fraction = localizedDigits("${part.numerator / a}/${part.denominator / a}")
    return if (part.whole == 0L) fraction else "\u2066" + amountText(part.whole) + " + " + fraction + "\u2069"
}

@Composable
private fun SplitForm(s: GroupState, draft: SplitDraft, send: (SplitIntent) -> Unit) {
    fun edit(next: SplitDraft) = send(SplitIntent.Edit(next))
    val me = stringResource(Res.string.plan_me)
    val account = s.accounts.find { it.id == draft.account }
    val unit = localizedCurrencyUnit(Currency.valueOf(account?.currencyCode.orEmpty()))
    val names = draft.members.map { it.ifBlank { me } }
    val shares = draft.shares
    val preview = draft.preview
    PlanPage(stringResource(Res.string.plan_share), { send(SplitIntent.Show(null)) },
        stringResource(Res.string.plan_save_shares), { send(SplitIntent.Save) }) {
        if (s.invalid) PlanHint(stringResource(Res.string.plan_invalid))
        if (draft.amount.isNotBlank()) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            FintrackBodyMediumText(draft.title + " • " + unit)
            FintrackDisplayLargeText(amountText(draft.amount.toLongOrNull() ?: 0), color = MaterialTheme.colorScheme.primary)
        }
        PlanCard {
            if (s.groups.isNotEmpty()) PlanChoice<Long?>(stringResource(Res.string.plan_group),
                s.groups.distinctBy { it.name to it.members }.map { it.id }, null, { id ->
                    s.groups.find { it.id == id }?.name ?: stringResource(Res.string.plan_new_group)
                }) { id ->
                val group = s.groups.find { it.id == id }
                if (group != null) edit(draft.copy(name = group.name, members = group.members, payer = 0,
                    entries = List(group.members.size) { "" }, member = ""))
            }
            if (s.expenses.isNotEmpty()) PlanChoice(stringResource(Res.string.plan_expense),
                listOf(null) + s.expenses.map { it.transaction.id }, draft.transaction, { id ->
                    val row = s.expenses.find { it.transaction.id == id }
                    if (row == null) stringResource(Res.string.plan_new)
                    else (row.transaction.description?.takeIf(String::isNotBlank) ?: row.category.name) +
                        " • " + amountText(row.transaction.amount) + " • " + planDate(row.transaction.timeStamp)
                }) { id ->
                val item = s.expenses.find { it.transaction.id == id }
                edit(draft.copy(transaction = id, account = item?.transaction?.sourceId ?: draft.account,
                    amount = item?.transaction?.amount?.toString().orEmpty(), payer = 0,
                    title = item?.transaction?.description?.takeIf(String::isNotBlank) ?: item?.category?.name.orEmpty()))
            }
            if (s.expenses.size + s.groups.count { it.transactionId != null } >= s.pageSize)
                TextButton(onClick = { send(SplitIntent.More) }) { Text(stringResource(Res.string.plan_more)) }
            PlanField(stringResource(Res.string.plan_name), draft.name) { edit(draft.copy(name = it)) }
            PlanField(stringResource(Res.string.plan_title), draft.title) { edit(draft.copy(title = it)) }
            if (draft.transaction == null) {
                PlanField(stringResource(Res.string.plan_amount) + " • " + unit, draft.amount, true) { edit(draft.copy(amount = it)) }
                PlanChoice(stringResource(Res.string.plan_payer), names.indices.toList(), draft.payer,
                    { names[it] }) { edit(draft.copy(payer = it)) }
                PlanChoice(stringResource(Res.string.plan_account), s.accounts.map { it.id }, draft.account,
                    { id -> s.accounts.find { it.id == id }?.name.orEmpty() }) { edit(draft.copy(account = it)) }
                RecordQuickChoices(s.mostUsedSources, { it.name }, { it.id == draft.account }) { source ->
                    edit(draft.copy(account = source.id))
                }
            } else {
                PlanRow(stringResource(Res.string.plan_payer), me)
                PlanRow(stringResource(Res.string.plan_account), account?.name.orEmpty())
            }
        }
        Tabs(listOf(stringResource(Res.string.plan_equal), stringResource(Res.string.plan_percent),
            stringResource(Res.string.plan_custom)), draft.mode.ordinal, {
            edit(draft.copy(mode = ShareMode.entries[it], entries = List(names.size) { "" }))
        })
        PlanCard {
            fun add(name: String) {
                val member = name.trim()
                if (member.isNotBlank() && member !in names) edit(draft.copy(member = "",
                    members = draft.members + member, entries = draft.entries + ""))
            }
            val available = s.people.filter { it !in names }
            if (available.isNotEmpty()) PlanChoice(stringResource(Res.string.plan_people),
                available, "", { it.ifBlank { stringResource(Res.string.plan_choose) } }, ::add)
            RecordQuickChoices(
                items = s.mostUsedPeople.filter { it.name in available },
                name = { it.name }
            ) { add(it.name) }
            PlanField(stringResource(Res.string.plan_member), draft.member) { edit(draft.copy(member = it)) }
            TextButton(onClick = { add(draft.member) }, enabled = draft.member.isNotBlank() && draft.member.trim() !in names) {
                Text(stringResource(Res.string.plan_add))
            }
            if (draft.mode != ShareMode.AMOUNT && names.size > 1) {
                Row(Modifier.fillMaxWidth().toggleable(draft.round, role = Role.Checkbox,
                    onValueChange = { edit(draft.copy(round = it)) }), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = draft.round, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                    FintrackTitleMediumText(stringResource(Res.string.plan_round))
                }
            }
            names.forEachIndexed { index, name ->
                PlanRow(name, shares?.get(index)?.let { amountText(it) }.orEmpty(),
                    stringResource(if (index == draft.payer) Res.string.plan_payer else Res.string.plan_share))
                if (draft.mode != ShareMode.AMOUNT) preview?.get(index)?.let { part ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FintrackBodyMediumText(stringResource(Res.string.plan_actual) + "\n" + exactShare(part), Modifier.weight(1f))
                        FintrackBodyMediumText(stringResource(Res.string.plan_rounded) + "\n" + amountText(part.rounded),
                            Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (draft.mode != ShareMode.EQUAL) PlanField(name + " • " +
                    if (draft.mode == ShareMode.PERCENT) "%" else unit, draft.entries[index], true, amount = draft.mode != ShareMode.PERCENT) { input ->
                    edit(draft.copy(entries = draft.entries.mapIndexed { i, v -> if (i == index) input else v }))
                }
                if (index > 0) TextButton(onClick = {
                    edit(draft.copy(members = draft.members.filterIndexed { i, _ -> i != index },
                        entries = draft.entries.filterIndexed { i, _ -> i != index },
                        payer = when { index == draft.payer -> 0; index < draft.payer -> draft.payer - 1; else -> draft.payer }))
                }) { Text(stringResource(Res.string.plan_remove)) }
            }
        }
        if (shares != null) PlanHint(stringResource(Res.string.plan_mine) + " • " + amountText(shares.first()) + " " + unit)
        else if (preview != null) {
            PlanHint(stringResource(Res.string.plan_exact))
            TextButton(onClick = { edit(draft.copy(mode = ShareMode.AMOUNT,
                entries = preview.map { it.whole.toString() }, round = false)) }) {
                Text(stringResource(Res.string.plan_manual))
            }
        }
        if (s.invalid) PlanHint(stringResource(Res.string.plan_invalid))
    }
}

@Composable
private fun BillDetail(bill: GroupBill, send: (SplitIntent) -> Unit) {
    fun back() = send(SplitIntent.Show(null))
    val settled = bill.outstanding.isEmpty()
    val unit = localizedCurrencyUnit(Currency.valueOf(bill.currency))
    val me = stringResource(Res.string.plan_me)
    fun name(index: Int) = bill.members[index].ifBlank { me }
    var confirm by remember(bill.id) { mutableStateOf<Int?>(null) }
    val next = bill.outstanding.firstOrNull()
    val action = when {
        next == null -> stringResource(Res.string.plan_return)
        next == 0 -> stringResource(Res.string.plan_pay, name(bill.payer))
        bill.payer == 0 -> stringResource(Res.string.plan_receive, name(next))
        else -> stringResource(Res.string.plan_settled_at)
    }
    PlanPage(if (settled) stringResource(Res.string.plan_settle) else bill.name, ::back,
        action, { if (settled) back() else confirm = next }) {
        if (settled) {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(DesignIcons.Check, null, Modifier.size(76.dp)
                    .background(LocalFintrackColors.current.balanceSurface, MaterialTheme.shapes.large).padding(20.dp),
                    tint = LocalFintrackColors.current.onBalance)
                FintrackTitleLargeText(stringResource(Res.string.plan_complete))
                FintrackBodyMediumText(bill.name + " • " + bill.title)
            }
            PlanCard {
                PlanRow(stringResource(Res.string.plan_total), amountText(bill.total), unit)
                PlanRow(stringResource(Res.string.plan_repaid), amountText(bill.total - bill.shares[bill.payer]))
                PlanRow(stringResource(Res.string.plan_final), amountText(bill.shares.first()))
            }
        } else {
            FinancialSummaryCard(stringResource(if (bill.payer == 0) Res.string.plan_owing else Res.string.plan_owed),
                amountText(if (bill.payer == 0) bill.remaining else -bill.personalBalance), unit)
            val repay = bill.total - bill.shares[bill.payer]
            PlanCard {
                PlanRow(stringResource(Res.string.plan_progress), amountText(repay - bill.remaining) + " / " + amountText(repay))
                LinearProgressIndicator(progress = { (repay - bill.remaining).toFloat() / repay }, modifier = Modifier.fillMaxWidth())
            }
        }
        FintrackTitleMediumText(stringResource(if (settled) Res.string.plan_repaid else Res.string.plan_people))
        PlanCard {
            bill.members.indices.filter { !settled || it in bill.received }.forEach { i ->
                val sub = when {
                    i == bill.payer -> stringResource(Res.string.plan_payer)
                    i in bill.outstanding -> stringResource(Res.string.plan_pending)
                    else -> stringResource(Res.string.plan_paid)
                }
                PlanRow(name(i), amountText(bill.shares[i]), sub + " • " + bill.account,
                    if (i in bill.outstanding) ({ confirm = i }) else null)
            }
        }
        PlanHint(stringResource(if (bill.sourceId == null) Res.string.plan_legacy else Res.string.plan_tracking))
    }
    confirm?.let { i ->
        AlertDialog(onDismissRequest = { confirm = null },
            title = { Text(stringResource(Res.string.plan_confirm)) },
            text = { Text(name(i) + " → " + name(bill.payer) + "\n" + amountText(bill.shares[i]) + " " + unit +
                "\n" + stringResource(if (bill.sourceId == null) Res.string.plan_legacy else Res.string.plan_tracking)) },
            confirmButton = { TextButton(onClick = {
                confirm = null
                send(SplitIntent.Record(bill.id, i))
            }) { Text(stringResource(Res.string.plan_confirm)) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(Res.string.cancell_)) } })
    }
}
