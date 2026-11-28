package com.kazemieh.domain.usecase

import com.kazemieh.common.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest

class IdempotencyTest {

    @Test
    fun `settle debt idempotency does not apply twice`() = runTest {
        val repo = FakeTransactionRepository()
        val debtRepo = FakeDebtRepository()
        
        val settleUseCase = SettleDebtUseCase(debtRepo, repo)
        
        val debtId = debtRepo.insertDebt(
            Debt(id = 1, amount = 5000L, personId = 1, type = DebtType.OWED_TO_ME, categoryId = 1, sourceId = 10, isSettled = false, date = 0L, reminderEnabled = false),
            emptyList()
        )
        
        settleUseCase(debtId, "Settle", postAsTransaction = true)
        
        val balancesAfterFirst = repo.balanceDeltasApplied.toMap()
        assertEquals(5000L, balancesAfterFirst[10])
        
        settleUseCase(debtId, "Settle again", postAsTransaction = true)
        
        assertEquals(balancesAfterFirst, repo.balanceDeltasApplied)
    }

    @Test
    fun `mark installment as paid idempotency for completed installment`() = runTest {
        val repo = FakeTransactionRepository()
        val instRepo = FakeInstallmentRepository()
        val notifManager = FakeNotificationManager()
        repo.installmentPayment = { request, transaction ->
            val current = instRepo.getInstallmentById(request.installment.id)
            if (current != request.installment) false else {
                if (transaction != null) repo.addTransactionWithBalance(transaction, emptyList(), emptyList(),
                    mapOf(transaction.sourceId to -transaction.amount))
                instRepo.updateInstallment(current.copy(paidInstallments = current.paidInstallments + 1,
                    isCompleted = current.paidInstallments + 1 >= current.totalInstallments,
                    nextDueDate = request.nextDueDate), emptyList(), emptyList())
                true
            }
        }
        
        val markPaidUseCase = MarkInstallmentAsPaidUseCase(instRepo, repo, notifManager)
        
        val installment = Installment(
            id = 1, title = "Loan", installmentAmount = 1000L, totalAmount = 2000L, startDate = 0L,
            totalInstallments = 2, paidInstallments = 1,
            nextDueDate = 0L, frequency = InstallmentFrequency.MONTHLY,
            categoryId = 1, sourceId = 10, reminderEnabled = false,
            postAsTransaction = true, isCompleted = false
        )
        
        instRepo.insertInstallment(installment, emptyList(), emptyList())
        
        markPaidUseCase(1, "Paying", "Title", "Msg")
        val balancesAfterFirst = repo.balanceDeltasApplied.toMap()
        assertEquals(-1000L, balancesAfterFirst[10])
        
        val savedInst = instRepo.getInstallmentById(1)!!
        assertTrue(savedInst.isCompleted)
        assertEquals(2, savedInst.paidInstallments)
        
        markPaidUseCase(1, "Paying again", "Title", "Msg")
        
        assertEquals(balancesAfterFirst, repo.balanceDeltasApplied)
        val finalInst = instRepo.getInstallmentById(1)!!
        assertEquals(2, finalInst.paidInstallments) 
    }
    
    @Test
    fun `post fixed expense as transaction idempotency`() = runTest {
        val repo = FakeTransactionRepository()
        val fixedRepo = FakeFixedExpenseRepository()
        repo.fixedExpensePosting = { request, transaction ->
            val id = repo.addTransactionWithBalance(transaction, request.expense.tagIds, request.expense.personIds,
                mapOf(transaction.sourceId to -transaction.amount))
            fixedRepo.postings += FixedExpensePosting(request.operationId, request.expense.id,
                request.periodDueDate, id, transaction.timeStamp, request.isRepeat)
            fixedRepo.updateFixedExpense(request.expense.copy(nextDueDate = request.nextDueDate, isActive = request.nextIsActive))
            id
        }
        
        val postUseCase = PostFixedExpenseAsTransactionUseCase(
            fixedRepo,
            AddTransactionUseCase(repo, FakeBudgetRepository(), FakeNotificationManager(), UpdateStreakUseCase(FakeAchievementRepository()), CheckAchievementsUseCase(FakeAchievementRepository(), repo, FakeBudgetRepository(), UpdateXPUseCase(FakeAchievementRepository())), UpdateXPUseCase(FakeAchievementRepository())),
            GetDefaultCategoryUseCase(repo),
            GetDefaultFinancialSourceUseCase(repo)
        )
        
        val expense = FixedExpense(
            id = 1, title = "Netflix", amount = 500L, categoryId = 1, sourceId = 10,
            recurrence = RecurrenceType.ONCE, startDate = 0L, nextDueDate = 0L, isActive = true
        )
        
        fixedRepo.insertFixedExpense(expense)
        
        postUseCase(expense)
        
        val balancesAfterFirst = repo.balanceDeltasApplied.toMap()
        assertEquals(-500L, balancesAfterFirst[10])
        
        val savedExpense = fixedRepo.getFixedExpenseById(1)!!
        assertFalse(savedExpense.isActive)
        
        postUseCase(savedExpense)
        
        assertEquals(balancesAfterFirst, repo.balanceDeltasApplied)
    }
}
