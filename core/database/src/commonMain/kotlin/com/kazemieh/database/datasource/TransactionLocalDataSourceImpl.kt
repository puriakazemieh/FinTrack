package com.kazemieh.database.datasource

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.kazemieh.common.model.GroupBill
import kotlinx.serialization.json.Json
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.DebtSettlementResult
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.FixedExpensePostingRequest
import com.kazemieh.common.model.InstallmentPaymentRequest
import com.kazemieh.common.model.SMS_IGNORED_RETENTION_MILLIS
import com.kazemieh.common.model.CategorySum
import com.kazemieh.common.model.Page
import com.kazemieh.common.model.PageRequest
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.balanceImpact
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.data_contract.datasource.TransactionLocalDataSource
import com.kazemieh.database.FinTrackDatabase
import com.kazemieh.database.mapper.toCategory
import com.kazemieh.database.mapper.toDebt
import com.kazemieh.database.mapper.toFixedExpense
import com.kazemieh.database.mapper.toInstallment
import com.kazemieh.database.mapper.toCategorySum
import com.kazemieh.database.mapper.toPerson
import com.kazemieh.database.mapper.toSource
import com.kazemieh.database.mapper.toTag
import com.kazemieh.database.mapper.toTransaction
import com.kazemieh.database.mapper.toTransactionWithRelations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class TransactionLocalDataSourceImpl(
    private val db: FinTrackDatabase,
    private val smsNowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) : TransactionLocalDataSource {

    private val transactionQueries = db.transactionQueries
    private val categoryQueries = db.categoryQueries
    private val sourceQueries = db.sourceQueries
    private val tagQueries = db.tagQueries
    private val personQueries = db.personQueries
    private val transactionTagQueries = db.transactionTagQueries
    private val transactionPersonQueries = db.transactionPersonQueries


    private val bills = db.groupBillQueries

    override fun observeGroupBills(): Flow<List<GroupBill>> =
        bills.allBills().asFlow().mapToList(Dispatchers.Default).map { rows ->
            rows.map { Json.decodeFromString<GroupBill>(it) }
        }

    private suspend fun currentBill(id: Long): GroupBill? =
        bills.billById(id).awaitAsOneOrNull()?.let { Json.decodeFromString<GroupBill>(it) }

    private suspend fun linkedBill(id: Long): GroupBill? =
        bills.linkedBill(id).awaitAsOneOrNull()?.let { Json.decodeFromString<GroupBill>(it) }

    private fun validateBill(bill: GroupBill) {
        require(bill.id > 0 && bill.members.size >= 2 && bill.members.size == bill.shares.size)
        require(bill.payer in bill.members.indices && bill.received.keys.all { it in bill.members.indices && it != bill.payer })
        var remaining = Long.MAX_VALUE
        for (amount in bill.shares) {
            require(amount in 0..remaining)
            remaining -= amount
        }
        require(remaining < Long.MAX_VALUE)
    }

    // Backup balances already include payments. Restoring a bill must never replay them.
    override suspend fun restoreGroupBill(bill: GroupBill) {
        validateBill(bill)
        val sourceId = requireNotNull(bill.sourceId)
        val current = currentBill(bill.id)
        if (current == null) {
            bills.insertBill(bill.id, bill.transactionId, sourceId, Json.encodeToString(bill), bill.updatedAt)
        } else if (current.updatedAt < bill.updatedAt) {
            require(current.members == bill.members && current.payer == bill.payer)
            // A newer backup can include a source merge or currency conversion.
            if (current.sourceId != sourceId) {
                bills.moveBill(sourceId, Json.encodeToString(bill), bill.updatedAt, bill.id)
            }
            bills.updateBill(Json.encodeToString(bill), bill.updatedAt, bill.transactionId, bill.id)
        }
    }

    private suspend fun adjustGroupAccount(bill: GroupBill, delta: Long, now: Long) {
        val id = requireNotNull(bill.sourceId)
        val source = requireNotNull(sourceQueries.getSourceById(id).awaitAsOneOrNull())
        require(source.syncStatus != 2L && source.currencyCode == bill.currency)
        require(if (delta >= 0) source.balance <= Long.MAX_VALUE - delta else source.balance >= Long.MIN_VALUE - delta)
        if (delta != 0L) sourceQueries.adjustBalance(delta, now, 1, id)
    }

    private suspend fun postOwnShare(bill: GroupBill, now: Long): Long {
        val category = requireNotNull(categoryQueries.getFirstByType(2L).awaitAsOneOrNull())
        val row = Transaction(id = 0, amount = bill.shares.first(), categoryId = category.id,
            sourceId = requireNotNull(bill.sourceId), description = bill.title, currencyCode = bill.currency,
            timeStamp = now, type = TransactionType.EXPENSE)
        return insertTransactionWithBalance(row, emptyList(), emptyList(), emptyMap())
    }

    override suspend fun saveGroupBill(bill: GroupBill): GroupBill = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            validateBill(bill)
            require(bill.received.isEmpty() && currentBill(bill.id) == null)
            val now = Clock.System.now().toEpochMilliseconds()
            val sourceId = requireNotNull(bill.sourceId)
            val existing = bill.transactionId
            adjustGroupAccount(bill, if (existing == null && bill.payer == 0) -bill.total else 0L, now)
            val linked = when {
                existing != null -> {
                    val tx = requireNotNull(transactionQueries.getTransactionById(existing).awaitAsOneOrNull())
                    require(bill.payer == 0 && tx.type == 2L && tx.syncStatus != 2L && tx.relatedDebtId == null)
                    require(tx.sourceId == sourceId && tx.currencyCode == bill.currency && tx.amount == bill.total)
                    require(tx.timeStamp == bill.timestamp && linkedBill(existing) == null)
                    // The full cash payment was already applied at transaction creation.
                    bills.applyPersonalShare(bill.shares.first(), now, existing)
                    existing
                }
                bill.payer == 0 -> postOwnShare(bill, now)
                else -> null
            }
            val saved = bill.copy(transactionId = linked, updatedAt = now)
            bills.insertBill(saved.id, linked, sourceId, Json.encodeToString(saved), now)
            saved
        }
    }

    override suspend fun settleGroupShare(id: Long, member: Int): GroupBill = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val bill = requireNotNull(currentBill(id))
            if (member in bill.received) return@transactionWithResult bill
            require(member in bill.outstanding)
            val now = maxOf(Clock.System.now().toEpochMilliseconds(), bill.updatedAt + 1)
            val amount = bill.shares[member]
            // A reimbursement is a balance adjustment, never income.
            val linked = when {
                bill.payer == 0 -> {
                    val tx = requireNotNull(transactionQueries.getTransactionById(requireNotNull(bill.transactionId)).awaitAsOneOrNull())
                    require(tx.syncStatus != 2L && tx.amount == bill.shares.first() && tx.sourceId == bill.sourceId)
                    adjustGroupAccount(bill, amount, now)
                    bill.transactionId
                }
                member == 0 -> {
                    adjustGroupAccount(bill, -amount, now)
                    postOwnShare(bill, now)
                }
                else -> bill.transactionId
            }
            val saved = bill.copy(transactionId = linked, updatedAt = now, received = bill.received + (member to now))
            bills.updateBill(Json.encodeToString(saved), now, linked, id)
            saved
        }
    }

    override fun observeTransactions(
        transactionFilterParams: TransactionFilterParams,
        request: PageRequest
    ): Flow<Page<TransactionWithRelations>> {
        val categoryIds = transactionFilterParams.categories.mapNotNull { it.id }
        val sourceIds = transactionFilterParams.sources.mapNotNull { it.id }
        val tagIds = transactionFilterParams.tags.mapNotNull { it.id }
        val personIds = transactionFilterParams.persons.mapNotNull { it.id }

        return transactionQueries.getAllTransactionsFiltered(
            type = transactionFilterParams.type?.toLong(),
            categoryIds = categoryIds,
            categoryIdsSize = if (transactionFilterParams.isAllCategories) 0 else categoryIds.size.toLong().coerceAtLeast(1),
            sourceIds = sourceIds,
            sourceIdsSize = if (transactionFilterParams.isAllSources) 0 else sourceIds.size.toLong().coerceAtLeast(1),
            tagIds = tagIds,
            tagIdsSize = if (transactionFilterParams.isAllTags) 0 else tagIds.size.toLong().coerceAtLeast(1),
            personIds = personIds,
            personIdsSize = if (transactionFilterParams.isAllPersons) 0 else personIds.size.toLong().coerceAtLeast(1),
            fromTimestamp = transactionFilterParams.fromTimestamp,
            toTimestamp = transactionFilterParams.toTimestamp,
            minAmount = transactionFilterParams.minAmount?.toLong(),
            maxAmount = transactionFilterParams.maxAmount?.toLong(),
            query = transactionFilterParams.query,
            limit = request.limit.toLong(),
            offset = request.offset.toLong()
        )
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { results ->
                Page(
                    items = results.map { it.toTransactionWithRelations() },
                    request = request
                )
            }
    }

    override fun observeExpenseCategoryTotals(from: Long, until: Long) =
        transactionQueries.observeExpenseCategoryTotals(from, until).asFlow()
            .mapToList(Dispatchers.Default)
            .map { totals ->
                totals.map {
                    com.kazemieh.common.model.ExpenseCategoryTotal(
                        it.categoryId, it.name, it.iconId.toInt(), it.colorId.toInt(), it.currencyCode, it.amount ?: 0L
                    )
                }
            }

    override fun observeCategorySums(transactionFilterParams: TransactionFilterParams): Flow<List<CategorySum>> {
        val categoryIds = transactionFilterParams.categories.mapNotNull { it.id }
        val sourceIds = transactionFilterParams.sources.mapNotNull { it.id }
        val tagIds = transactionFilterParams.tags.mapNotNull { it.id }
        val personIds = transactionFilterParams.persons.mapNotNull { it.id }

        return transactionQueries.observeCategorySumsByFilter(
            type = transactionFilterParams.type?.toLong(),
            categoryIds = categoryIds,
            categoryIdsSize = if (transactionFilterParams.isAllCategories) 0 else categoryIds.size.toLong().coerceAtLeast(1),
            sourceIds = sourceIds,
            sourceIdsSize = if (transactionFilterParams.isAllSources) 0 else sourceIds.size.toLong().coerceAtLeast(1),
            tagIds = tagIds,
            tagIdsSize = if (transactionFilterParams.isAllTags) 0 else tagIds.size.toLong().coerceAtLeast(1),
            personIds = personIds,
            personIdsSize = if (transactionFilterParams.isAllPersons) 0 else personIds.size.toLong().coerceAtLeast(1),
            fromTimestamp = transactionFilterParams.fromTimestamp,
            toTimestamp = transactionFilterParams.toTimestamp,
            minAmount = transactionFilterParams.minAmount?.toLong(),
            maxAmount = transactionFilterParams.maxAmount?.toLong(),
            query = transactionFilterParams.query
        )
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { row -> row.toCategorySum() } }
    }

    override suspend fun addCategory(category: Category): Long = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val now = Clock.System.now().toEpochMilliseconds()
            categoryQueries.addCategory(
                name = category.name,
                description = category.description,
                type = category.type.count.toLong(),
                colorId = category.colorId.toLong(),
                iconId = category.iconId.toLong(),
                position = category.position.toLong(),
                parentId = category.parentId,
                updatedAt = now,
                syncStatus = 1,
                isDefault = if (category.isDefault) 1L else 0L
            )
            categoryQueries.lastInsertRowId().awaitAsOne()
        }
    }

    override suspend fun setDefaultCategory(id: Long): Boolean = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val category = categoryQueries.getCategoryById(id).awaitAsOneOrNull()
            if (category == null || category.syncStatus == 2L) return@transactionWithResult false
            categoryQueries.setDefaultCategoryById(id = id, type = category.type,
                parentId = category.parentId, updatedAt = Clock.System.now().toEpochMilliseconds())
            true
        }
    }

    override suspend fun updateCategory(category: Category): Int =
        withContext(Dispatchers.Default) {
            val now = Clock.System.now().toEpochMilliseconds()
            val id = category.id ?: throw IllegalArgumentException("Category ID cannot be null")
            db.transactionWithResult {
                val current = categoryQueries.getCategoryById(id).awaitAsOneOrNull()
                if (current == null || current.syncStatus == 2L) return@transactionWithResult 0
                if (category.isDefault) {
                    categoryQueries.clearDefaultCategory(
                        updatedAt = now,
                        syncStatus = 1,
                        type = category.type.count.toLong(),
                        parentId = category.parentId,
                        id = id
                    )
                }
                categoryQueries.updateCategory(
                    name = category.name,
                    description = category.description,
                    type = category.type.count.toLong(),
                    colorId = category.colorId.toLong(),
                    iconId = category.iconId.toLong(),
                    position = category.position.toLong(),
                    parentId = category.parentId,
                    updatedAt = now,
                    syncStatus = 1,
                    isDefault = if (category.isDefault) 1L else 0L,
                    id = id
                )
                1
            }
        }

    override suspend fun setDefaultSource(id: Long): Boolean = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val source = sourceQueries.getSourceById(id).awaitAsOneOrNull()
            if (source == null || source.syncStatus == 2L) return@transactionWithResult false
            sourceQueries.setDefaultSourceById(id = id, updatedAt = Clock.System.now().toEpochMilliseconds())
            true
        }
    }

    override suspend fun updateSource(source: Source): Int =
        updateSource(requireNotNull(source.id)) { source }

    override suspend fun updateSource(id: Long, transform: (Source) -> Source): Int = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val current = sourceQueries.getSourceById(id).awaitAsOneOrNull()
            if (current == null || current.syncStatus == 2L) return@transactionWithResult 0
            val source = transform(current.toSource())
            val now = Clock.System.now().toEpochMilliseconds()
            if (source.isDefault) {
                sourceQueries.clearDefaultSource(updatedAt = now, syncStatus = 1, id = id)
            }
            sourceQueries.updateSource(
                name = source.name,
                balance = source.balance.toLong(),
                cardNumber = source.cardNumber,
                description = source.description,
                type = source.type.toLong(),
                colorId = source.colorId.toLong(),
                iconId = source.iconId.toLong(),
                shabaNumber = source.shabaNumber,
                accountNumber = source.accountNumber,
                cvv2 = source.cvv2,
                expirationMonth = source.expirationMonth,
                expirationYear = source.expirationYear,
                branchCode = source.branchCode,
                branchName = source.branchName,
                position = source.position.toLong(),
                updatedAt = now,
                syncStatus = 1,
                currencyCode = source.currencyCode,
                isDefault = if (source.isDefault) 1L else 0L,
                smsSender = source.smsSender,
                id = id
            )
            1
        }
    }

    override suspend fun updateTag(tag: Tag): Int = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val id = tag.id ?: return@transactionWithResult 0
            if (tagQueries.getTagById(id).awaitAsOneOrNull() == null) return@transactionWithResult 0
            val now = Clock.System.now().toEpochMilliseconds()
            tagQueries.updateTag(
                name = tag.name,
                description = tag.description,
                colorId = tag.colorId.toLong(),
                iconId = tag.iconId.toLong(),
                position = tag.position.toLong(),
                updatedAt = now,
                syncStatus = 1,
                id = id
            )
            1
        }
    }

    override suspend fun updatePerson(person: Person): Int = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val id = person.id ?: return@transactionWithResult 0
            if (personQueries.getPersonById(id).awaitAsOneOrNull() == null) return@transactionWithResult 0
            val now = Clock.System.now().toEpochMilliseconds()
            personQueries.updatePerson(
                name = person.name,
                description = person.description,
                phone = person.phone,
                relationship = person.relationship,
                iconId = person.iconId?.toLong(),
                colorId = person.colorId?.toLong(),
                position = person.position.toLong(),
                updatedAt = now,
                syncStatus = 1,
                id = id
            )
            1
        }
    }

    override suspend fun deleteCategory(category: Category, moveCategory: Category?) =
        withContext(Dispatchers.Default) {
            require(!category.isDefault) { "Default categories cannot be deleted" }
            db.transaction {
                val fromId = requireNotNull(category.id)
                val fromRow = categoryQueries.getCategoryById(fromId).awaitAsOneOrNull()
                if (fromRow == null || fromRow.syncStatus == 2L) return@transaction
                require(fromRow.isDefault != 1L) { "Default categories cannot be deleted" }

                val toId = moveCategory?.id
                val now = Clock.System.now().toEpochMilliseconds()

                if (toId != null) {
                    require(toId != fromId) { "Cannot move transactions to the same category" }
                    val toRow = categoryQueries.getCategoryById(toId).awaitAsOneOrNull()
                    require(toRow != null && toRow.syncStatus != 2L) { "Target category not found" }

                    transactionQueries.moveTransactionsCategory(
                        categoryId = toId,
                        updatedAt = now,
                        syncStatus = 1,
                        categoryId_ = fromId
                    )
                    db.fixedExpenseQueries.moveFixedExpensesCategory(toId, now, fromId)
                    db.installmentQueries.moveInstallmentsCategory(toId, now, fromId)
                    db.debtQueries.moveDebtsCategory(toId, now, fromId)
                    db.checkQueries.moveChecksCategory(toId, now, fromId)
                    db.smsDraftQueries.moveSmsDraftsCategory(toId, fromId)
                    db.shoppingQueries.moveShoppingCategory(toId, now, fromId)

                    val budgetsToMove = db.budgetQueries
                        .getActiveBudgetsByCategoryId(fromId)
                        .awaitAsList()
                    budgetsToMove.forEach { budgetRow ->
                        val collision = db.budgetQueries.findDuplicateBudget(
                            categoryId = toId,
                            period = budgetRow.period,
                            startAt = budgetRow.startAt,
                            excludeId = budgetRow.id
                        ).awaitAsOneOrNull()
                        if (collision != null) {
                            db.budgetQueries.deleteBudget(now, budgetRow.id)
                        } else {
                            db.budgetQueries.moveBudgetCategory(toId, now, budgetRow.id)
                        }
                    }
                } else {
                    val affectedTransactions = transactionQueries
                        .getActiveTransactionsByCategoryId(fromId)
                        .awaitAsList()
                    val deltas = mutableMapOf<Long, Long>()
                    affectedTransactions.forEach { row ->
                        linkedBill(row.id)?.let { bill ->
                            if (bill.payer == 0) adjustGroupAccount(bill, bill.remaining, now)
                            bills.removeBill(row.id)
                        }
                        transactionQueries.deleteTransaction(now, row.id)
                        row.toTransaction().balanceImpact().forEach { (sid, delta) ->
                            deltas[sid] = (deltas[sid] ?: 0L) - delta
                        }
                    }
                    deltas.forEach { (sid, delta) ->
                        if (delta != 0L) {
                            sourceQueries.adjustBalance(delta, now, 1, sid)
                        }
                    }
                    db.fixedExpenseQueries.nullifyFixedExpensesCategory(now, fromId)
                    db.debtQueries.nullifyDebtsCategory(now, fromId)
                    db.checkQueries.nullifyChecksCategory(now, fromId)
                    db.budgetQueries.deleteBudgetsByCategoryId(now, fromId)
                    db.smsDraftQueries.nullifySmsDraftsCategory(fromId)
                }

                categoryQueries.insertTransferCategoryIfMissing(now)
                categoryQueries.deleteCategory(now, fromId)
            }
        }

    override suspend fun deleteTag(deleteTag: Tag, moveTag: Tag?) =
        withContext(Dispatchers.Default) {
            db.transaction {
                val fromId = requireNotNull(deleteTag.id)
                if (tagQueries.getTagById(fromId).awaitAsOneOrNull() == null) return@transaction
                val toId = moveTag?.id
                val now = Clock.System.now().toEpochMilliseconds()

                if (toId != null) {
                    require(toId != fromId && tagQueries.getTagById(toId).awaitAsOneOrNull() != null)
                }
                transactionQueries.markChangedByTag(now, fromId)
                db.fixedExpenseQueries.markChangedByTag(now, fromId)
                db.installmentQueries.markChangedByTag(now, fromId)
                db.debtQueries.markChangedByTag(now, fromId)
                db.noteQueries.markChangedByTag(now, fromId)
                db.shoppingQueries.markChangedByTag(now, fromId)

                if (toId != null) {
                    transactionTagQueries.copyTagRefs(fromTagId = fromId, toTagId = toId)
                    db.fixedExpenseTagQueries.copyTagRefs(toId, fromId)
                    db.installmentTagQueries.copyTagRefs(toId, fromId)
                    db.debtTagQueries.copyTagRefs(toId, fromId)
                    db.noteTagQueries.copyTagRefs(toId, fromId)
                    db.shoppingQueries.copyTagRefs(toId, fromId)
                }
                transactionTagQueries.deleteTagRefs(fromId)
                db.fixedExpenseTagQueries.deleteTagRefs(fromId)
                db.installmentTagQueries.deleteTagRefs(fromId)
                db.debtTagQueries.deleteTagRefs(fromId)
                db.noteTagQueries.deleteTagRefs(fromId)
                db.shoppingQueries.deleteTagRefs(fromId)
                tagQueries.deleteTag(now, fromId)
            }
        }

    override suspend fun deletePerson(deletePerson: Person, movePerson: Person?) =
        withContext(Dispatchers.Default) {
            db.transaction {
                val fromId = requireNotNull(deletePerson.id)
                if (personQueries.getPersonById(fromId).awaitAsOneOrNull() == null) return@transaction
                val toId = movePerson?.id
                val now = Clock.System.now().toEpochMilliseconds()

                if (toId != null) {
                    require(toId != fromId && personQueries.getPersonById(toId).awaitAsOneOrNull() != null)
                }
                transactionQueries.markChangedByPerson(now, fromId)
                db.fixedExpenseQueries.markChangedByPerson(now, fromId)
                db.installmentQueries.markChangedByPerson(now, fromId)

                if (toId != null) {
                    transactionPersonQueries.copyPersonRefs(fromPersonId = fromId, toPersonId = toId)
                    db.fixedExpensePersonQueries.copyPersonRefs(toId, fromId)
                    db.installmentPersonQueries.copyPersonRefs(toId, fromId)
                    db.checkQueries.moveChecksPerson(toId, now, fromId)
                    db.debtQueries.moveDebtsPerson(toId, now, fromId)
                }

                transactionPersonQueries.deletePersonRefs(fromId)
                db.fixedExpensePersonQueries.deletePersonRefs(fromId)
                db.installmentPersonQueries.deletePersonRefs(fromId)
                personQueries.deletePerson(now, fromId)
            }
        }

    override suspend fun deleteSource(deleteSource: Source, moveSource: Source?) =
        withContext(Dispatchers.Default) {
            require(!deleteSource.isDefault) { "Default sources cannot be deleted" }
            db.transaction {
                val fromId = requireNotNull(deleteSource.id)
                val fromRow = sourceQueries.getSourceById(fromId).awaitAsOneOrNull()
                if (fromRow == null || fromRow.syncStatus == 2L) return@transaction
                require(fromRow.isDefault != 1L) { "Default sources cannot be deleted" }

                val toId = moveSource?.id
                val now = Clock.System.now().toEpochMilliseconds()

                if (toId != null) {
                    require(toId != fromId) { "Cannot move transactions to the same source" }
                    val toRow = sourceQueries.getSourceById(toId).awaitAsOneOrNull()
                    require(toRow != null && toRow.syncStatus != 2L) { "Target source not found" }
                    require(fromRow.currencyCode == toRow.currencyCode) {
                        "Cannot move transactions across different currencies"
                    }

                    bills.billsForSource(fromId).awaitAsList().forEach { payload ->
                        val updated = Json.decodeFromString<GroupBill>(payload).copy(
                            sourceId = toId, account = toRow.name, updatedAt = now)
                        bills.moveBill(toId, Json.encodeToString(updated), now, updated.id)
                    }
                    transactionQueries.moveTransactionsSource(
                        sourceId = toId,
                        updatedAt = now,
                        syncStatus = 1,
                        sourceId_ = fromId
                    )
                    transactionQueries.moveTransactionsSourceEnd(
                        sourceEndId = toId,
                        updatedAt = now,
                        syncStatus = 1,
                        sourceEndId_ = fromId
                    )
                    if (fromRow.balance != 0L) {
                        sourceQueries.adjustBalance(fromRow.balance, now, 1, toId)
                    }

                    db.fixedExpenseQueries.moveFixedExpensesSource(toId, now, fromId)
                    db.installmentQueries.moveInstallmentsSource(toId, now, fromId)
                    db.debtQueries.moveDebtsSource(toId, now, fromId)
                    db.checkQueries.moveChecksSource(toId, now, fromId)
                    db.budgetQueries.moveBudgetsSource(toId, now, fromId)
                    db.smsDraftQueries.moveSmsDraftsSource(toId, fromId)
                } else {
                    val affectedTransactions = transactionQueries
                        .getActiveTransactionsBySourceId(fromId)
                        .awaitAsList()
                    val survivingDeltas = mutableMapOf<Long, Long>()
                    affectedTransactions.forEach { row ->
                        if (row.sourceId == fromId) {
                            transactionQueries.deleteTransaction(now, row.id)
                            row.toTransaction().balanceImpact().forEach { (sid, delta) ->
                                if (sid != fromId) {
                                    survivingDeltas[sid] = (survivingDeltas[sid] ?: 0L) - delta
                                }
                            }
                        }
                    }
                    survivingDeltas.forEach { (sid, delta) ->
                        if (delta != 0L) {
                            sourceQueries.adjustBalance(delta, now, 1, sid)
                        }
                    }
                    bills.removeSourceBills(fromId)
                    transactionQueries.nullifySourceEnd(now, 1, fromId)
                    db.fixedExpenseQueries.nullifyFixedExpensesSource(now, fromId)
                    db.debtQueries.nullifyDebtsSource(now, fromId)
                    db.checkQueries.nullifyChecksSource(now, fromId)
                    db.budgetQueries.nullifyBudgetsSource(now, fromId)
                    db.smsDraftQueries.nullifySmsDraftsSource(fromId)
                }

                sourceQueries.deleteSource(now, fromId)
            }
        }

    override suspend fun addSource(source: Source): Long = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val now = Clock.System.now().toEpochMilliseconds()
            sourceQueries.addSource(
                name = source.name,
                balance = source.balance.toLong(),
                cardNumber = source.cardNumber,
                description = source.description,
                type = source.type.toLong(),
                colorId = source.colorId.toLong(),
                iconId = source.iconId.toLong(),
                shabaNumber = source.shabaNumber,
                accountNumber = source.accountNumber,
                cvv2 = source.cvv2,
                expirationMonth = source.expirationMonth,
                expirationYear = source.expirationYear,
                branchCode = source.branchCode,
                branchName = source.branchName,
                position = source.position.toLong(),
                updatedAt = now,
                syncStatus = 1,
                currencyCode = source.currencyCode,
                isDefault = if (source.isDefault) 1L else 0L,
                smsSender = source.smsSender
            )
            sourceQueries.lastInsertRowId().awaitAsOne()
        }
    }

    override suspend fun addTag(tag: Tag): Long = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val now = Clock.System.now().toEpochMilliseconds()
            tagQueries.addTag(
                name = tag.name,
                description = tag.description,
                colorId = tag.colorId.toLong(),
                iconId = tag.iconId.toLong(),
                position = tag.position.toLong(),
                updatedAt = now,
                syncStatus = 1
            )
            tagQueries.lastInsertRowId().awaitAsOne()
        }
    }

    override fun observeCategories(type: TransactionType?, parentId: Long?): Flow<List<Category>> {
        val count = if (type == TransactionType.ALL) null else type?.count?.toLong()
        return categoryQueries.observeCategories(count, parentId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toCategory() } }
    }

    override fun observeCategoriesFlat(type: TransactionType?): Flow<List<Category>> {
        val count = if (type == TransactionType.ALL) null else type?.count?.toLong()
        return categoryQueries.observeCategoriesFlat(count)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toCategory() } }
    }

    override suspend fun getCategoryById(id: Long): Category? = withContext(Dispatchers.Default) {
        categoryQueries.getCategoryById(id)
            .awaitAsOneOrNull()
            ?.toCategory()
    }

    override suspend fun getPersonById(id: Long): Person? = withContext(Dispatchers.Default) {
        personQueries.getPersonById(id)
            .awaitAsOneOrNull()
            ?.toPerson()
    }

    override fun observeSources(): Flow<List<Source>> {
        return sourceQueries.observeSources()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { s -> s.toSource() } }
    }

    override fun observeSource(sourceId: Long): Flow<Source?> {
        return sourceQueries.observeSourceById(sourceId)
            .asFlow()
            .mapToOneOrNull(Dispatchers.Default)
            .map { it?.toSource() }
    }

    override suspend fun getSourceById(id: Long): Source? = withContext(Dispatchers.Default) {
        sourceQueries.getSourceById(id)
            .awaitAsOneOrNull()
            ?.toSource()
    }

    override fun observeTags(): Flow<List<Tag>> {
        return tagQueries.observeTags()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { t -> t.toTag() } }
    }

    override suspend fun getTagById(id: Long): Tag? = withContext(Dispatchers.Default) {
        tagQueries.getTagById(id)
            .awaitAsOneOrNull()
            ?.toTag()
    }

    override suspend fun adjustSourceBalance(id: Long, delta: Int): Unit =
        withContext(Dispatchers.Default) {
            val now = Clock.System.now().toEpochMilliseconds()
            sourceQueries.adjustBalance(delta.toLong(), now, 1, id)
        }

    override suspend fun getDefaultCategory(type: TransactionType): Category =
        withContext(Dispatchers.Default) {
            categoryQueries.getFirstByType(type.count.toLong())
                .awaitAsOne()
                .toCategory()
        }

    override suspend fun getTransferCategory(): Category =
        withContext(Dispatchers.Default) {
            db.transactionWithResult {
                val now = Clock.System.now().toEpochMilliseconds()
                var transfer = categoryQueries.getTransferCategoryOrNull()
                    .awaitAsOneOrNull()
                    ?.toCategory()

                if (transfer == null) {
                    categoryQueries.createTransferCategory(now)
                    transfer = categoryQueries.getTransferCategoryOrNull()
                        .awaitAsOne()
                        .toCategory()
                }

                transfer
            }
        }

    override suspend fun getSourceByIdentifier(identifier: String): Source? = withContext(Dispatchers.Default) {
        sourceQueries.getSourceByIdentifier(identifier)
            .awaitAsOneOrNull()
            ?.toSource()
    }

    override suspend fun getDefaultSource(): Source? =
        withContext(Dispatchers.Default) {
            sourceQueries.getDefaultSource()
                .awaitAsOneOrNull()
                ?.toSource()
        }

    override suspend fun addPerson(person: Person): Long =
        withContext(Dispatchers.Default) {
            db.transactionWithResult {
                val now = Clock.System.now().toEpochMilliseconds()
                personQueries.addPerson(
                    name = person.name,
                    description = person.description,
                    phone = person.phone,
                    relationship = person.relationship,
                    iconId = person.iconId?.toLong(),
                    colorId = person.colorId?.toLong(),
                    position = person.position.toLong(),
                    updatedAt = now,
                    syncStatus = 1
                )
                personQueries.lastInsertRowId().awaitAsOne()
            }
        }

    override fun observePersons(): Flow<List<Person>> {
        return personQueries.observePersons()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { p -> p.toPerson() } }
    }

    override fun observeMostUsedCategories(type: TransactionType?, limit: Long): Flow<List<Category>> {
        return categoryQueries.getMostUsedCategories(type?.count?.toLong(), limit)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toCategory() } }
    }

    override fun observeMostUsedSources(limit: Long): Flow<List<Source>> {
        return sourceQueries.getMostUsedSources(limit)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { s -> s.toSource() } }
    }

    override fun observeMostUsedTags(limit: Long): Flow<List<Tag>> {
        return tagQueries.getMostUsedTags(limit)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { t -> t.toTag() } }
    }

    override fun observeMostUsedPersons(limit: Long): Flow<List<Person>> {
        return personQueries.getMostUsedPersons(limit)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { p -> p.toPerson() } }
    }

    override fun searchCategories(query: String): Flow<List<Category>> {
        return categoryQueries.searchCategories(query)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { c -> c.toCategory() } }
    }

    override fun searchSources(query: String): Flow<List<Source>> {
        return sourceQueries.searchSources(query)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { s -> s.toSource() } }
    }

    override fun searchPersons(query: String): Flow<List<Person>> {
        return personQueries.searchPersons(query)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { p -> p.toPerson() } }
    }

    override fun searchTags(query: String): Flow<List<Tag>> {
        return tagQueries.searchTags(query)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { it.map { t -> t.toTag() } }
    }

    override suspend fun updateCategoryPosition(id: Long, position: Int) {
        val now = Clock.System.now().toEpochMilliseconds()
        categoryQueries.updateCategoryPosition(position.toLong(), now, 1, id)
    }

    override suspend fun updateSourcePosition(id: Long, position: Int) {
        val now = Clock.System.now().toEpochMilliseconds()
        sourceQueries.updateSourcePosition(position.toLong(), now, 1, id)
    }

    override suspend fun updateTagPosition(id: Long, position: Int) {
        val now = Clock.System.now().toEpochMilliseconds()
        tagQueries.updateTagPosition(position.toLong(), now, 1, id)
    }

    override suspend fun updatePersonPosition(id: Long, position: Int) {
        val now = Clock.System.now().toEpochMilliseconds()
        personQueries.updatePersonPosition(position.toLong(), now, 1, id)
    }

    override suspend fun getTransactionAmountRange(): Pair<Long, Long> = withContext(Dispatchers.Default) {
        val row = transactionQueries.getTransactionAmountRange().awaitAsOne()
        Pair(row.MIN ?: 0L, row.MAX ?: 1_000_000L)
    }

    override suspend fun getTransactionCount(): Long = withContext(Dispatchers.Default) {
        transactionQueries.getTransactionCount().awaitAsOne()
    }

    override suspend fun getAllTransactions(): List<Transaction> = withContext(Dispatchers.Default) {
        transactionQueries.getAllTransactions()
            .awaitAsList()
            .map { it.toTransaction() }
    }

    override suspend fun insertFullTransaction(transaction: Transaction) {
        withContext(Dispatchers.Default) {
            db.transaction {
                if (transactionQueries.transactionExistsIncludingDeleted(transaction.id).awaitAsOne() > 0L) {
                    transactionQueries.updateTransaction(
                        amount = transaction.amount.toLong(),
                        amountTransfer = transaction.amountTransfer.toLong(),
                        categoryId = transaction.categoryId,
                        sourceId = transaction.sourceId,
                        sourceEndId = transaction.sourceEndId,
                        relatedDebtId = transaction.relatedDebtId,
                        description = transaction.description,
                        photoPath = transaction.photoPath,
                        timeStamp = transaction.timeStamp,
                        type = transaction.type.count.toLong(),
                        updatedAt = transaction.updatedAt,
                        syncStatus = transaction.syncStatus.value.toLong(),
                        currencyCode = transaction.currencyCode,
                        id = transaction.id
                    )
                } else {
                    transactionQueries.insertFullTransaction(
                        id = transaction.id,
                        amount = transaction.amount.toLong(),
                        amountTransfer = transaction.amountTransfer.toLong(),
                        categoryId = transaction.categoryId,
                        sourceId = transaction.sourceId,
                        sourceEndId = transaction.sourceEndId,
                        relatedDebtId = transaction.relatedDebtId,
                        description = transaction.description,
                        photoPath = transaction.photoPath,
                        timeStamp = transaction.timeStamp,
                        type = transaction.type.count.toLong(),
                        updatedAt = transaction.updatedAt,
                        syncStatus = transaction.syncStatus.value.toLong(),
                        currencyCode = transaction.currencyCode
                    )
                }
            }
        }
    }

    override suspend fun getAllCategories(): List<Category> = withContext(Dispatchers.Default) {
        categoryQueries.observeCategoriesFlat(null).awaitAsList().map { it.toCategory() }
    }

    override suspend fun insertFullCategory(category: Category) {
        withContext(Dispatchers.Default) {
            val id = category.id ?: 0
            db.transaction {
                if (id > 0 && categoryQueries.categoryExistsIncludingDeleted(id).awaitAsOne() > 0L) {
                    categoryQueries.updateCategory(
                        name = category.name,
                        description = category.description,
                        type = category.type.count.toLong(),
                        colorId = category.colorId.toLong(),
                        iconId = category.iconId.toLong(),
                        position = category.position.toLong(),
                        parentId = category.parentId,
                        updatedAt = category.updatedAt,
                        syncStatus = category.syncStatus.value.toLong(),
                        isDefault = if (category.isDefault) 1L else 0L,
                        id = id
                    )
                } else {
                    categoryQueries.insertFullCategory(
                        id = id,
                        name = category.name,
                        description = category.description,
                        type = category.type.count.toLong(),
                        colorId = category.colorId.toLong(),
                        iconId = category.iconId.toLong(),
                        position = category.position.toLong(),
                        parentId = category.parentId,
                        updatedAt = category.updatedAt,
                        syncStatus = category.syncStatus.value.toLong(),
                        isDefault = if (category.isDefault) 1L else 0L
                    )
                }
            }
        }
    }

    override suspend fun getAllSources(): List<Source> = withContext(Dispatchers.Default) {
        sourceQueries.observeSources().awaitAsList().map { it.toSource() }
    }

    override suspend fun insertFullSource(source: Source) {
        withContext(Dispatchers.Default) {
            val id = source.id ?: 0
            db.transaction {
                if (id > 0 && sourceQueries.sourceExistsIncludingDeleted(id).awaitAsOne() > 0L) {
                    sourceQueries.updateSource(
                        name = source.name,
                        balance = source.balance.toLong(),
                        cardNumber = source.cardNumber,
                        description = source.description,
                        type = source.type.toLong(),
                        colorId = source.colorId.toLong(),
                        iconId = source.iconId.toLong(),
                        shabaNumber = source.shabaNumber,
                        accountNumber = source.accountNumber,
                        cvv2 = source.cvv2,
                        expirationMonth = source.expirationMonth,
                        expirationYear = source.expirationYear,
                        branchCode = source.branchCode,
                        branchName = source.branchName,
                        position = source.position.toLong(),
                        updatedAt = source.updatedAt,
                        syncStatus = source.syncStatus.value.toLong(),
                        currencyCode = source.currencyCode,
                        isDefault = if (source.isDefault) 1L else 0L,
                        smsSender = source.smsSender,
                        id = id
                    )
                } else {
                    sourceQueries.insertFullSource(
                        id = id,
                        name = source.name,
                        balance = source.balance.toLong(),
                        cardNumber = source.cardNumber,
                        description = source.description,
                        type = source.type.toLong(),
                        colorId = source.colorId.toLong(),
                        iconId = source.iconId.toLong(),
                        shabaNumber = source.shabaNumber,
                        accountNumber = source.accountNumber,
                        cvv2 = source.cvv2,
                        expirationMonth = source.expirationMonth,
                        expirationYear = source.expirationYear,
                        branchCode = source.branchCode,
                        branchName = source.branchName,
                        position = source.position.toLong(),
                        updatedAt = source.updatedAt,
                        syncStatus = source.syncStatus.value.toLong(),
                        currencyCode = source.currencyCode,
                        isDefault = if (source.isDefault) 1L else 0L,
                        smsSender = source.smsSender
                    )
                }
            }
        }
    }

    override suspend fun getAllTags(): List<Tag> = withContext(Dispatchers.Default) {
        tagQueries.observeTags().awaitAsList().map { it.toTag() }
    }

    override suspend fun insertFullTag(tag: Tag) {
        withContext(Dispatchers.Default) {
            val id = tag.id ?: 0
            db.transaction {
                if (id > 0 && tagQueries.tagExistsIncludingDeleted(id).awaitAsOne() > 0L) {
                    tagQueries.updateTag(
                        name = tag.name,
                        description = tag.description,
                        colorId = tag.colorId.toLong(),
                        iconId = tag.iconId.toLong(),
                        position = tag.position.toLong(),
                        updatedAt = tag.updatedAt,
                        syncStatus = tag.syncStatus.value.toLong(),
                        id = id
                    )
                } else {
                    tagQueries.insertFullTag(
                        id = id,
                        name = tag.name,
                        description = tag.description,
                        colorId = tag.colorId.toLong(),
                        iconId = tag.iconId.toLong(),
                        position = tag.position.toLong(),
                        updatedAt = tag.updatedAt,
                        syncStatus = tag.syncStatus.value.toLong()
                    )
                }
            }
        }
    }

    override suspend fun getAllPersons(): List<Person> = withContext(Dispatchers.Default) {
        personQueries.observePersons().awaitAsList().map { it.toPerson() }
    }

    override suspend fun insertFullPerson(person: Person) {
        withContext(Dispatchers.Default) {
            val id = person.id ?: 0
            db.transaction {
                if (id > 0 && personQueries.personExistsIncludingDeleted(id).awaitAsOne() > 0L) {
                    personQueries.updatePerson(
                        name = person.name,
                        description = person.description,
                        phone = person.phone,
                        relationship = person.relationship,
                        iconId = person.iconId?.toLong(),
                        colorId = person.colorId?.toLong(),
                        position = person.position.toLong(),
                        updatedAt = person.updatedAt,
                        syncStatus = person.syncStatus.value.toLong(),
                        id = id
                    )
                } else {
                    personQueries.insertFullPerson(
                        id = id,
                        name = person.name,
                        description = person.description,
                        phone = person.phone,
                        relationship = person.relationship,
                        iconId = person.iconId?.toLong(),
                        colorId = person.colorId?.toLong(),
                        position = person.position.toLong(),
                        updatedAt = person.updatedAt,
                        syncStatus = person.syncStatus.value.toLong()
                    )
                }
            }
        }
    }

    override suspend fun completeInstallmentPayment(
        request: InstallmentPaymentRequest,
        transaction: Transaction?
    ): Boolean = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            if (request.installment.id <= 0L) return@transactionWithResult false
            val current = db.installmentQueries.getInstallmentWithRelationsById(request.installment.id)
                .awaitAsOneOrNull()?.toInstallment() ?: return@transactionWithResult false
            if (current != request.installment || current.isCompleted || current.totalInstallments <= 0 ||
                current.paidInstallments < 0 || current.paidInstallments >= current.totalInstallments ||
                current.installmentAmount <= 0) return@transactionWithResult false
            val completed = current.paidInstallments + 1 >= current.totalInstallments
            if ((completed && request.nextDueDate != current.nextDueDate) ||
                (!completed && request.nextDueDate <= current.nextDueDate)) return@transactionWithResult false
            if (current.postAsTransaction != (transaction != null)) return@transactionWithResult false
            if (transaction != null) {
                if (transaction.id != 0L || transaction.type != TransactionType.EXPENSE ||
                    transaction.amount != current.installmentAmount || transaction.currencyCode != current.currencyCode ||
                    transaction.categoryId != current.categoryId || transaction.sourceId != current.sourceId ||
                    transaction.sourceEndId != null || transaction.relatedDebtId != null || transaction.amountTransfer != 0L)
                    return@transactionWithResult false
                val category = categoryQueries.getCategoryById(current.categoryId).awaitAsOneOrNull()
                if (category == null || category.syncStatus == 2L || category.type != TransactionType.EXPENSE.count.toLong())
                    return@transactionWithResult false
                val source = sourceQueries.getSourceById(current.sourceId).awaitAsOneOrNull()
                if (source == null || source.syncStatus == 2L || source.currencyCode != current.currencyCode ||
                    source.balance < Long.MIN_VALUE + transaction.amount) return@transactionWithResult false
                val tags = db.installmentTagQueries.getTagsForInstallment(current.id).awaitAsList().map { it.id }
                val persons = db.installmentPersonQueries.getPersonsForInstallment(current.id).awaitAsList().map { it.id }
                insertTransactionWithBalance(transaction, tags, persons, mapOf(current.sourceId to -transaction.amount))
            }
            // Last write: a failure also rolls back the transaction, links and balance above.
            db.installmentQueries.completePayment(if (completed) 1L else 0L, request.nextDueDate,
                Clock.System.now().toEpochMilliseconds(), current.id)
            true
        }
    }

    override suspend fun settleDebtAtomically(
        debtId: Long,
        postAsTransaction: Boolean,
        sourceId: Long?,
        categoryId: Long?,
        description: String,
        timeStamp: Long,
        settlementAmount: Long?,
        expectedDebt: com.kazemieh.common.model.Debt?
    ): DebtSettlementResult = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            if (debtId <= 0L) return@transactionWithResult DebtSettlementResult.AlreadySettledOrNotFound
            val current = db.debtQueries.getDebtById(debtId).awaitAsOneOrNull()?.toDebt()
                ?: return@transactionWithResult DebtSettlementResult.AlreadySettledOrNotFound
            if (current.isSettled) {
                return@transactionWithResult DebtSettlementResult.AlreadySettledOrNotFound
            }

            if (expectedDebt != null &&
                expectedDebt.copy(personName = null, sourceName = null) !=
                current.copy(personName = null, sourceName = null)
            ) return@transactionWithResult DebtSettlementResult.DebtChanged

            val amount = settlementAmount ?: current.amount
            if ((settlementAmount != null || postAsTransaction) && (amount <= 0L || amount > current.amount)) {
                return@transactionWithResult DebtSettlementResult.InvalidAmount
            }
            val remaining = if (settlementAmount == null) 0L else current.amount - amount
            val now = Clock.System.now().toEpochMilliseconds()
            suspend fun recordPayment(transactionId: Long?): DebtSettlementResult {
                if (remaining == 0L) {
                    db.debtQueries.settleDebt(now, 1L, debtId)
                    return DebtSettlementResult.Settled(transactionId)
                }
                db.debtQueries.updateDebtRemaining(remaining, now, debtId)
                return DebtSettlementResult.PartiallySettled(remaining, transactionId)
            }
            if (!postAsTransaction) return@transactionWithResult recordPayment(null)

            val resolvedSourceId = sourceId ?: return@transactionWithResult DebtSettlementResult.MissingSource
            val resolvedCategoryId = categoryId ?: return@transactionWithResult DebtSettlementResult.MissingCategory

            val source = sourceQueries.getSourceById(resolvedSourceId).awaitAsOneOrNull()
            if (source == null || source.syncStatus == 2L) {
                return@transactionWithResult DebtSettlementResult.InvalidSourceOrCategory
            }
            if (source.currencyCode != current.currencyCode) {
                return@transactionWithResult DebtSettlementResult.CurrencyMismatch
            }

            val txType = if (current.type == DebtType.OWED_TO_ME) {
                TransactionType.INCOME
            } else {
                TransactionType.EXPENSE
            }
            val category = categoryQueries.getCategoryById(resolvedCategoryId).awaitAsOneOrNull()
            if (category == null || category.syncStatus == 2L || category.type != txType.count.toLong()) {
                return@transactionWithResult DebtSettlementResult.InvalidSourceOrCategory
            }

            val balanceDelta = if (txType == TransactionType.INCOME) amount else -amount
            if ((balanceDelta > 0L && source.balance > Long.MAX_VALUE - balanceDelta) ||
                (balanceDelta < 0L && source.balance < Long.MIN_VALUE - balanceDelta)
            ) {
                return@transactionWithResult DebtSettlementResult.BalanceOverflow
            }

            val tagIds = db.debtTagQueries.getTagIdsForDebt(debtId).awaitAsList()
            val transactionId = insertTransactionWithBalance(
                transaction = Transaction(
                    id = 0L,
                    amount = amount,
                    currencyCode = current.currencyCode,
                    categoryId = resolvedCategoryId,
                    sourceId = resolvedSourceId,
                    relatedDebtId = debtId,
                    description = description,
                    type = txType,
                    timeStamp = timeStamp
                ),
                tagIds = tagIds,
                personIds = listOf(current.personId),
                balanceDeltas = mapOf(resolvedSourceId to balanceDelta)
            )

            // Last write: any trigger/constraint failure rolls back transaction, tags, person and balance.
            recordPayment(transactionId)
        }
    }

    override suspend fun addFixedExpenseTransactionWithBalance(
        request: FixedExpensePostingRequest,
        transaction: Transaction
    ): Long = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            if (request.operationId.isBlank() || request.expense.id <= 0L) return@transactionWithResult 0L
            val receipts = db.fixedExpensePostingQueries
            if (receipts.getPostingByOperationId(request.operationId).awaitAsOneOrNull() != null)
                return@transactionWithResult 0L
            val current = db.fixedExpenseQueries.getFixedExpenseById(request.expense.id)
                .awaitAsOneOrNull()?.toFixedExpense() ?: return@transactionWithResult 0L
            val expected = request.expense.copy(categoryName = null, sourceName = null,
                tagIds = emptyList(), tagNames = emptyList(), personIds = emptyList(), personNames = emptyList())
            if (expected != current) return@transactionWithResult 0L
            val primary = receipts.getPostingsForExpense(current.id).awaitAsList()
                .any { it.periodDueDate == request.periodDueDate && it.isRepeat == 0L }
            if (request.isRepeat) {
                if (!primary) return@transactionWithResult 0L
            } else {
                if (primary || !current.isActive || request.periodDueDate != current.nextDueDate)
                    return@transactionWithResult 0L
                if (request.nextDueDate < current.nextDueDate ||
                    (request.nextIsActive && request.nextDueDate <= current.nextDueDate)) return@transactionWithResult 0L
            }
            if (transaction.id != 0L || transaction.type != TransactionType.EXPENSE ||
                transaction.amount <= 0 || transaction.amount != current.amount ||
                transaction.currencyCode != current.currencyCode || transaction.sourceEndId != null ||
                transaction.relatedDebtId != null || transaction.amountTransfer != 0L ||
                transaction.description != (current.description ?: current.title)) return@transactionWithResult 0L
            val category = categoryQueries.getCategoryById(transaction.categoryId).awaitAsOneOrNull()
            if (category == null || category.syncStatus == 2L || category.type != TransactionType.EXPENSE.count.toLong() ||
                (current.categoryId != 0L && category.id != current.categoryId) ||
                (current.categoryId == 0L && category.isDefault != 1L)) return@transactionWithResult 0L
            val source = sourceQueries.getSourceById(transaction.sourceId).awaitAsOneOrNull()
            if (source == null || source.syncStatus == 2L || source.currencyCode != transaction.currencyCode ||
                (current.sourceId != 0L && source.id != current.sourceId) ||
                (current.sourceId == 0L && source.isDefault != 1L) ||
                source.balance < Long.MIN_VALUE + transaction.amount) return@transactionWithResult 0L
            val tags = db.fixedExpenseTagQueries.getTagsForFixedExpense(current.id).awaitAsList().map { it.id }.toSet()
            val persons = db.fixedExpensePersonQueries.getPersonsForFixedExpense(current.id).awaitAsList().map { it.id }.toSet()
            if (tags != request.expense.tagIds.toSet() || persons != request.expense.personIds.toSet())
                return@transactionWithResult 0L
            val id = insertTransactionWithBalance(transaction, tags.toList(), persons.toList(),
                mapOf(transaction.sourceId to -transaction.amount))
            if (!request.isRepeat) db.fixedExpenseQueries.completePosting(request.nextDueDate,
                if (request.nextIsActive) 1L else 0L, transaction.timeStamp, current.id)
            // Last write deliberately owns the uniqueness claim; failure rolls all prior writes back.
            receipts.insertPosting(request.operationId, current.id, request.periodDueDate, id,
                transaction.timeStamp, if (request.isRepeat) 1L else 0L)
            id
        }
    }

    override suspend fun addTransactionWithBalance(
        transaction: Transaction,
        tagIds: List<Long>,
        personIds: List<Long>,
        balanceDeltas: Map<Long, Long>
    ): Long = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            insertTransactionWithBalance(transaction, tagIds, personIds, balanceDeltas)
        }
    }

    override suspend fun addSmsTransactionWithBalance(
        smsDraftId: Long,
        transaction: Transaction,
        tagIds: List<Long>,
        personIds: List<Long>,
        balanceDeltas: Map<Long, Long>
    ): Long = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val draft = db.smsDraftQueries.getSmsDraftById(smsDraftId).awaitAsOneOrNull()
            if (draft == null || draft.isUsed != 0L) return@transactionWithResult 0L
            // Check under the same transaction as the claim: a stale card cannot
            // post after retention expires, even if background cleanup is delayed.
            val cutoff = smsNowMillis().coerceAtLeast(Long.MIN_VALUE + SMS_IGNORED_RETENTION_MILLIS) - SMS_IGNORED_RETENTION_MILLIS
            if (draft.ignoredAt != null && draft.ignoredAt <= cutoff) return@transactionWithResult 0L
            if (transaction.amount <= 0L || transaction.currencyCode !in setOf("IRT", "IRR"))
                return@transactionWithResult 0L
            val category = categoryQueries.getCategoryById(transaction.categoryId).awaitAsOneOrNull()
            if (category == null || category.syncStatus == 2L || category.type != transaction.type.count.toLong())
                return@transactionWithResult 0L
            for ((sourceId, delta) in balanceDeltas) {
                val source = sourceQueries.getSourceById(sourceId).awaitAsOneOrNull()
                if (source == null || source.syncStatus == 2L || source.currencyCode != transaction.currencyCode)
                    return@transactionWithResult 0L
                if ((delta > 0 && source.balance > Long.MAX_VALUE - delta) ||
                    (delta < 0 && source.balance < Long.MIN_VALUE - delta)) return@transactionWithResult 0L
            }
            val id = insertTransactionWithBalance(transaction, tagIds, personIds, balanceDeltas)
            db.smsDraftQueries.markSmsDraftAsUsed(smsDraftId)
            id
        }
    }

    /** Caller owns the database transaction, including the SMS claim when applicable. */
    private suspend fun insertTransactionWithBalance(
        transaction: Transaction,
        tagIds: List<Long>,
        personIds: List<Long>,
        balanceDeltas: Map<Long, Long>
    ): Long {
        val now = Clock.System.now().toEpochMilliseconds()
        transactionQueries.insertTransaction(
            amount = transaction.amount.toLong(),
            amountTransfer = transaction.amountTransfer.toLong(),
            categoryId = transaction.categoryId,
            sourceId = transaction.sourceId,
            sourceEndId = transaction.sourceEndId,
            relatedDebtId = transaction.relatedDebtId,
            description = transaction.description,
            photoPath = transaction.photoPath,
            timeStamp = transaction.timeStamp,
            type = transaction.type.count.toLong(),
            updatedAt = now,
            syncStatus = 1,
            currencyCode = transaction.currencyCode
        )

        val transactionId = transactionQueries.lastInsertRowId().awaitAsOne()

        tagIds.distinct().forEach { tagId ->
            transactionTagQueries.insertTransactionTagCrossRefs(transactionId, tagId)
        }

        personIds.distinct().forEach { personId ->
            transactionPersonQueries.insertTransactionPersonCrossRefs(transactionId, personId)
        }


        balanceDeltas.forEach { (sourceId, delta) ->
            sourceQueries.adjustBalance(delta.toLong(), now, 1, sourceId)
        }

        return transactionId
    }

    override suspend fun updateTransactionWithBalance(
        transaction: Transaction,
        tagIds: List<Long>,
        personIds: List<Long>,
        balanceDeltas: Map<Long, Long>
    ): Long = withContext(Dispatchers.Default) {
        db.transactionWithResult {
            val existing = transactionQueries.getTransactionById(transaction.id)
                .awaitAsOneOrNull()
            if (existing == null || existing.syncStatus == 2L) {
                throw IllegalStateException("Transaction update failed: record not found")
            }
            linkedBill(transaction.id)?.let {
                require(transaction.amount == it.shares.first() && transaction.sourceId == it.sourceId &&
                    transaction.currencyCode == it.currency && transaction.type == TransactionType.EXPENSE)
            }
            val oldImpact = existing.toTransaction().balanceImpact()
            val newImpact = transaction.balanceImpact()
            val authoritativeDeltas = (oldImpact.keys + newImpact.keys).associateWith {
                (newImpact[it] ?: 0L) - (oldImpact[it] ?: 0L)
            }

            val now = Clock.System.now().toEpochMilliseconds()
            transactionQueries.updateTransaction(
                amount = transaction.amount.toLong(),
                amountTransfer = transaction.amountTransfer.toLong(),
                categoryId = transaction.categoryId,
                sourceId = transaction.sourceId,
                sourceEndId = transaction.sourceEndId,
                relatedDebtId = transaction.relatedDebtId,
                description = transaction.description,
                photoPath = transaction.photoPath,
                timeStamp = transaction.timeStamp,
                type = transaction.type.count.toLong(),
                updatedAt = now,
                syncStatus = 1,
                currencyCode = transaction.currencyCode,
                id = transaction.id
            )

            transactionTagQueries.deleteAllTagRefsForTransaction(transaction.id)
            transactionPersonQueries.deleteAllPersonRefsForTransaction(transaction.id)

            tagIds.distinct().forEach { tagId ->
                transactionTagQueries.insertTransactionTagCrossRefs(transaction.id, tagId)
            }

            personIds.distinct().forEach { personId ->
                transactionPersonQueries.insertTransactionPersonCrossRefs(transaction.id, personId)
            }

            authoritativeDeltas.forEach { (sourceId, delta) ->
                sourceQueries.adjustBalance(delta.toLong(), now, 1, sourceId)
            }

            transaction.id

        }
    }

    override suspend fun deleteTransactionWithBalance(
        transaction: Transaction,
        balanceDeltas: Map<Long, Long>
    ) = deleteTransactionsWithBalance(setOf(transaction.id))

    override suspend fun deleteTransactionsWithBalance(ids: Set<Long>) = withContext(Dispatchers.Default) {
        if (ids.isEmpty()) return@withContext
        db.transaction {
            val now = Clock.System.now().toEpochMilliseconds()
            for (id in ids) {
                val existing = transactionQueries.getTransactionById(id).awaitAsOneOrNull() ?: continue
                if (existing.syncStatus == 2L) continue
                linkedBill(id)?.let { bill ->
                    if (bill.payer == 0) adjustGroupAccount(bill, bill.remaining, now)
                    bills.removeBill(id)
                }
                transactionQueries.deleteTransaction(now, id)
                existing.toTransaction().balanceImpact().forEach { (sourceId, delta) ->
                    sourceQueries.adjustBalance(-delta, now, 1, sourceId)
                }
            }
        }
    }

    override suspend fun getModifiedTransactions(): List<Transaction> = withContext(Dispatchers.Default) {
        transactionQueries.getModifiedTransactions().awaitAsList().map { it.toTransaction() }
    }

    override suspend fun markTransactionAsSynced(id: Long) {
        transactionQueries.markTransactionAsSynced(id)
    }

    override suspend fun getModifiedCategories(): List<Category> = withContext(Dispatchers.Default) {
        categoryQueries.getModifiedCategories().awaitAsList().map { it.toCategory() }
    }

    override suspend fun markCategoryAsSynced(id: Long) {
        categoryQueries.markCategoryAsSynced(id)
    }

    override suspend fun getModifiedSources(): List<Source> = withContext(Dispatchers.Default) {
        sourceQueries.getModifiedSources().awaitAsList().map { it.toSource() }
    }

    override suspend fun markSourceAsSynced(id: Long) {
        sourceQueries.markSourceAsSynced(id)
    }

    override suspend fun getModifiedTags(): List<Tag> = withContext(Dispatchers.Default) {
        tagQueries.getModifiedTags().awaitAsList().map { it.toTag() }
    }

    override suspend fun markTagAsSynced(id: Long) {
        tagQueries.markTagAsSynced(id)
    }

    override suspend fun getModifiedPersons(): List<Person> = withContext(Dispatchers.Default) {
        personQueries.getModifiedPersons().awaitAsList().map { it.toPerson() }
    }

    override suspend fun markPersonAsSynced(id: Long) {
        personQueries.markPersonAsSynced(id)
    }

    override suspend fun physicallyDeleteTransaction(id: Long) {
        bills.removeBill(id)
        transactionQueries.physicallyDeleteTransaction(id)
    }

    override suspend fun physicallyDeleteCategory(id: Long) {
        categoryQueries.physicallyDeleteCategory(id)
    }

    override suspend fun physicallyDeleteSource(id: Long) {
        bills.removeSourceBills(id)
        sourceQueries.physicallyDeleteSource(id)
    }

    override suspend fun physicallyDeleteTag(id: Long) {
        tagQueries.physicallyDeleteTag(id)
    }

    override suspend fun physicallyDeletePerson(id: Long) {
        personQueries.physicallyDeletePerson(id)
    }
}



