package com.kazemieh.domain.usecase

import com.kazemieh.common.model.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class InstallmentPaymentUseCaseTest {
    private val model = Installment(1, "QA", 300, 100, 3, 0, 1, 1,
        1700000000123, 1700000000123, InstallmentFrequency.MONTHLY, currencyCode = "USD")

    @Test fun replayOfCapturedVersionCannotPayTheNextPeriod() = runTest {
        val f = fixture()
        assertIs<InstallmentPaymentResult.Applied>(f.pay(model))
        assertEquals(InstallmentPaymentResult.NotApplied, f.pay(model))
        assertEquals(1, f.writes)
        assertEquals(1, f.repo.getInstallmentById(1)!!.paidInstallments)
        assertEquals("USD", f.transaction!!.currencyCode)
        assertEquals(123L, f.repo.getInstallmentById(1)!!.nextDueDate % 1000)
    }
    @Test fun staleEditedOrMissingRecordDoesNotCallAtomicPort() = runTest {
        val f = fixture()
        assertEquals(InstallmentPaymentResult.NotApplied, f.pay(model.copy(title = "Old")))
        f.repo.deleteInstallment(1)
        assertEquals(InstallmentPaymentResult.NotApplied, f.pay(model))
        assertEquals(0, f.writes)
    }
    @Test fun storageRejectionDoesNotScheduleOrClaimSuccess() = runTest {
        val f = fixture()
        f.tx.installmentPayment = { _, _ -> false }
        assertEquals(InstallmentPaymentResult.NotApplied, f.pay(model))
        assertEquals(0, f.reminders)
        assertEquals(model, f.repo.getInstallmentById(1))
    }
    @Test fun storageFailurePropagatesWithoutScheduling() = runTest {
        val f = fixture()
        f.tx.installmentPayment = { _, _ -> error("last write") }
        assertFailsWith<IllegalStateException> { f.pay(model) }
        assertEquals(0, f.reminders)
        assertEquals(model, f.repo.getInstallmentById(1))
    }
    @Test fun noTransactionPreferenceAndLastPaymentAreHonored() = runTest {
        val selected = model.copy(postAsTransaction = false, paidInstallments = 2)
        val f = fixture(selected)
        assertIs<InstallmentPaymentResult.Applied>(f.pay(selected))
        assertNull(f.transaction)
        assertTrue(f.repo.getInstallmentById(1)!!.isCompleted)
        assertEquals(selected.nextDueDate, f.repo.getInstallmentById(1)!!.nextDueDate)
        assertEquals(1, f.reminders)
    }
    @Test fun reminderFailureReportsCommittedPaymentAndReplayRemainsRejected() = runTest {
        val f = fixture()
        f.failReminder = true
        val result = assertIs<InstallmentPaymentResult.Applied>(f.pay(model))
        assertNotNull(result.reminderFailure)
        assertEquals(InstallmentPaymentResult.NotApplied, f.pay(model))
        assertEquals(1, f.writes)
    }
    private suspend fun fixture(selected: Installment = model): Fixture = Fixture().also {
        it.repo.insertInstallment(selected, emptyList(), emptyList())
    }
    private class Fixture {
        val repo = FakeInstallmentRepository()
        var writes = 0
        var reminders = 0
        var failReminder = false
        var transaction: Transaction? = null
        val tx = FakeTransactionRepository().apply {
            installmentPayment = { request, posted ->
                val current = repo.getInstallmentById(1)!!
                if (current != request.installment) false else {
                    writes++; transaction = posted
                    repo.updateInstallment(current.copy(paidInstallments = current.paidInstallments + 1,
                        isCompleted = current.paidInstallments + 1 >= current.totalInstallments,
                        nextDueDate = request.nextDueDate), emptyList(), emptyList())
                    true
                }
            }
        }
        private val scheduler = object : FakeNotificationManager() {
            override fun scheduleReminder(id: String, title: String, message: String,
                scheduledTime: kotlinx.datetime.LocalDateTime, channelId: String, extraId: Long?) {
                reminders++; if (failReminder) error("scheduler unavailable")
            }
            override fun cancelReminder(id: String) {
                reminders++; if (failReminder) error("scheduler unavailable")
            }
        }
        suspend fun pay(expected: Installment) =
            MarkInstallmentAsPaidUseCase(repo, tx, scheduler)(expected.id, "Payment", "Title", "Message", expected)
    }
}
