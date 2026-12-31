package com.kazemieh.utilities.ui.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.*
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock

@Serializable
data class GroupBill(
    val id: Long, val name: String, val title: String, val currency: String,
    val account: String, val transactionId: Long?, val timestamp: Long,
    val payer: Int, val members: List<String>, val shares: List<Long>,
    val received: Map<Int, Long> = emptyMap()
) {
    val total get() = shares.sum()
    val outstanding get() = members.indices.filter { it != payer && shares[it] > 0 && it !in received }
    val remaining get() = outstanding.sumOf { shares[it] }
    val personalBalance get() = if (payer == 0) remaining else if (0 in outstanding) -shares[0] else 0
}

data class SplitDraft(
    val name: String = "", val title: String = "", val amount: String = "", val account: Long? = null,
    val transaction: Long? = null, val payer: Int = 0, val members: List<String> = listOf(""),
    val entries: List<String> = listOf(""), val mode: ShareMode = ShareMode.EQUAL, val member: String = ""
) {
    val shares get() = billShares(amount.toLongOrNull() ?: 0, mode, entries)
}

data class GroupState(
    val groups: List<GroupBill> = emptyList(), val accounts: List<Source> = emptyList(),
    val people: List<String> = emptyList(), val expenses: List<TransactionWithRelations> = emptyList(),
    val draft: SplitDraft? = null, val detail: Long? = null, val history: Boolean = false,
    val invalid: Boolean = false, val failed: Boolean = false, val currency: String? = null,
    val pageSize: Int = 50, val ready: Boolean = false
)

sealed interface SplitIntent {
    data class Start(val pickExpense: Boolean) : SplitIntent
    data class Edit(val draft: SplitDraft) : SplitIntent
    data class Tab(val history: Boolean) : SplitIntent
    data class Currency(val code: String) : SplitIntent
    data class Show(val id: Long?) : SplitIntent
    data class Record(val bill: Long, val index: Int) : SplitIntent
    data object More : SplitIntent
    data object Save : SplitIntent
}

class GroupSplitViewModel(
    private val ledger: TransactionRepository, private val preferences: PreferenceUseCases
) : ViewModel() {
    private val key = "group_bills_v1"
    private val _state = MutableStateFlow(GroupState())
    val state = _state.asStateFlow()
    private var job: Job? = null

    init { observe(50) }

    private fun observe(count: Int) {
        job?.cancel()
        job = viewModelScope.launch {
            combine(ledger.observeSources(), ledger.observePersons(), ledger.observeTransactions(
                TransactionFilterParams(type = TransactionType.EXPENSE.count), PageRequest(count, 0)
            )) { accounts, people, page -> Triple(accounts, people, page.items) }
                .onEach { (accounts, people, items) ->
                    val saved = Json.decodeFromString<List<GroupBill>>(preferences.getStringPreference(key, "[]"))
                    _state.update { s -> s.copy(groups = saved, accounts = accounts,
                        people = people.map { it.name }, pageSize = count, ready = true,
                        expenses = items.filter { item -> item.transaction.type == TransactionType.EXPENSE &&
                            saved.none { it.transactionId == item.transaction.id } }) }
                }.catch { _state.update { it.copy(failed = true) } }.collect()
        }
    }

    fun onIntent(intent: SplitIntent) {
        val s = state.value
        when (intent) {
            is SplitIntent.Tab -> _state.value = s.copy(history = intent.history)
            is SplitIntent.Currency -> _state.value = s.copy(currency = intent.code)
            is SplitIntent.Show -> _state.value = s.copy(detail = intent.id, draft = null, invalid = false)
            is SplitIntent.Edit -> _state.value = s.copy(draft = intent.draft, invalid = false)
            is SplitIntent.Start -> {
                val tx = s.expenses.firstOrNull()?.takeIf { intent.pickExpense }
                _state.value = s.copy(draft = SplitDraft(
                    title = tx?.let { it.transaction.description?.takeIf(String::isNotBlank) ?: it.category.name }.orEmpty(),
                    transaction = tx?.transaction?.id, amount = tx?.transaction?.amount?.toString().orEmpty(),
                    account = tx?.transaction?.sourceId ?: s.accounts.firstOrNull()?.id))
            }
            SplitIntent.More -> observe(s.pageSize + 50)
            SplitIntent.Save -> {
                val draft = s.draft ?: return
                val shares = draft.shares
                val account = s.accounts.firstOrNull { it.id == draft.account }
                val tx = s.expenses.find { it.transaction.id == draft.transaction }?.transaction
                val names = draft.members.map { it.trim() }
                if (draft.name.isBlank() || draft.title.isBlank() || draft.member.isNotBlank() ||
                    names.drop(1).any(String::isBlank) || names.distinct().size != names.size ||
                    draft.payer !in names.indices || shares == null || shares.size != names.size || account == null ||
                    (draft.transaction != null && (tx == null || tx.amount != draft.amount.toLongOrNull() ||
                        tx.sourceId != account.id || tx.currencyCode != account.currencyCode || draft.payer != 0))) {
                    _state.value = s.copy(invalid = true)
                    return
                }
                val group = GroupBill((s.groups.maxOfOrNull { it.id } ?: 0) + 1, draft.name.trim(), draft.title.trim(),
                    account.currencyCode, account.name, draft.transaction,
                    tx?.timeStamp ?: Clock.System.now().toEpochMilliseconds(), draft.payer, names, shares)
                persist(s, listOf(group) + s.groups, group)
            }
            is SplitIntent.Record -> {
                val group = s.groups.firstOrNull { it.id == intent.bill && s.detail == it.id } ?: return
                if (intent.index !in group.outstanding) return
                val next = group.copy(received = group.received + (intent.index to Clock.System.now().toEpochMilliseconds()))
                persist(s, s.groups.map { if (it.id == next.id) next else it }, next)
            }
        }
    }

    private fun persist(old: GroupState, groups: List<GroupBill>, selected: GroupBill) {
        try {
            val stored = Json.decodeFromString<List<GroupBill>>(preferences.getStringPreference(key, "[]"))
            if (stored != old.groups) {
                observe(old.pageSize)
                return
            }
            preferences.setStringPreference(key, Json.encodeToString(groups))
            _state.value = old.copy(groups = groups, detail = selected.id, draft = null,
                currency = selected.currency, history = false, invalid = false,
                expenses = old.expenses.filterNot { it.transaction.id == selected.transactionId })
        } catch (_: Exception) {
            _state.value = old.copy(failed = true)
        }
    }
}
