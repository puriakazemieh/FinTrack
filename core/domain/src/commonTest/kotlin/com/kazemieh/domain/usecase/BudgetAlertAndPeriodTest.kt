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

    @Test
    fun largeAmountsDoNotRoundUpAcrossAlertThreshold() {
        val budget = Budget(id = 1L, categoryId = 1L, amount = Long.MAX_VALUE,
            period = BudgetPeriod.MONTHLY, startAt = 0L)
        val justBelow = BudgetWithProgress(budget, null, 7_378_697_629_483_820_645L, 0.8f)
        assertEquals(79, justBelow.exactPercentage())
        assertEquals(80, justBelow.copy(spentAmount = 7_378_697_629_483_820_646L).exactPercentage())
        assertEquals(100, justBelow.copy(spentAmount = Long.MAX_VALUE).exactPercentage())
        assertEquals(Int.MAX_VALUE, justBelow.copy(budget = budget.copy(amount = 1L)).exactPercentage())
    }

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

    @Test
    fun exactPercentageAvoidsFloatRoundingAtThresholdBoundariesAndRespectsAlertToggle() = runTest {
        val txRepo = FakeTransactionRepository()
        val bigBudget = Budget(
            id = 51L,
            categoryId = 6L,
            amount = 100_000_000L,
            period = BudgetPeriod.MONTHLY,
            startAt = 1_795_000_000_000L,
            isAlertEnabled = true
        )
        val disabledBudget = Budget(
            id = 52L,
            categoryId = 6L,
            amount = 10_000L,
            period = BudgetPeriod.MONTHLY,
            startAt = 1_795_000_000_000L,
            isAlertEnabled = false
        )
        var currentSpent = 79_999_999L
        val captured = mutableListOf<Pair<Long, Int>>()
        val budgetRepo = object : FakeBudgetRepository() {
            override suspend fun getMatchingBudgetsWithProgress(
                categoryId: Long,
                transactionTimeMillis: Long,
                sourceId: Long?,
                tagIds: List<Long>,
                personIds: List<Long>
            ): List<BudgetWithProgress> = listOf(
                BudgetWithProgress(
                    budget = bigBudget,
                    category = Category(id = 6L, name = "Food", type = TransactionType.EXPENSE, colorId = 1, iconId = 1),
                    spentAmount = currentSpent,
                    progress = currentSpent.toFloat() / bigBudget.amount
                ),
                BudgetWithProgress(
                    budget = disabledBudget,
                    category = Category(id = 6L, name = "Food", type = TransactionType.EXPENSE, colorId = 1, iconId = 1),
                    spentAmount = 12_000L,
                    progress = 1.2f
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
                captured += budgetId to progressPercentage
            }
        }
        val achievements = FakeAchievementRepository()
        val addUseCase = AddTransactionUseCase(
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
        val updateUseCase = UpdateTransactionUseCase(txRepo, budgetRepo, notifManager)

        val baseTx = Transaction(
            id = 0L,
            amount = 1_000L,
            sourceId = 1L,
            categoryId = 6L,
            type = TransactionType.EXPENSE,
            timeStamp = 1_795_100_000_000L,
            date = "1405/09/01"
        )

        // 79,999,999 / 100,000,000 rounds to 0.8f in IEEE-754 float, yet must NOT alert (< 80%),
        // and disabledBudget (120%, isAlertEnabled=false) must NOT alert either.
        val addedId = addUseCase(baseTx, emptyList(), emptyList())
        assertTrue(captured.isEmpty())

        // 99,999,999 / 100,000,000 rounds to 1.0f in IEEE-754 float, yet must report 99% (Tier 1, not 100%).
        currentSpent = 99_999_999L
        val editedTx = baseTx.copy(id = addedId, amount = 20_000_000L)
        updateUseCase(baseTx.copy(id = addedId), editedTx, emptyList(), emptyList())
        assertEquals(listOf(51L to 99), captured)

        // Editing to INCOME must not evaluate budget thresholds.
        captured.clear()
        updateUseCase(editedTx, editedTx.copy(type = TransactionType.INCOME), emptyList(), emptyList())
        assertTrue(captured.isEmpty())
    }
}
