package com.kazemieh.database.datasource

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.kazemieh.common.budgetMatchesTransaction
import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.DuplicateBudgetException
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.SyncStatus
import com.kazemieh.data_contract.datasource.BudgetLocalDataSource
import com.kazemieh.database.FinTrackDatabase
import com.kazemieh.database.ObserveBudgetsByRange
import com.kazemieh.database.ObserveBudgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class BudgetLocalDataSourceImpl(
    private val db: FinTrackDatabase
) : BudgetLocalDataSource {

    private val queries = db.budgetQueries
    private val transactionQueries = db.transactionQueries

    override fun observeBudgetsWithProgress(from: Long, to: Long): Flow<List<BudgetWithProgress>> {
        val budgetsFlow: Flow<List<ObserveBudgetsByRange>> = queries.observeBudgetsByRange(fromAt = from, toAt = to).asFlow().mapToList(Dispatchers.Default)
        val transactionsFlow: Flow<List<com.kazemieh.database.Transactions>> = transactionQueries.getAllTransactions().asFlow().mapToList(Dispatchers.Default)
        
        return budgetsFlow.combine(transactionsFlow) { budgets, _ ->
            val timeZone = TimeZone.currentSystemDefault()
            budgets.map { item ->
                val model = item.toModel()
                val (periodFrom, periodTo) = budgetPeriodRange(model.startAt, model.period, timeZone)
                val tagIds = model.tagIds.orEmpty()
                val personIds = model.personIds.orEmpty()
                val spent = transactionQueries.getSpentAmountByFilter(
                    categoryId = item.categoryId,
                    fromTimestamp = periodFrom,
                    toTimestamp = periodTo,
                    sourceId = item.sourceId,
                    tagIds = tagIds,
                    tagIdsSize = tagIds.size.toLong(),
                    personIds = personIds,
                    personIdsSize = personIds.size.toLong()
                ).executeAsOne().SUM ?: 0L
                item.toBudgetWithProgress(spent)
            }
        }
    }

    override suspend fun getBudgetWithProgressByCategory(categoryId: Long): BudgetWithProgress? = withContext(Dispatchers.Default) {
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val timeZone = TimeZone.currentSystemDefault()
        val matching = queries.observeBudgets().awaitAsList().filter { it.categoryId == categoryId }
        val item = matching.firstOrNull { candidate ->
            val model = candidate.toModel()
            val (from, to) = budgetPeriodRange(model.startAt, model.period, timeZone)
            nowMillis in from until to
        } ?: matching.firstOrNull()
        item?.toBudgetWithProgressForOwnPeriod(timeZone)
    }

    override suspend fun getMatchingBudgetsWithProgress(
        categoryId: Long,
        transactionTimeMillis: Long,
        sourceId: Long?,
        tagIds: List<Long>,
        personIds: List<Long>
    ): List<BudgetWithProgress> = withContext(Dispatchers.Default) {
        val timeZone = TimeZone.currentSystemDefault()
        queries.observeBudgets().awaitAsList()
            .filter { item ->
                budgetMatchesTransaction(
                    budget = item.toModel(),
                    categoryId = categoryId,
                    transactionTimeMillis = transactionTimeMillis,
                    sourceId = sourceId,
                    tagIds = tagIds,
                    personIds = personIds,
                    timeZone = timeZone
                )
            }
            .map { it.toBudgetWithProgressForOwnPeriod(timeZone) }
    }

    override suspend fun getBudgetWithProgressById(id: Long): BudgetWithProgress? = withContext(Dispatchers.Default) {
        val timeZone = TimeZone.currentSystemDefault()
        queries.observeBudgets().awaitAsList().firstOrNull { it.id == id }?.toBudgetWithProgressForOwnPeriod(timeZone)
    }

    private fun ObserveBudgets.toBudgetWithProgressForOwnPeriod(timeZone: TimeZone): BudgetWithProgress {
        val model = toModel()
        val (from, to) = budgetPeriodRange(model.startAt, model.period, timeZone)
        val bTagIds = model.tagIds.orEmpty()
        val bPersonIds = model.personIds.orEmpty()
        val spent = transactionQueries.getSpentAmountByFilter(
            categoryId = categoryId,
            fromTimestamp = from,
            toTimestamp = to,
            sourceId = sourceId,
            tagIds = bTagIds,
            tagIdsSize = bTagIds.size.toLong(),
            personIds = bPersonIds,
            personIdsSize = bPersonIds.size.toLong()
        ).executeAsOne().SUM ?: 0L
        return toBudgetWithProgress(spent)
    }

    override suspend fun getBudgetByCategoryId(categoryId: Long): Budget? = withContext(Dispatchers.Default) {
        // Warning: This could still return multiple rows if not filtered by period/startAt
        // For now, let's keep it but ideally use getBudgetById or similar if possible.
        queries.getBudgetByCategoryId(categoryId).executeAsList().firstOrNull()?.let {
            it.toModel()
        }
    }

    private suspend fun hasDuplicateInDb(
        categoryId: Long,
        period: BudgetPeriod,
        startAt: Long,
        excludeId: Long?
    ): Boolean {
        val timeZone = TimeZone.currentSystemDefault()
        val targetPeriodStart = budgetPeriodRange(startAt, period, timeZone).first
        return queries.getActiveBudgetsByCategoryId(categoryId).awaitAsList().any { row ->
            row.id != excludeId &&
                row.period == period.name &&
                budgetPeriodRange(row.startAt, period, timeZone).first == targetPeriodStart
        }
    }

    override suspend fun hasDuplicateBudget(
        categoryId: Long,
        period: BudgetPeriod,
        startAt: Long,
        excludeId: Long?
    ): Boolean = withContext(Dispatchers.Default) {
        hasDuplicateInDb(categoryId, period, startAt, excludeId)
    }

    override suspend fun addBudget(budget: Budget): Long = withContext(Dispatchers.Default) {
        val now = Clock.System.now().toEpochMilliseconds()
        val seriesId = budget.resolvedSeriesId()
        db.transactionWithResult {
            if (hasDuplicateInDb(budget.categoryId, budget.period, budget.startAt, excludeId = null)) {
                throw DuplicateBudgetException()
            }

            queries.insertBudget(
                categoryId = budget.categoryId,
                amount = budget.amount,
                period = budget.period.name,
                startAt = budget.startAt,
                tagIds = budget.tagIds?.joinToString(","),
                sourceId = budget.sourceId,
                personIds = budget.personIds?.joinToString(","),
                isAlertEnabled = if (budget.isAlertEnabled) 1L else 0L,
                updatedAt = now,
                currencyCode = budget.currencyCode,
                seriesId = seriesId,
                syncStatus = 1
            )
            queries.lastInsertRowId().awaitAsOne()
        }
    }

    override suspend fun updateBudget(budget: Budget): Int = withContext(Dispatchers.Default) {
        val now = Clock.System.now().toEpochMilliseconds()
        val seriesId = budget.resolvedSeriesId()
        val id = requireNotNull(budget.id)
        db.transactionWithResult {
            if (hasDuplicateInDb(budget.categoryId, budget.period, budget.startAt, excludeId = id)) {
                throw DuplicateBudgetException()
            }

            queries.updateBudget(
                id = id,
                categoryId = budget.categoryId,
                amount = budget.amount,
                period = budget.period.name,
                startAt = budget.startAt,
                tagIds = budget.tagIds?.joinToString(","),
                sourceId = budget.sourceId,
                personIds = budget.personIds?.joinToString(","),
                isAlertEnabled = if (budget.isAlertEnabled) 1L else 0L,
                updatedAt = now,
                currencyCode = budget.currencyCode,
                seriesId = seriesId,
                syncStatus = 1
            )
            1
        }
    }

    override suspend fun deleteBudget(id: Long) {
        withContext(Dispatchers.Default) {
            val now = Clock.System.now().toEpochMilliseconds()
            queries.deleteBudget(now, id)
        }
    }

    override suspend fun getSpentAmountByCategory(categoryId: Long, from: Long, to: Long): Long {
        return transactionQueries.getSpentAmountByCategory(categoryId, from, to).executeAsOne().SUM ?: 0L
    }

    override suspend fun getAllBudgets(): List<Budget> = withContext(Dispatchers.Default) {
        queries.observeBudgets().awaitAsList().map {
            it.toModel()
        }
    }

    override suspend fun insertFullBudget(budget: Budget) {
        withContext(Dispatchers.Default) {
            queries.insertFullBudget(
                id = budget.id ?: 0,
                categoryId = budget.categoryId,
                amount = budget.amount,
                period = budget.period.name,
                startAt = budget.startAt,
                tagIds = budget.tagIds?.joinToString(","),
                sourceId = budget.sourceId,
                personIds = budget.personIds?.joinToString(","),
                isAlertEnabled = if (budget.isAlertEnabled) 1L else 0L,
                updatedAt = budget.updatedAt,
                syncStatus = budget.syncStatus.value.toLong(),
                currencyCode = budget.currencyCode,
                seriesId = budget.resolvedSeriesId()
            )
        }
    }

    override suspend fun getModifiedBudgets(): List<Budget> = withContext(Dispatchers.Default) {
        queries.getModifiedBudgets().awaitAsList().map {
            it.toModel()
        }
    }

    override suspend fun markBudgetAsSynced(id: Long) {
        queries.markBudgetAsSynced(id)
    }

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    override suspend fun physicallyDeleteBudget(id: Long) {
        queries.physicallyDeleteBudget(id)
    }

    override suspend fun deleteBudgetsBySeriesId(seriesId: String): Unit = withContext(Dispatchers.Default) {
        queries.deleteBudgetBySeriesId(now(), seriesId)
    }

    override suspend fun hasAnyBudgets(): Boolean = withContext(Dispatchers.Default) {
        queries.hasAnyBudgets().executeAsOne() > 0
    }

    private fun ObserveBudgets.toBudgetWithProgress(spent: Long): BudgetWithProgress {
        val budget = toModel()
        val category = categoryName?.let {
            Category(
                id = categoryId,
                name = it,
                colorId = categoryColorId?.toInt() ?: 1,
                iconId = categoryIconId?.toInt() ?: 1,
                type = TransactionType.fromInt(categoryType?.toInt() ?: TransactionType.EXPENSE.count)
            )
        }
        return BudgetWithProgress(
            budget = budget,
            category = category,
            spentAmount = spent,
            progress = if (budget.amount > 0) spent.toFloat() / budget.amount else 0f
        )
    }

    private fun ObserveBudgetsByRange.toBudgetWithProgress(spent: Long): BudgetWithProgress {
        val budget = toModel()
        val category = categoryName?.let {
            Category(
                id = categoryId,
                name = it,
                colorId = categoryColorId?.toInt() ?: 1,
                iconId = categoryIconId?.toInt() ?: 1,
                type = TransactionType.fromInt(categoryType?.toInt() ?: TransactionType.EXPENSE.count)
            )
        }
        return BudgetWithProgress(
            budget = budget,
            category = category,
            spentAmount = spent,
            progress = if (budget.amount > 0) spent.toFloat() / budget.amount else 0f
        )
    }

    private fun ObserveBudgets.toModel() = Budget(
        id = id,
        categoryId = categoryId,
        amount = amount,
        period = BudgetPeriod.valueOf(period),
        startAt = startAt,
        tagIds = tagIds?.split(",")?.mapNotNull { it.toLongOrNull() },
        sourceId = sourceId,
        personIds = personIds?.split(",")?.mapNotNull { it.toLongOrNull() },
        isAlertEnabled = isAlertEnabled == 1L,
        currencyCode = currencyCode,
        seriesId = seriesId,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.fromInt(syncStatus.toInt())
    )

    private fun ObserveBudgetsByRange.toModel() = Budget(
        id = id,
        categoryId = categoryId,
        amount = amount,
        period = BudgetPeriod.valueOf(period),
        startAt = startAt,
        tagIds = tagIds?.split(",")?.mapNotNull { it.toLongOrNull() },
        sourceId = sourceId,
        personIds = personIds?.split(",")?.mapNotNull { it.toLongOrNull() },
        isAlertEnabled = isAlertEnabled == 1L,
        currencyCode = currencyCode,
        seriesId = seriesId,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.fromInt(syncStatus.toInt())
    )

    private fun com.kazemieh.database.Budget.toModel() = Budget(
        id = id,
        categoryId = categoryId,
        amount = amount,
        period = BudgetPeriod.valueOf(period),
        startAt = startAt,
        tagIds = tagIds?.split(",")?.mapNotNull { it.toLongOrNull() },
        sourceId = sourceId,
        personIds = personIds?.split(",")?.mapNotNull { it.toLongOrNull() },
        isAlertEnabled = isAlertEnabled == 1L,
        currencyCode = currencyCode,
        seriesId = seriesId,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.fromInt(syncStatus.toInt())
    )
}
