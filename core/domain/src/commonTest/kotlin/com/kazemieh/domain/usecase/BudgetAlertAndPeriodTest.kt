package com.kazemieh.domain.usecase

import com.kazemieh.common.budgetMatchesTransaction
import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BudgetAlertAndPeriodTest {

    private val tz = TimeZone.UTC

    @Test
    fun annualAndMonthlyRangesBoundTransactionsAccurately() {
        val start = LocalDateTime(2026, 3, 21, 0, 0, 0).toInstant(tz).toEpochMilliseconds()
        val insideAnnual = LocalDateTime(2026, 11, 29, 12, 0, 0).toInstant(tz).toEpochMilliseconds()
        val afterAnnual = LocalDateTime(2027, 3, 21, 0, 0, 0).toInstant(tz).toEpochMilliseconds()

        val (annualFrom, annualTo) = budgetPeriodRange(start, BudgetPeriod.YEARLY, tz)
        assertEquals(start, annualFrom)
        assertTrue(insideAnnual in annualFrom until annualTo)
        assertFalse(afterAnnual in annualFrom until annualTo)

        val annualBudget = Budget(
            id = 5L,
            categoryId = 10L,
            amount = 180_000L,
            period = BudgetPeriod.YEARLY,
            startAt = start,
            sourceId = 2L,
            tagIds = listOf(7L),
            personIds = listOf(9L),
            isAlertEnabled = true
        )

        assertTrue(
            budgetMatchesTransaction(
                budget = annualBudget,
                categoryId = 10L,
                transactionTimeMillis = insideAnnual,
                sourceId = 2L,
                tagIds = listOf(7L, 8L),
                personIds = listOf(9L),
                timeZone = tz
            )
        )
        assertFalse(
            budgetMatchesTransaction(
                budget = annualBudget,
                categoryId = 10L,
                transactionTimeMillis = insideAnnual,
                sourceId = 3L,
                tagIds = listOf(7L),
                personIds = listOf(9L),
                timeZone = tz
            )
        )
        assertFalse(
            budgetMatchesTransaction(
                budget = annualBudget,
                categoryId = 10L,
                transactionTimeMillis = insideAnnual,
                sourceId = 2L,
                tagIds = emptyList(),
                personIds = listOf(9L),
                timeZone = tz
            )
        )
        assertFalse(
            budgetMatchesTransaction(
                budget = annualBudget,
                categoryId = 10L,
                transactionTimeMillis = insideAnnual,
                sourceId = 2L,
                tagIds = listOf(7L),
                personIds = emptyList(),
                timeZone = tz
            )
        )
    }

    @Test
    fun addTransactionTriggersFullBudgetAlertWithBudgetIdPeriodAndAmount() = runTest {
        val txRepo = FakeTransactionRepository()
        val budget = Budget(
            id = 42L,
            categoryId = 6L,
            amount = 180_000L,
            period = BudgetPeriod.YEARLY,
            startAt = 1_774_038_600_000L,
            isAlertEnabled = true
        )
        val captured = mutableListOf<List<Any>>()
        val budgetRepo = object : FakeBudgetRepository() {
            override suspend fun getMatchingBudgetsWithProgress(
                categoryId: Long,
                transactionTimeMillis: Long,
                sourceId: Long?,
                tagIds: List<Long>,
                personIds: List<Long>
            ): List<BudgetWithProgress> = listOf(
                BudgetWithProgress(
                    budget = budget,
                    category = Category(id = 6L, name = "Food", type = TransactionType.EXPENSE, colorId = 1, iconId = 1),
                    spentAmount = 147_000L,
                    progress = 147_000f / 180_000f
                )
            )
        }
        val notifManager = object : FakeNotificationManager() {
            override fun showBudgetAlert(
                budgetId: Long,
                categoryId: Int,
                categoryName: String,
                progressPercentage: Int,
                periodStartMillis: Long,
                budgetAmount: Long
            ) {
                captured += listOf(budgetId, categoryId, categoryName, progressPercentage, periodStartMillis, budgetAmount)
            }
        }
        val achievements = FakeAchievementRepository()
        val useCase = AddTransactionUseCase(
            repository = txRepo,
            budgetRepository = budgetRepo,
            notificationManager = notifManager,
            updateStreak = UpdateStreakUseCase(achievements),
            checkAchievements = CheckAchievementsUseCase(
                achievementRepository = achievements,
                transactionRepository = txRepo,
                budgetRepository = budgetRepo,
                updateXP = UpdateXPUseCase(achievements)
            ),
            updateXP = UpdateXPUseCase(achievements)
        )

        val id = useCase(
            transaction = Transaction(
                id = 0L,
                amount = 10_000L,
                sourceId = 1L,
                categoryId = 6L,
                type = TransactionType.EXPENSE,
                timeStamp = 1_795_000_000_000L,
                date = "1405/08/25"
            ),
            tagIds = emptyList(),
            personIds = emptyList()
        )

        assertTrue(id > 0L)
        assertEquals(1, captured.size)
        assertEquals(listOf<Any>(42L, 6, "Food", 81, 1_774_038_600_000L, 180_000L), captured.single())
    }
}
