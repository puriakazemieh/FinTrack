package com.kazemieh.installment.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Installment
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.common.persiandatetime.extensions.toEpochMilliseconds
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import com.kazemieh.domain.usecase.InstallmentUseCaseGroup
import com.kazemieh.domain.usecase.TransactionUseCaseGroup
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.fill_all_field
import fintrack.core.designsystem.generated.resources.transaction_failed
import kotlin.time.Clock

sealed interface AddInstallmentIntent {
    data class SetTitle(val title: String) : AddInstallmentIntent
    data class SetTotalAmount(val amount: String) : AddInstallmentIntent
    data class SetInstallmentAmount(val amount: String) : AddInstallmentIntent
    data class SetTotalInstallments(val total: String) : AddInstallmentIntent
    data class SetPaidInstallments(val paid: String) : AddInstallmentIntent
    data class SetCategory(val category: Category) : AddInstallmentIntent
    data class SetSource(val source: Source) : AddInstallmentIntent
    data class SetTags(val tags: Set<Tag>) : AddInstallmentIntent
    data class SetPersons(val persons: Set<Person>) : AddInstallmentIntent
    data class SetStartDate(val timeStamp: Long) : AddInstallmentIntent
    data class SetReminderEnabled(val enabled: Boolean) : AddInstallmentIntent
    data class SetPostAsTransaction(val enabled: Boolean) : AddInstallmentIntent
    data class SetReminderTime(val hour: Int, val minute: Int) : AddInstallmentIntent
    data class SetFrequency(val frequency: InstallmentFrequency) : AddInstallmentIntent
    data class LoadInstallment(val installmentId: Long) : AddInstallmentIntent
    data class SetLoanAmount(val amount: String) : AddInstallmentIntent
    data class SetLoanInstallmentAmount(val amount: String) : AddInstallmentIntent
    data class SetLoanCount(val count: String) : AddInstallmentIntent
    data class SetDescription(val description: String) : AddInstallmentIntent
    data object ApplyLoanCalculator : AddInstallmentIntent
    data object Reset : AddInstallmentIntent
    data class Submit(
        val reminderTitle: String,
        val reminderMessage: String
    ) : AddInstallmentIntent
}

sealed interface AddInstallmentEffect {
    data object Success : AddInstallmentEffect
    data class Error(val message: String) : AddInstallmentEffect
}

data class AddInstallmentState(
    val installmentId: Long? = null,
    val title: String = "",
    val totalAmount: String = "",
    val installmentAmount: String = "",
    val totalInstallments: String = "",
    val paidInstallments: String = "0",
    val category: Category? = null,
    val source: Source? = null,
    val tags: Set<Tag> = emptySet(),
    val persons: Set<Person> = emptySet(),
    val startDate: Long = Clock.System.now().toEpochMilliseconds(),
    val nextDueDate: Long = Clock.System.now().toEpochMilliseconds(),
    val isCompleted: Boolean = false,
    val reminderEnabled: Boolean = true,
    val postAsTransaction: Boolean = true,
    val frequency: InstallmentFrequency = InstallmentFrequency.MONTHLY,
    val description: String = "",
    val isLoading: Boolean = false,
    val currencyCode: String? = null,
    val calculateTotalFromCount: Boolean = true,
    val showMismatchWarning: Boolean = false,

    // Loan Calculator
    val loanAmount: String = "",
    val loanInstallmentAmount: String = "",
    val loanCount: String = "",
    val loanTotalPayment: Long = 0,
    val loanTotalInterest: Long = 0,
    val loanHasRemainder: Boolean = false,
    val loanHasOverflow: Boolean = false,

    // Most Used
    val mostUsedCategories: List<Category> = emptyList(),
    val mostUsedSources: List<Source> = emptyList(),
    val mostUsedTags: List<Tag> = emptyList(),
    val mostUsedPersons: List<Person> = emptyList()
)

internal data class LoanCalculationResult(
    val installmentAmount: Long,
    val totalPayment: Long,
    val totalInterest: Long,
    val hasRemainder: Boolean,
    val isOverflow: Boolean
)

internal fun safeMultiplyPositive(a: Long, b: Long): Long? {
    if (a <= 0L || b <= 0L) return null
    return if (a > Long.MAX_VALUE / b) null else a * b
}

internal fun calculateLoanOutcome(
    amount: Long,
    count: Long,
    customInstallmentAmount: Long,
    calculateInstallment: Boolean
): LoanCalculationResult {
    val safeCount = count.takeIf { it > 0L } ?: 0L
    var installment = customInstallmentAmount.takeIf { it > 0L } ?: 0L
    if (calculateInstallment && amount > 0L && safeCount > 0L) {
        installment = amount / safeCount
    }
    val totalPaymentOrNull = safeMultiplyPositive(installment, safeCount)
    val isOverflow = installment > 0L && safeCount > 0L && totalPaymentOrNull == null
    val totalPayment = totalPaymentOrNull ?: 0L
    val totalInterest = if (totalPayment > amount && amount > 0L) totalPayment - amount else 0L
    val hasRemainder = calculateInstallment && amount > 0L && safeCount > 0L && amount % safeCount != 0L
    return LoanCalculationResult(
        installmentAmount = installment,
        totalPayment = totalPayment,
        totalInterest = totalInterest,
        hasRemainder = hasRemainder,
        isOverflow = isOverflow
    )
}

internal fun isValidInstallmentSubmission(
    title: String,
    installmentAmountText: String,
    totalInstallmentsText: String,
    paidInstallmentsText: String,
    totalAmountText: String,
    hasCategory: Boolean,
    hasSource: Boolean
): Boolean {
    val parsedInstallmentAmount = installmentAmountText.toLongOrNull() ?: return false
    val parsedTotalInstallments = totalInstallmentsText.toIntOrNull() ?: return false
    val parsedPaidInstallments = paidInstallmentsText.toIntOrNull() ?: 0
    val parsedTotalAmount = totalAmountText.toLongOrNull()
    val expectedTotal = safeMultiplyPositive(parsedInstallmentAmount, parsedTotalInstallments.toLong())
        ?: return false
    return title.isNotBlank() &&
        parsedInstallmentAmount > 0L &&
        parsedTotalInstallments > 0 &&
        parsedPaidInstallments in 0..parsedTotalInstallments &&
        expectedTotal > 0L &&
        (parsedTotalAmount == null || parsedTotalAmount > 0L) &&
        hasCategory &&
        hasSource
}

class AddInstallmentViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val installmentUseCases: InstallmentUseCaseGroup,
    private val transactionUseCaseGroup: TransactionUseCaseGroup
) : ViewModel() {

    private val _state = MutableStateFlow(AddInstallmentState())
    val state: StateFlow<AddInstallmentState> = _state.asStateFlow()

    private val _effects = Channel<AddInstallmentEffect>(capacity = Channel.BUFFERED)
    val effects: Flow<AddInstallmentEffect> = _effects.receiveAsFlow()

    init {
        observeMostUsed()
    }

    private fun observeMostUsed() {
        transactionUseCaseGroup.observeMostUsedCategoriesUseCase(com.kazemieh.common.model.TransactionType.EXPENSE)
            .onEach { list -> _state.update { it.copy(mostUsedCategories = list) } }
            .launchIn(viewModelScope)

        transactionUseCaseGroup.observeMostUsedSourcesUseCase()
            .onEach { list -> _state.update { it.copy(mostUsedSources = list) } }
            .launchIn(viewModelScope)

        transactionUseCaseGroup.observeMostUsedTagsUseCase()
            .onEach { list -> _state.update { it.copy(mostUsedTags = list) } }
            .launchIn(viewModelScope)

        transactionUseCaseGroup.observeMostUsedPersonsUseCase()
            .onEach { list -> _state.update { it.copy(mostUsedPersons = list) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: AddInstallmentIntent) {
        when (intent) {
            is AddInstallmentIntent.SetTitle -> _state.update { it.copy(title = intent.title) }
            is AddInstallmentIntent.SetTotalAmount -> setTotalAmount(intent.amount)
            is AddInstallmentIntent.SetInstallmentAmount -> setInstallmentAmount(intent.amount)
            is AddInstallmentIntent.SetTotalInstallments -> setTotalInstallments(intent.total)
            is AddInstallmentIntent.SetPaidInstallments -> _state.update { it.copy(paidInstallments = intent.paid) }
            is AddInstallmentIntent.SetCategory -> _state.update { it.copy(category = intent.category) }
            is AddInstallmentIntent.SetSource -> _state.update { it.copy(source = intent.source) }
            is AddInstallmentIntent.SetTags -> _state.update { it.copy(tags = intent.tags) }
            is AddInstallmentIntent.SetPersons -> _state.update { it.copy(persons = intent.persons) }
            is AddInstallmentIntent.SetStartDate -> setStartDate(intent.timeStamp)
            is AddInstallmentIntent.SetReminderEnabled -> _state.update { it.copy(reminderEnabled = intent.enabled) }
            is AddInstallmentIntent.SetPostAsTransaction -> _state.update { it.copy(postAsTransaction = intent.enabled) }
            is AddInstallmentIntent.SetReminderTime -> setReminderTime(intent.hour, intent.minute)
            is AddInstallmentIntent.SetFrequency -> _state.update { it.copy(frequency = intent.frequency) }
            is AddInstallmentIntent.LoadInstallment -> loadInstallment(intent.installmentId)
            is AddInstallmentIntent.SetLoanAmount -> setLoanAmount(intent.amount)
            is AddInstallmentIntent.SetLoanInstallmentAmount -> setLoanInstallmentAmount(intent.amount)
            is AddInstallmentIntent.SetLoanCount -> setLoanCount(intent.count)
            is AddInstallmentIntent.SetDescription -> _state.update { it.copy(description = intent.description) }
            is AddInstallmentIntent.ApplyLoanCalculator -> applyLoan()
            is AddInstallmentIntent.Reset -> reset()
            is AddInstallmentIntent.Submit -> submit(intent)
        }
    }

    // Fix for loan setters
    private fun setLoanAmount(amount: String) {
        _state.update { it.copy(loanAmount = amount) }
        calculateLoan()
    }
    private fun setLoanInstallmentAmount(amount: String) {
        _state.update { it.copy(loanInstallmentAmount = amount) }
        calculateLoan(calculateInstallment = false)
    }
    private fun setLoanCount(count: String) {
        _state.update { it.copy(loanCount = count) }
        calculateLoan()
    }

    private fun setTotalAmount(amount: String) {
        val installmentAmount = _state.value.installmentAmount.toLongOrNull() ?: 0
        val totalAmount = amount.toLongOrNull() ?: 0

        var totalInstallments = _state.value.totalInstallments
        var showWarning = false

        if (installmentAmount > 0 && totalAmount > 0) {
            totalInstallments = (totalAmount / installmentAmount).toString()
            showWarning = totalAmount % installmentAmount != 0L
        }

        _state.update {
            it.copy(
                totalAmount = amount,
                totalInstallments = totalInstallments,
                calculateTotalFromCount = amount.isBlank(),
                showMismatchWarning = showWarning
            )
        }
    }

    private fun setInstallmentAmount(amount: String) {
        val current = _state.value
        val installmentAmount = amount.toLongOrNull() ?: 0
        val count = current.totalInstallments.toLongOrNull() ?: 0
        if (current.calculateTotalFromCount) {
            val calculatedTotal = safeMultiply(installmentAmount, count)
            _state.update {
                it.copy(
                    installmentAmount = amount,
                    totalAmount = calculatedTotal?.toString().orEmpty(),
                    showMismatchWarning = installmentAmount > 0 && count > 0 && calculatedTotal == null
                )
            }
        } else {
            val totalAmount = current.totalAmount.toLongOrNull() ?: 0
            val updatedCount = if (installmentAmount > 0 && totalAmount > 0)
                (totalAmount / installmentAmount).toString() else current.totalInstallments
            _state.update {
                it.copy(
                    installmentAmount = amount,
                    totalInstallments = updatedCount,
                    showMismatchWarning = installmentAmount > 0 && totalAmount % installmentAmount != 0L
                )
            }
        }
    }

    private fun safeMultiply(a: Long, b: Long): Long? = safeMultiplyPositive(a, b)

    private fun setTotalInstallments(total: String) {
        val installmentAmount = _state.value.installmentAmount.toLongOrNull() ?: 0
        val count = total.toLongOrNull() ?: 0
        val totalAmount = safeMultiply(installmentAmount, count)
        val overflow = installmentAmount > 0L && count > 0L && totalAmount == null

        _state.update {
            it.copy(
                totalInstallments = total,
                calculateTotalFromCount = true,
                totalAmount = when {
                    totalAmount != null -> totalAmount.toString()
                    overflow -> ""
                    else -> it.totalAmount
                },
                showMismatchWarning = overflow
            )
        }
    }

    private fun calculateLoan(calculateInstallment: Boolean = true) {
        val s = _state.value
        val result = calculateLoanOutcome(
            amount = s.loanAmount.toLongOrNull() ?: 0L,
            count = s.loanCount.toLongOrNull() ?: 0L,
            customInstallmentAmount = s.loanInstallmentAmount.toLongOrNull() ?: 0L,
            calculateInstallment = calculateInstallment
        )

        _state.update {
            it.copy(
                loanInstallmentAmount = if (result.installmentAmount > 0L) result.installmentAmount.toString() else "",
                loanTotalPayment = result.totalPayment,
                loanTotalInterest = result.totalInterest,
                loanHasRemainder = result.hasRemainder,
                loanHasOverflow = result.isOverflow
            )
        }
    }

    private fun applyLoan() {
        val s = _state.value
        val installmentAmount = s.loanInstallmentAmount.toLongOrNull() ?: 0L
        val count = s.loanCount.toIntOrNull() ?: 0
        val totalPayment = safeMultiply(installmentAmount, count.toLong()) ?: return
        if (totalPayment <= 0L || s.loanTotalPayment != totalPayment || installmentAmount <= 0L || count <= 0) return

        _state.update {
            it.copy(
                totalAmount = totalPayment.toString(),
                installmentAmount = installmentAmount.toString(),
                totalInstallments = count.toString(),
                calculateTotalFromCount = true,
                showMismatchWarning = false
            )
        }
    }

    private fun setStartDate(selectedDate: Long) {
        val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
        _state.update { state ->
            val previous = kotlinx.datetime.Instant.fromEpochMilliseconds(state.startDate)
            val chosen = kotlinx.datetime.Instant.fromEpochMilliseconds(selectedDate)
            val dayShift = previous.toLocalDateTime(zone).date.daysUntil(chosen.toLocalDateTime(zone).date)
            if (dayShift == 0) state else state.copy(
                startDate = previous.plus(dayShift, DateTimeUnit.DAY, zone).toEpochMilliseconds(),
                nextDueDate = kotlinx.datetime.Instant.fromEpochMilliseconds(state.nextDueDate)
                    .plus(dayShift, DateTimeUnit.DAY, zone).toEpochMilliseconds()
            )
        }
    }

    private fun setReminderTime(hour: Int, minute: Int) {
        val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
        fun withTime(timestamp: Long): Long = kotlinx.datetime.Instant.fromEpochMilliseconds(timestamp)
            .toPersianDateTime(zone).copy(hour = hour, minute = minute, second = 0).toEpochMilliseconds(zone)
        _state.update { it.copy(startDate = withTime(it.startDate), nextDueDate = withTime(it.nextDueDate)) }
    }

    private fun reset() {
        _state.value = AddInstallmentState(
            mostUsedCategories = _state.value.mostUsedCategories,
            mostUsedSources = _state.value.mostUsedSources,
            mostUsedTags = _state.value.mostUsedTags,
            mostUsedPersons = _state.value.mostUsedPersons,
            startDate = Clock.System.now().toEpochMilliseconds(),
            nextDueDate = Clock.System.now().toEpochMilliseconds()
        )
    }

    private fun loadInstallment(installmentId: Long) {
        viewModelScope.launch {
            val installmentWithRelations = installmentUseCases.getInstallmentUseCase(installmentId) ?: return@launch
            val installment = installmentWithRelations.installment
            _state.update {
                it.copy(
                    installmentId = installment.id,
                    title = installment.title,
                    totalAmount = installment.totalAmount.toString(),
                    installmentAmount = installment.installmentAmount.toString(),
                    currencyCode = installment.currencyCode,
                    totalInstallments = installment.totalInstallments.toString(),
                    calculateTotalFromCount = installment.totalAmount ==
                        safeMultiply(installment.installmentAmount, installment.totalInstallments.toLong()),
                    paidInstallments = installment.paidInstallments.toString(),
                    category = installmentWithRelations.category,
                    source = installmentWithRelations.source,
                    tags = installmentWithRelations.tags.toSet(),
                    persons = installmentWithRelations.persons.toSet(),
                    startDate = installment.startDate,
                    nextDueDate = installment.nextDueDate,
                    isCompleted = installment.isCompleted,
                    reminderEnabled = installment.reminderEnabled,
                    postAsTransaction = installment.postAsTransaction,
                    frequency = installment.frequency,
                    description = installment.description ?: ""
                )
            }
        }
    }

    private fun submit(intent: AddInstallmentIntent.Submit) {
        val s = _state.value
        if (s.isLoading) return
        if (!isValidInstallmentSubmission(
                title = s.title,
                installmentAmountText = s.installmentAmount,
                totalInstallmentsText = s.totalInstallments,
                paidInstallmentsText = s.paidInstallments,
                totalAmountText = s.totalAmount,
                hasCategory = s.category != null,
                hasSource = s.source != null
            )
        ) {
            viewModelScope.launch { _effects.send(AddInstallmentEffect.Error(getString(Res.string.fill_all_field))) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val installment = Installment(
                    id = s.installmentId ?: 0,
                    title = s.title,
                    totalAmount = s.totalAmount.toLongOrNull()
                        ?: requireNotNull(safeMultiply(s.installmentAmount.toLong(), s.totalInstallments.toLong())),
                    currencyCode = s.currencyCode ?: "IRT",
                    installmentAmount = s.installmentAmount.toLongOrNull() ?: 0,
                    totalInstallments = s.totalInstallments.toIntOrNull() ?: 1,
                    paidInstallments = s.paidInstallments.toIntOrNull() ?: 0,
                    categoryId = requireNotNull(s.category?.id),
                    sourceId = requireNotNull(s.source?.id),
                    startDate = s.startDate,
                    nextDueDate = if (s.installmentId != null) s.nextDueDate else s.startDate,
                    isCompleted = s.isCompleted,
                    reminderEnabled = s.reminderEnabled,
                    postAsTransaction = s.postAsTransaction,
                    frequency = s.frequency,
                    description = s.description
                )
                val tagIds = s.tags.mapNotNull { it.id }
                val personIds = s.persons.mapNotNull { it.id }

                if (s.installmentId != null) {
                    installmentUseCases.updateInstallmentUseCase(
                        installment = installment,
                        tagIds = tagIds,
                        personIds = personIds,
                        reminderTitle = intent.reminderTitle,
                        reminderMessage = intent.reminderMessage
                    )
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.InstallmentUpdated)
                } else {
                    installmentUseCases.addInstallmentUseCase(
                        installment = installment,
                        tagIds = tagIds,
                        personIds = personIds,
                        reminderTitle = intent.reminderTitle,
                        reminderMessage = intent.reminderMessage
                    )
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.InstallmentCreated)
                }
                _effects.send(AddInstallmentEffect.Success)
            } catch (e: Exception) {
                _effects.send(AddInstallmentEffect.Error(getString(Res.string.transaction_failed)))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}
