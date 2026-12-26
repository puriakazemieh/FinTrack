package com.kazemieh.database

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Check
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.DuplicateBudgetException
import com.kazemieh.common.model.FixedExpense
import com.kazemieh.common.model.Installment
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.common.model.PageRequest
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.RecurrenceType
import com.kazemieh.common.model.SmsDraft
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.balanceImpact
import com.kazemieh.database.datasource.BudgetLocalDataSourceImpl
import com.kazemieh.database.datasource.CheckLocalDataSourceImpl
import com.kazemieh.database.datasource.DebtLocalDataSourceImpl
import com.kazemieh.database.datasource.FixedExpenseLocalDataSourceImpl
import com.kazemieh.database.datasource.InstallmentLocalDataSourceImpl
import com.kazemieh.database.datasource.SmsDraftLocalDataSourceImpl
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Wave1DataIntegrityTest {

    private fun withDb(block: suspend (FinTrackDatabase) -> Unit) = runBlocking {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            FinTrackDatabase.Schema.synchronous().create(driver)
            val db = FinTrackDatabase(
                driver,
                Asset.Adapter(EnumColumnAdapter()),
                Rate_cache.Adapter(EnumColumnAdapter())
            )
            block(db)
        } finally {
            driver.close()
        }
    }

    @Test
    fun deleteSourceWithMoveUpdatesTransactionsBalanceAndRelatedToolsAtomically() = withDb { db ->
        val txDs = TransactionLocalDataSourceImpl(db)
        val budgetDs = BudgetLocalDataSourceImpl(db)
        val fixedDs = FixedExpenseLocalDataSourceImpl(db)
        val installmentDs = InstallmentLocalDataSourceImpl(db)
        val debtDs = DebtLocalDataSourceImpl(db)
        val checkDs = CheckLocalDataSourceImpl(db)
        val smsDs = SmsDraftLocalDataSourceImpl(db)

        val cashId = txDs.addSource(Source(name = "نقد", balance = 741_930L, colorId = 1, iconId = 1, isDefault = true))
        val bluId = txDs.addSource(Source(name = "بلو", balance = 0L, colorId = 2, iconId = 2, isDefault = false))
        val catId = txDs.addCategory(Category(name = "خوراک", type = TransactionType.EXPENSE, colorId = 1, iconId = 1, isDefault = true))
        val personId = txDs.addPerson(Person(name = "پوریا"))

        // Add two expenses on Blu so Blu balance becomes -3,779,776
        val tx1 = Transaction(id = 0L, amount = 1_779_776L, categoryId = catId, sourceId = bluId, timeStamp = 1_700_000_000_000L, type = TransactionType.EXPENSE)
        txDs.addTransactionWithBalance(tx1, emptyList(), emptyList(), tx1.balanceImpact())
        val tx2 = Transaction(id = 0L, amount = 2_000_000L, categoryId = catId, sourceId = bluId, timeStamp = 1_700_000_100_000L, type = TransactionType.EXPENSE)
        txDs.addTransactionWithBalance(tx2, emptyList(), emptyList(), tx2.balanceImpact())

        // Attach related records across tools to Blu
        val fixedId = fixedDs.insertFixedExpense(
            FixedExpense(title = "اینترنت", amount = 200_000L, categoryId = catId, sourceId = bluId, recurrence = RecurrenceType.MONTHLY, startDate = 1_700_000_000_000L, nextDueDate = 1_700_000_000_000L)
        )
        val instId = installmentDs.insertInstallment(
            Installment(id = 0L, title = "وام", totalAmount = 1_000_000L, installmentAmount = 100_000L, totalInstallments = 10, paidInstallments = 0, categoryId = catId, sourceId = bluId, startDate = 1_700_000_000_000L, nextDueDate = 1_700_000_000_000L, frequency = InstallmentFrequency.MONTHLY),
            emptyList(), emptyList()
        )
        val debtId = debtDs.insertDebt(
            Debt(personId = personId, amount = 50_000L, categoryId = catId, date = 1_700_000_000_000L, sourceId = bluId, type = DebtType.OWED_BY_ME),
            emptyList()
        )
        val checkId = checkDs.insertCheck(
            Check(amount = 500_000L, date = 1_700_000_000_000L, dueDate = 1_700_100_000_000L, status = CheckStatus.PENDING, personId = personId, categoryId = catId, sourceId = bluId)
        )
        val budgetId = budgetDs.addBudget(
            Budget(categoryId = catId, amount = 5_000_000L, period = BudgetPeriod.MONTHLY, startAt = 1_700_000_000_000L, sourceId = bluId)
        )
        val draftId = smsDs.insertSmsDraft(
            SmsDraft(sender = "blubank", body = "خرید", amount = 100_000L, bankName = "Blu", type = TransactionType.EXPENSE, sourceId = bluId, timeStamp = 1_700_000_000_000L, date = "1405/09/10")
        )

        val totalBefore = txDs.observeSources().first().sumOf { it.balance }
        assertEquals(741_930L - 3_779_776L, totalBefore)

        val blu = txDs.getSourceById(bluId)!!
        val cash = txDs.getSourceById(cashId)!!
        txDs.deleteSource(blu, cash)

        // Blu is soft-deleted; Cash now carries combined balance; total balance is invariant!
        val remainingSources = txDs.observeSources().first()
        assertEquals(listOf(cashId), remainingSources.map { it.id })
        assertEquals(totalBefore, remainingSources.single().balance)

        // Every transaction now belongs to Cash, NOT Blu
        val txs = txDs.observeTransactions(TransactionFilterParams(), PageRequest(100, 0)).first().items
        assertEquals(2, txs.size)
        assertTrue(txs.all { it.source.id == cashId && it.source.name == "نقد" })

        // Every tool reference moved to Cash
        assertEquals(cashId, fixedDs.getFixedExpenseById(fixedId)!!.sourceId)
        assertEquals(cashId, installmentDs.getInstallmentById(instId)!!.sourceId)
        assertEquals(cashId, debtDs.getDebtById(debtId)!!.sourceId)
        assertEquals(cashId, checkDs.getCheckById(checkId)!!.sourceId)
        assertEquals(cashId, budgetDs.getBudgetWithProgressById(budgetId)!!.budget.sourceId)
        assertEquals(cashId, smsDs.getSmsDraftById(draftId)!!.sourceId)
    }

    @Test
    fun deleteSourceWithDeleteAllSoftDeletesTransactionsAndReversesCrossSourceTransfer() = withDb { db ->
        val txDs = TransactionLocalDataSourceImpl(db)
        val cashId = txDs.addSource(Source(name = "نقد", balance = 1_000_000L, colorId = 1, iconId = 1, isDefault = true))
        val bluId = txDs.addSource(Source(name = "بلو", balance = 500_000L, colorId = 2, iconId = 2))
        val catId = txDs.addCategory(Category(name = "خوراک", type = TransactionType.EXPENSE, colorId = 1, iconId = 1, isDefault = true))
        val transferCatId = txDs.addCategory(Category(name = "انتقال", type = TransactionType.TRANSFER, colorId = 1, iconId = 1))

        val exp = Transaction(id = 0L, amount = 100_000L, categoryId = catId, sourceId = bluId, timeStamp = 1_700_000_000_000L, type = TransactionType.EXPENSE)
        txDs.addTransactionWithBalance(exp, emptyList(), emptyList(), exp.balanceImpact())

        val transfer = Transaction(id = 0L, amount = 200_000L, amountTransfer = 5_000L, categoryId = transferCatId, sourceId = bluId, sourceEndId = cashId, timeStamp = 1_700_000_100_000L, type = TransactionType.TRANSFER)
        txDs.addTransactionWithBalance(transfer, emptyList(), emptyList(), transfer.balanceImpact())
        assertEquals(1_200_000L, txDs.getSourceById(cashId)!!.balance)

        txDs.deleteSource(txDs.getSourceById(bluId)!!, null)

        // All Blu transactions are soft-deleted and no longer appear; Cash balance has the deleted transfer reversed
        val visibleTxs = txDs.observeTransactions(TransactionFilterParams(), PageRequest(100, 0)).first().items
        assertTrue(visibleTxs.isEmpty())
        assertEquals(1_000_000L, txDs.getSourceById(cashId)!!.balance)
    }

    @Test
    fun deleteSourceRejectsSameSourceAndCurrencyMismatch() = withDb { db ->
        val txDs = TransactionLocalDataSourceImpl(db)
        val irtId = txDs.addSource(Source(name = "بلو", balance = 100_000L, currencyCode = "IRT", colorId = 1, iconId = 1))
        val usdId = txDs.addSource(Source(name = "دلار", balance = 50L, currencyCode = "USD", colorId = 2, iconId = 2))

        val irt = txDs.getSourceById(irtId)!!
        val usd = txDs.getSourceById(usdId)!!

        assertFailsWith<IllegalArgumentException> { txDs.deleteSource(irt, irt) }
        assertFailsWith<IllegalArgumentException> { txDs.deleteSource(irt, usd) }

        // Both sources remain intact
        assertEquals(2, txDs.observeSources().first().size)
    }

    @Test
    fun deleteCategoryWithDeleteAllRestoresSourceBalancesAndMoveDeduplicatesBudgets() = withDb { db ->
        val txDs = TransactionLocalDataSourceImpl(db)
        val budgetDs = BudgetLocalDataSourceImpl(db)

        val srcId = txDs.addSource(Source(name = "نقد", balance = 1_000_000L, colorId = 1, iconId = 1, isDefault = true))
        val keepCatId = txDs.addCategory(Category(name = "خوراک", type = TransactionType.EXPENSE, colorId = 1, iconId = 1, isDefault = true))
        val delCatId = txDs.addCategory(Category(name = "تفریح", type = TransactionType.EXPENSE, colorId = 2, iconId = 2))
        val mergeCatId = txDs.addCategory(Category(name = "سرگرمی", type = TransactionType.EXPENSE, colorId = 3, iconId = 3))

        val tx1 = Transaction(id = 0L, amount = 250_000L, categoryId = delCatId, sourceId = srcId, timeStamp = 1_700_000_000_000L, type = TransactionType.EXPENSE)
        txDs.addTransactionWithBalance(tx1, emptyList(), emptyList(), tx1.balanceImpact())
        assertEquals(750_000L, txDs.getSourceById(srcId)!!.balance)

        // Delete delCatId with delete-all -> transaction soft-deleted and source balance restored!
        txDs.deleteCategory(txDs.getCategoryById(delCatId)!!, null)
        assertEquals(1_000_000L, txDs.getSourceById(srcId)!!.balance)
        assertTrue(txDs.observeTransactions(TransactionFilterParams(), PageRequest(100, 0)).first().items.isEmpty())

        // Merge mergeCatId into keepCatId when both have a monthly budget in the same period -> no duplicate budget created!
        val startAt = 1_700_000_000_000L
        budgetDs.addBudget(Budget(categoryId = keepCatId, amount = 500_000L, period = BudgetPeriod.MONTHLY, startAt = startAt))
        budgetDs.addBudget(Budget(categoryId = mergeCatId, amount = 300_000L, period = BudgetPeriod.MONTHLY, startAt = startAt))
        txDs.deleteCategory(txDs.getCategoryById(mergeCatId)!!, txDs.getCategoryById(keepCatId)!!)
        val budgets = budgetDs.getAllBudgets()
        assertEquals(1, budgets.size)
        assertEquals(keepCatId, budgets.single().categoryId)
    }

    @Test
    fun mostUsedAndSearchQueriesExcludeSoftDeletedEntities() = withDb { db ->
        val txDs = TransactionLocalDataSourceImpl(db)
        val defaultSrcId = txDs.addSource(Source(name = "نقد", balance = 0L, colorId = 1, iconId = 1, isDefault = true))
        val bluId = txDs.addSource(Source(name = "بلو", balance = 0L, colorId = 2, iconId = 2))
        val defaultCatId = txDs.addCategory(Category(name = "خوراک", type = TransactionType.EXPENSE, colorId = 1, iconId = 1, isDefault = true))
        val oldCatId = txDs.addCategory(Category(name = "کافه", type = TransactionType.EXPENSE, colorId = 2, iconId = 2))
        val tagId = txDs.addTag(Tag(name = "سفر", colorId = 1, iconId = 1))
        val personId = txDs.addPerson(Person(name = "علی"))

        val tx = Transaction(id = 0L, amount = 50_000L, categoryId = oldCatId, sourceId = bluId, timeStamp = 1_700_000_000_000L, type = TransactionType.EXPENSE)
        txDs.addTransactionWithBalance(tx, listOf(tagId), listOf(personId), tx.balanceImpact())

        assertTrue(txDs.observeMostUsedSources(5).first().any { it.id == bluId })
        assertTrue(txDs.observeMostUsedCategories(TransactionType.EXPENSE, 5).first().any { it.id == oldCatId })
        assertTrue(txDs.observeMostUsedTags(5).first().any { it.id == tagId })
        assertTrue(txDs.observeMostUsedPersons(5).first().any { it.id == personId })

        txDs.deleteSource(txDs.getSourceById(bluId)!!, txDs.getSourceById(defaultSrcId)!!)
        txDs.deleteCategory(txDs.getCategoryById(oldCatId)!!, txDs.getCategoryById(defaultCatId)!!)
        txDs.deleteTag(txDs.getTagById(tagId)!!, null)
        txDs.deletePerson(txDs.getPersonById(personId)!!, null)

        assertFalse(txDs.observeMostUsedSources(5).first().any { it.id == bluId })
        assertFalse(txDs.observeMostUsedCategories(TransactionType.EXPENSE, 5).first().any { it.id == oldCatId })
        assertFalse(txDs.observeMostUsedTags(5).first().any { it.id == tagId })
        assertFalse(txDs.observeMostUsedPersons(5).first().any { it.id == personId })

        assertTrue(db.sourceQueries.searchSources("بلو").executeAsList().isEmpty())
        assertTrue(db.categoryQueries.searchCategories("کافه").executeAsList().isEmpty())
        assertTrue(db.tagQueries.searchTags("سفر").executeAsList().isEmpty())
        assertTrue(db.personQueries.searchPersons("علی").executeAsList().isEmpty())
    }

    @Test
    fun duplicateBudgetForSameCategoryAndPeriodIsRejectedOnAddAndUpdate() = withDb { db ->
        val txDs = TransactionLocalDataSourceImpl(db)
        val budgetDs = BudgetLocalDataSourceImpl(db)
        val foodId = txDs.addCategory(Category(name = "خوراک", type = TransactionType.EXPENSE, colorId = 1, iconId = 1, isDefault = true))
        val commuteId = txDs.addCategory(Category(name = "رفت و آمد", type = TransactionType.EXPENSE, colorId = 2, iconId = 2))

        val monthStart = 1_766_349_000_000L // Within same Persian month
        val sameMonthLater = monthStart + 86_400_000L // +1 day, still same Persian month
        val nextMonth = monthStart + 35L * 86_400_000L

        val foodBudgetId = budgetDs.addBudget(
            Budget(categoryId = foodId, amount = 2_000_000L, period = BudgetPeriod.MONTHLY, startAt = monthStart)
        )
        assertTrue(budgetDs.hasDuplicateBudget(foodId, BudgetPeriod.MONTHLY, sameMonthLater))
        assertFalse(budgetDs.hasDuplicateBudget(foodId, BudgetPeriod.MONTHLY, sameMonthLater, excludeId = foodBudgetId))

        // Duplicate on same category & same Persian month must be rejected
        assertFailsWith<DuplicateBudgetException> {
            budgetDs.addBudget(Budget(categoryId = foodId, amount = 3_000_000L, period = BudgetPeriod.MONTHLY, startAt = sameMonthLater))
        }

        // Different period (YEARLY) or different month (nextMonth) is allowed
        budgetDs.addBudget(Budget(categoryId = foodId, amount = 20_000_000L, period = BudgetPeriod.YEARLY, startAt = monthStart))
        budgetDs.addBudget(Budget(categoryId = foodId, amount = 2_500_000L, period = BudgetPeriod.MONTHLY, startAt = nextMonth))

        // Updating self is allowed
        assertEquals(
            1,
            budgetDs.updateBudget(Budget(id = foodBudgetId, categoryId = foodId, amount = 2_200_000L, period = BudgetPeriod.MONTHLY, startAt = monthStart))
        )

        // Updating another category's budget to collide with foodId in the same month must fail
        val commuteBudgetId = budgetDs.addBudget(
            Budget(categoryId = commuteId, amount = 500_000L, period = BudgetPeriod.MONTHLY, startAt = monthStart)
        )
        assertFailsWith<DuplicateBudgetException> {
            budgetDs.updateBudget(Budget(id = commuteBudgetId, categoryId = foodId, amount = 500_000L, period = BudgetPeriod.MONTHLY, startAt = monthStart))
        }

        // Deleting foodBudgetId allows creating a fresh one for foodId in that month
        budgetDs.deleteBudget(foodBudgetId)
        val recreatedId = budgetDs.addBudget(
            Budget(categoryId = foodId, amount = 1_800_000L, period = BudgetPeriod.MONTHLY, startAt = monthStart)
        )
        assertTrue(recreatedId > 0L)
        assertNull(db.budgetQueries.getBudgetById(foodBudgetId).executeAsOneOrNull())
    }
}
