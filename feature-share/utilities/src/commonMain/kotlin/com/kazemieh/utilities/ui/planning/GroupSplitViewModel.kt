package com.kazemieh.utilities.ui.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.*
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.json.Json
import kotlin.time.Clock

data class SplitDraft(
    val name: String = "", val title: String = "", val amount: String = "", val account: Long? = null,
    val transaction: Long? = null, val payer: Int = 0, val members: List<String> = listOf(""),
    val entries: List<String> = listOf(""), val mode: ShareMode = ShareMode.EQUAL, val member: String = "", val round: Boolean = false
) {
    val preview get() = previewBillShares(amount.toLongOrNull() ?: 0, mode, entries)
    val shares get() = billShares(amount.toLongOrNull() ?: 0, mode, entries, round)
}

data class GroupState(
    val groups: List<GroupBill> = emptyList(), val accounts: List<Source> = emptyList(),
    val people: List<String> = emptyList(), val expenses: List<TransactionWithRelations> = emptyList(),
    val draft: SplitDraft? = null, val detail: Long? = null, val history: Boolean = false,
    val invalid: Boolean = false, val failed: Boolean = false, val currency: String? = null,
    val mostUsedSources: List<Source> = emptyList(), val mostUsedPeople: List<Person> = emptyList(),
    val pageSize: Int = 50, val ready: Boolean = false, val saving: Boolean = false
)

sealed interface SplitEffect { data object SaveFailed : SplitEffect }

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
    private val _effect = Channel<SplitEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()
    private var job: Job? = null

    init {
        observe(50)
        ledger.observeMostUsedSources(5)
            .onEach { sources -> _state.update { it.copy(mostUsedSources = sources) } }
            .launchIn(viewModelScope)
        ledger.observeMostUsedPersons(5)
            .onEach { people -> _state.update { it.copy(mostUsedPeople = people) } }
            .launchIn(viewModelScope)
    }

    private fun observe(count: Int) {
        job?.cancel()
        job = viewModelScope.launch {
            combine(ledger.observeSources(), ledger.observePersons(), ledger.observeTransactions(
                TransactionFilterParams(type = TransactionType.EXPENSE.count), PageRequest(count, 0)
            ), ledger.observeGroupBills()) { accounts, people, page, groups ->
                    val items = page.items
                    val legacy = Json.decodeFromString<List<GroupBill>>(preferences.getStringPreference(key, "[]"))
                    val saved = groups + legacy.map { it.copy(id = -it.id) }
                    _state.update { s -> s.copy(groups = saved, accounts = accounts,
                        people = people.map { it.name }, pageSize = count, ready = true,
                        expenses = items.filter { item -> item.transaction.type == TransactionType.EXPENSE && item.transaction.relatedDebtId == null &&
                            saved.none { it.transactionId == item.transaction.id } }) }
                }.catch { _state.update { it.copy(failed = true) } }.collect()
        }
    }

    fun onIntent(intent: SplitIntent) {
        val s = state.value
        if (s.saving) return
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
                val group = GroupBill(Clock.System.now().toEpochMilliseconds() * 1000 + kotlin.random.Random.nextLong(1000), draft.name.trim(), draft.title.trim(),
                    account.currencyCode, account.name, draft.transaction,
                    tx?.timeStamp ?: Clock.System.now().toEpochMilliseconds(), draft.payer, names, shares, sourceId = account.id)
                persist { ledger.saveGroupBill(group) }
            }
            is SplitIntent.Record -> {
                val group = s.groups.firstOrNull { it.id == intent.bill && s.detail == it.id } ?: return
                if (intent.index !in group.outstanding) return
                persist {
                    if (group.sourceId != null) ledger.settleGroupShare(group.id, intent.index)
                    else {
                        // Pre-migration bills never posted money. Preserve their original ledger semantics.
                        val updated = group.copy(received = group.received +
                            (intent.index to Clock.System.now().toEpochMilliseconds()))
                        val legacy = s.groups.filter { it.sourceId == null }.map {
                            (if (it.id == group.id) updated else it).copy(id = -it.id)
                        }
                        preferences.setStringPreference(key, Json.encodeToString(legacy))
                        updated
                    }
                }
            }
        }
    }

    private fun persist(save: suspend () -> GroupBill) {
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                val selected = save()
                _state.update { old ->
                    old.copy(groups = listOf(selected) + old.groups.filterNot { it.id == selected.id },
                        detail = selected.id, draft = null, currency = selected.currency, history = false,
                        saving = false, invalid = false,
                        expenses = old.expenses.filterNot { it.transaction.id == selected.transactionId })
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                _state.update { it.copy(saving = false) }
                _effect.send(SplitEffect.SaveFailed)
            }
        }
    }
}
