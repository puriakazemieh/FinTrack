package com.kazemieh.installment.ui

import com.kazemieh.common.MoneyPrivacy
import com.kazemieh.common.model.Installment
import com.kazemieh.common.model.InstallmentFrequency
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class InstallmentDisplayTest {

    @AfterTest
    fun tearDown() {
        MoneyPrivacy.maskAmounts = false
    }

    private fun installment(
        totalInstallments: Int = 3,
        paidInstallments: Int = 2,
        installmentAmount: Long = 1_500_000L,
        currencyCode: String = "IRT",
        isCompleted: Boolean = false
    ) = Installment(
        id = 1L,
        title = "QA Installment",
        totalAmount = installmentAmount * totalInstallments.coerceAtLeast(1),
        currencyCode = currencyCode,
        installmentAmount = installmentAmount,
        totalInstallments = totalInstallments,
        paidInstallments = paidInstallments,
        startDate = 1_700_000_000_000L,
        nextDueDate = 1_702_592_000_000L,
        frequency = InstallmentFrequency.MONTHLY,
        categoryId = 1L,
        sourceId = 1L,
        isCompleted = isCompleted
    )

    @Test
    fun twoOfThreePaid_shows66PercentAndOneRemaining() {
        val info = installment(totalInstallments = 3, paidInstallments = 2, isCompleted = false).toDisplayInfo()
        assertEquals(2, info.paidCount)
        assertEquals(1, info.remainingCount)
        assertEquals(66, info.percentage)
    }

    @Test
    fun zeroOfThreePaid_shows0PercentAndThreeRemaining() {
        val info = installment(totalInstallments = 3, paidInstallments = 0, isCompleted = false).toDisplayInfo()
        assertEquals(0, info.paidCount)
        assertEquals(3, info.remainingCount)
        assertEquals(0, info.percentage)
    }

    @Test
    fun completedInstallment_shows100PercentAndZeroRemaining() {
        val info = installment(totalInstallments = 3, paidInstallments = 2, isCompleted = true).toDisplayInfo()
        assertEquals(3, info.paidCount)
        assertEquals(0, info.remainingCount)
        assertEquals(100, info.percentage)
    }

    @Test
    fun zeroTotalInstallments_guardsAgainstDivisionByZero() {
        val info = installment(totalInstallments = 0, paidInstallments = 0, isCompleted = false).toDisplayInfo()
        assertEquals(0, info.paidCount)
        assertEquals(0, info.remainingCount)
        assertEquals(0, info.percentage)
        assertEquals(0f, info.progress)
    }

    @Test
    fun largeLongAmount_formatsWithoutOverflowOrPlusSign() {
        val info = installment(installmentAmount = 3_000_000_000L, currencyCode = "IRT").toDisplayInfo()
        assertFalse(info.formattedAmount().contains("+"))
        assertEquals("۳,۰۰۰,۰۰۰,۰۰۰ تومان", info.formattedAmount())
    }

    @Test
    fun currencySymbol_resolvesFromInstallmentCurrencyCode() {
        val usd = installment(installmentAmount = 250L, currencyCode = "USD").toDisplayInfo()
        assertEquals("$", usd.currencySymbol)
        assertEquals("۲۵۰ $", usd.formattedAmount())

        val unknown = installment(installmentAmount = 100L, currencyCode = "XYZ").toDisplayInfo()
        assertEquals("XYZ", unknown.currencySymbol)
        assertEquals("۱۰۰ XYZ", unknown.formattedAmount())
    }

    @Test
    fun privacyMasking_appliesLiveAtDisplayTimeWithoutRecreatingState() {
        val info = installment(installmentAmount = 1_500_000L, currencyCode = "USD").toDisplayInfo()
        val totals = summarizeInstallmentTotalsByCurrency(
            listOf(
                installment(totalInstallments = 2, installmentAmount = 1_000L, currencyCode = "IRT").copy(id = 1L),
                installment(totalInstallments = 1, installmentAmount = 500L, currencyCode = "USD").copy(id = 2L)
            )
        )
        assertEquals("۱,۵۰۰,۰۰۰ $", info.formattedAmount())
        assertEquals("۲,۰۰۰", totals[0].formattedTotal())
        assertEquals("۵۰۰", totals[1].formattedTotal())

        MoneyPrivacy.maskAmounts = true
        assertEquals("•••••• $", info.formattedAmount())
        assertEquals("••••••", totals[0].formattedTotal())
        assertEquals("••••••", totals[1].formattedTotal())

        MoneyPrivacy.maskAmounts = false
        assertEquals("۱,۵۰۰,۰۰۰ $", info.formattedAmount())
        assertEquals("۲,۰۰۰", totals[0].formattedTotal())
        assertEquals("۵۰۰", totals[1].formattedTotal())
    }

    @Test
    fun summarizeTotals_groupsSeparatelyByCurrencyWithoutMixing() {
        val irt1 = installment(totalInstallments = 3, installmentAmount = 1_000L, currencyCode = "IRT").copy(id = 1L)
        val irt2 = installment(totalInstallments = 2, installmentAmount = 2_000L, currencyCode = "IRT").copy(id = 2L)
        val usd = installment(totalInstallments = 3, installmentAmount = 3_000_000_000L, currencyCode = "usd").copy(id = 3L)

        val totals = summarizeInstallmentTotalsByCurrency(listOf(irt1, irt1, irt2, usd))
        assertEquals(2, totals.size)
        assertEquals("IRT", totals[0].currencyCode)
        assertEquals(7_000L, totals[0].totalAmount)
        assertEquals("تومان", totals[0].currencySymbol)
        assertEquals("۷,۰۰۰", totals[0].formattedTotal())

        assertEquals("USD", totals[1].currencyCode)
        assertEquals(9_000_000_000L, totals[1].totalAmount)
        assertEquals("$", totals[1].currencySymbol)
        assertEquals("۹,۰۰۰,۰۰۰,۰۰۰", totals[1].formattedTotal())
    }

    @Test
    fun summarizeTotals_returnsEmptyForEmptyList() {
        assertEquals(emptyList(), summarizeInstallmentTotalsByCurrency(emptyList()))
    }

    @Test
    fun buildFullSchedule_marksPaidPayableAndUpcomingRows() {
        val item = installment(totalInstallments = 3, paidInstallments = 1, isCompleted = false)
        val rows = buildFullInstallmentSchedule(item)

        assertEquals(3, rows.size)
        assertEquals(1, rows[0].number)
        assertEquals(ScheduleRowStatus.PAID, rows[0].status)
        assertEquals(2, rows[1].number)
        assertEquals(ScheduleRowStatus.PAYABLE, rows[1].status)
        assertEquals(3, rows[2].number)
        assertEquals(ScheduleRowStatus.UPCOMING, rows[2].status)
    }

    @Test
    fun buildFullSchedule_marksAllRowsPaidWhenCompleted() {
        val item = installment(totalInstallments = 3, paidInstallments = 2, isCompleted = true)
        val rows = buildFullInstallmentSchedule(item)

        assertEquals(3, rows.size)
        assertEquals(listOf(ScheduleRowStatus.PAID, ScheduleRowStatus.PAID, ScheduleRowStatus.PAID), rows.map { it.status })
    }

    @Test
    fun buildFullSchedule_usesStoredNextDueDateForLegacyContracts() {
        val legacyNextDue = 1_750_000_000_000L
        val item = installment(totalInstallments = 3, paidInstallments = 1, isCompleted = false)
            .copy(startDate = 1_700_000_000_000L, nextDueDate = legacyNextDue)
        val rows = buildFullInstallmentSchedule(item)

        assertEquals(1_700_000_000_000L, rows[0].dueDate)
        assertEquals(legacyNextDue, rows[1].dueDate)
        assertEquals(ScheduleRowStatus.PAYABLE, rows[1].status)
        assertEquals(ScheduleRowStatus.UPCOMING, rows[2].status)
    }

    @Test
    fun buildFullSchedule_returnsEmptyWhenTotalIsZero() {
        val item = installment(totalInstallments = 0, paidInstallments = 0, isCompleted = false)
        assertEquals(emptyList(), buildFullInstallmentSchedule(item))
    }

    @Test
    fun loanCalculation_exactDivisionMatchesTotal() {
        val result = com.kazemieh.installment.ui.add.calculateLoanOutcome(
            amount = 120_000L,
            count = 4L,
            customInstallmentAmount = 0L,
            calculateInstallment = true
        )
        assertEquals(30_000L, result.installmentAmount)
        assertEquals(120_000L, result.totalPayment)
        assertEquals(0L, result.totalInterest)
        assertFalse(result.hasRemainder)
        assertFalse(result.isOverflow)
    }

    @Test
    fun loanCalculation_divisionWithRemainderFlagsMismatch() {
        val result = com.kazemieh.installment.ui.add.calculateLoanOutcome(
            amount = 100_000L,
            count = 3L,
            customInstallmentAmount = 0L,
            calculateInstallment = true
        )
        assertEquals(33_333L, result.installmentAmount)
        assertEquals(99_999L, result.totalPayment)
        assertEquals(true, result.hasRemainder)
        assertFalse(result.isOverflow)
    }

    @Test
    fun loanCalculation_largeInputOverflowIsRejectedSafely() {
        val huge = (Long.MAX_VALUE / 2L) + 10L
        val result = com.kazemieh.installment.ui.add.calculateLoanOutcome(
            amount = 0L,
            count = 3L,
            customInstallmentAmount = huge,
            calculateInstallment = false
        )
        assertEquals(0L, result.totalPayment)
        assertEquals(true, result.isOverflow)
        assertEquals(null, com.kazemieh.installment.ui.add.safeMultiplyPositive(huge, 3L))
    }

    @Test
    fun installmentValidation_rejectsZeroNegativeInvalidAndOverflow() {
        // Valid
        assertEquals(
            true,
            com.kazemieh.installment.ui.add.isValidInstallmentSubmission(
                title = "Loan", installmentAmountText = "30000", totalInstallmentsText = "4",
                paidInstallmentsText = "0", totalAmountText = "120000", hasCategory = true, hasSource = true
            )
        )
        // Zero installment amount
        assertFalse(
            com.kazemieh.installment.ui.add.isValidInstallmentSubmission(
                title = "Loan", installmentAmountText = "0", totalInstallmentsText = "4",
                paidInstallmentsText = "0", totalAmountText = "0", hasCategory = true, hasSource = true
            )
        )
        // Zero count
        assertFalse(
            com.kazemieh.installment.ui.add.isValidInstallmentSubmission(
                title = "Loan", installmentAmountText = "30000", totalInstallmentsText = "0",
                paidInstallmentsText = "0", totalAmountText = "30000", hasCategory = true, hasSource = true
            )
        )
        // Invalid text
        assertFalse(
            com.kazemieh.installment.ui.add.isValidInstallmentSubmission(
                title = "Loan", installmentAmountText = "abc", totalInstallmentsText = "4",
                paidInstallmentsText = "0", totalAmountText = "120000", hasCategory = true, hasSource = true
            )
        )
        // Paid > total
        assertFalse(
            com.kazemieh.installment.ui.add.isValidInstallmentSubmission(
                title = "Loan", installmentAmountText = "30000", totalInstallmentsText = "4",
                paidInstallmentsText = "5", totalAmountText = "120000", hasCategory = true, hasSource = true
            )
        )
        // Multiplication overflow
        assertFalse(
            com.kazemieh.installment.ui.add.isValidInstallmentSubmission(
                title = "Loan", installmentAmountText = ((Long.MAX_VALUE / 2L) + 10L).toString(),
                totalInstallmentsText = "3", paidInstallmentsText = "0", totalAmountText = "",
                hasCategory = true, hasSource = true
            )
        )
    }
}
