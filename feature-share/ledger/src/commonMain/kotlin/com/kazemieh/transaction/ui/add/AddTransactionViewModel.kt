package com.kazemieh.transaction.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.SmsDraft
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.ImageStorage
import com.kazemieh.common.persiandatetime.extensions.toEpochMilliseconds
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import com.kazemieh.common.persiandatetime.extensions.toDateString
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.domain.repository.SmsDraftRepository
import com.kazemieh.domain.usecase.TransactionUseCaseGroup
import com.kazemieh.domain.usecase.resolveSmsSource
import com.kazemieh.domain.usecase.isSmsSourceCurrencyCompatible
import com.kazemieh.domain.usecase.reviewSmsAmount
import com.kazemieh.domain.usecase.SmsAmountReview
import com.kazemieh.jalali.JalaliCalendar
import com.kazemieh.money.Currency
import com.kazemieh.preferences.FinTrackPreferences
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.msg_mandatory_fields_error
import fintrack.core.designsystem.generated.resources.transaction_failed
import fintrack.core.designsystem.generated.resources.sms_source_currency_incompatible
import fintrack.core.designsystem.generated.resources.sms_amount_review_required
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class AddTransactionViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val transactionUseCaseGroup: TransactionUseCaseGroup,
    private val imageStorage: ImageStorage,
    private val smsDraftRepository: SmsDraftRepository,
    private val goalRepository: com.kazemieh.domain.repository.GoalRepository,
    private val preferenceUseCases: com.kazemieh.domain.usecase.PreferenceUseCases
) : ViewModel() {

    private val _state = MutableStateFlow(AddTransactionState())
    val state: StateFlow<AddTransactionState> = _state.asStateFlow()

    private val _effect = Channel<AddTransactionEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private val _typeFlow = MutableStateFlow<TransactionType?>(TransactionType.EXPENSE)
    private var prefillGeneration = 0
    private var categoryGeneration = 0

    init {
        _typeFlow
            .flatMapLatest { type ->
                transactionUseCaseGroup.observeMostUsedCategoriesUseCase(type)
            }
            .onEach { categories ->
                _state.update { it.copy(mostUsedCategories = categories) }
            }
            .launchIn(viewModelScope)

        transactionUseCaseGroup.observeMostUsedSourcesUseCase()
            .onEach { sources ->
                _state.update { it.copy(mostUsedSources = sources) }
            }
            .launchIn(viewModelScope)

        transactionUseCaseGroup.observeMostUsedTagsUseCase()
            .onEach { tags ->
                _state.update { it.copy(mostUsedTags = tags) }
            }
            .launchIn(viewModelScope)

        transactionUseCaseGroup.observeMostUsedPersonsUseCase()
            .onEach { persons ->
                _state.update { it.copy(mostUsedPersons = persons) }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: AddTransactionIntent) {
        when (intent) {
            AddTransactionIntent.Review -> _state.update {
                val valid = (it.amount.toLongOrNull() ?: 0L) > 0L && it.smsAmountReview == null
                it.copy(isReviewing = valid, isAmountError = !valid)
            }
            AddTransactionIntent.ReturnToAmount -> _state.update { it.copy(isReviewing = false) }
            is AddTransactionIntent.AmountKey -> _state.update { current ->
                // Multiple taps can arrive before Compose has rendered the previous digit.
                if (current.isLoading || current.isReviewing) return@update current
                val next = current.amount.afterKey(intent.digits)
                if (next == current.amount) current
                else current.copy(amount = next, smsAmountReview = null, isAmountError = false)
            }

            is AddTransactionIntent.SetAmount -> _state.update {
                it.copy(
                    amount = intent.amount,
                    smsAmountReview = null,
                    isAmountError = false
                )
            }

            is AddTransactionIntent.SetAmountTransfer -> _state.update { it.copy(amountTransfer = intent.amount) }
            AddTransactionIntent.UseSuggestedSmsAmount -> {
                val suggested = _state.value.smsAmountReview?.suggestedAmountInRials
                if (suggested != null) {
                    val currency = Currency.valueOf(preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_CURRENCY, ""))
                    _state.update { it.copy(
                        amount = (if (currency.code == "IRT") suggested / 10 else suggested).toString(),
                        smsAmountReview = null, isAmountError = false
                    ) }
                }
            }
            AddTransactionIntent.ConfirmEnteredSmsAmount -> _state.update {
                it.copy(smsAmountReview = null, isAmountError = false)
            }
            is AddTransactionIntent.SetCategory -> {
                ++categoryGeneration
                _state.update {
                    it.copy(
                        category = intent.category,
                        isCategoryError = false,
                        sheetStack = it.sheetStack.dropLast(1)
                    )
                }
            }

            is AddTransactionIntent.ApplySmsDraft -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.SmsDraftApplied)
                if (intent.draft.type != _state.value.transactionType) onTypeChanged(intent.draft.type)
                _state.update {
                    val currency = Currency.valueOf(
                        preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_CURRENCY, "")
                    )
                    val amount = if (currency.code == "IRT") intent.draft.amount / 10 else intent.draft.amount
                    it.copy(
                        amount = amount.toString(),
                        description = intent.draft.body,
                        timeStamp = intent.draft.timeStamp,
                        date = intent.draft.date,
                        smsDraft = intent.draft,
                        smsAmountReview = reviewSmsAmount(intent.draft),
                        relatedSmsDrafts = emptyList() // clear banner
                    )
                }
            }
            is AddTransactionIntent.SetSource -> {
                _state.update {
                    it.copy(
                        source = intent.source,
                        isSourceManuallySelected = true,
                        isSourceError = false,
                        sheetStack = it.sheetStack.dropLast(1)
                    )
                }
                viewModelScope.launch {
                    val unusedDrafts = smsDraftRepository.observeUnusedSmsDrafts().firstOrNull() ?: emptyList()
                    val sources = transactionUseCaseGroup.observeSourcesUseCase().firstOrNull().orEmpty()
                    val matchingDrafts = unusedDrafts.filter { draft ->
                        intent.source?.id != null && resolveSmsSource(draft, sources)?.id == intent.source.id
                    }
                    _state.update {
                        if (it.source?.id == intent.source?.id) it.copy(relatedSmsDrafts = matchingDrafts) else it
                    }
                }
            }

            is AddTransactionIntent.SetSourceEnd -> _state.update {
                it.copy(
                    sourceEnd = intent.source,
                    isSourceEndError = false,
                    sheetStack = it.sheetStack.dropLast(1)
                )
            }

            is AddTransactionIntent.SetTags -> _state.update {
                it.copy(
                    tags = intent.tags,
                    sheetStack = it.sheetStack.dropLast(1)
                )
            }

            is AddTransactionIntent.SetPerson -> _state.update {
                it.copy(
                    persons = intent.persons,
                    sheetStack = it.sheetStack.dropLast(1)
                )
            }

            is AddTransactionIntent.SetDate -> _state.update {
                val timeZone = TimeZone.currentSystemDefault()
                val selectedDate = Instant.fromEpochMilliseconds(intent.timeStamp).toPersianDateTime(timeZone)
                val currentDateTime = Instant.fromEpochMilliseconds(it.timeStamp).toPersianDateTime(timeZone)
                it.copy(
                    date = intent.date,
                    timeStamp = selectedDate.copy(
                        hour = currentDateTime.hour,
                        minute = currentDateTime.minute,
                        second = currentDateTime.second
                    ).toEpochMilliseconds(timeZone),
                    sheetStack = it.sheetStack.dropLast(1)
                )
            }

            is AddTransactionIntent.SetTime -> _state.update {
                val tz = TimeZone.currentSystemDefault()
                val pdt = Instant.fromEpochMilliseconds(it.timeStamp).toPersianDateTime(tz)
                val newTs = pdt.copy(hour = intent.hour, minute = intent.minute, second = 0).toEpochMilliseconds(tz)
                it.copy(timeStamp = newTs)
            }

            is AddTransactionIntent.SetDescription -> _state.update { it.copy(description = intent.description) }
            is AddTransactionIntent.SetPhoto -> _state.update { it.copy(photoBytes = intent.bytes, isPhotoChanged = true) }
            AddTransactionIntent.Submit -> {
                if (validateAndUpdateErrors()) {
                    submitTransaction()
                } else {
                    val message = when {
                        _state.value.smsAmountReview != null -> Res.string.sms_amount_review_required
                        _state.value.smsDraft != null && _state.value.source != null && _state.value.isSourceError -> Res.string.sms_source_currency_incompatible
                        else -> Res.string.msg_mandatory_fields_error
                    }
                    viewModelScope.launch {
                        SnackbarController.showMessage(UiText.StringResourceText(message))
                    }
                }
            }

            is AddTransactionIntent.FetchDefaultData -> fetchDefaultData(
                intent.transactionWithRelations,
                intent.smsDraft
            )
            is AddTransactionIntent.PrefillFromTemplate -> prefillFromTemplate(intent.template)
            AddTransactionIntent.OnDismiss -> viewModelScope.launch {
                _effect.send(
                    AddTransactionEffect.OnDismiss
                )
            }

            is AddTransactionIntent.SelectedType -> onTypeChanged(intent.selectedTransactionType)
            is AddTransactionIntent.ToggleSheet -> toggleSheet(intent.sheet)
            AddTransactionIntent.PopSheet -> popSheet()
            AddTransactionIntent.ClearSheets -> clearSheets()
            AddTransactionIntent.Delete -> deleteTransaction()
        }
    }

    private fun deleteTransaction() {
        val current = _state.value
        val transaction = current.oldTransaction ?: return
        if (current.isLoading) return
        _state.update { it.copy(isLoading = true, submissionError = null) }
        viewModelScope.launch {
            try {
                transactionUseCaseGroup.deleteTransactionUseCase(transaction)
                transaction.photoPath?.let { deletePhotoAfterWrite(it) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.TransactionDeleted)
                _effect.send(AddTransactionEffect.AddedTransaction)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureActionFailed("transaction_delete", "delete_failed"))
                _state.update { it.copy(submissionError = UiText.StringResourceText(Res.string.transaction_failed)) }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun fetchDefaultData(
        transactionWithRelations: TransactionWithRelations?,
        smsDraft: SmsDraft? = null
    ) {
        val generation = ++prefillGeneration
        val categoryRequest = ++categoryGeneration
        if (transactionWithRelations == null) {
            val today = JalaliCalendar()
            val currencyValue = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_CURRENCY, "")
            val currency = Currency.valueOf(currencyValue)
            val prefilledAmount = smsDraft?.amount?.let { 
                if (currency.code == "IRT") (it / 10).toString() else it.toString()
            } ?: ""
            
            _state.update { 
                freshFormState(it).copy(
                    date = smsDraft?.date?.takeIf(String::isNotBlank)
                        ?: smsDraft?.let { draft -> Instant.fromEpochMilliseconds(draft.timeStamp)
                            .toPersianDateTime(TimeZone.currentSystemDefault()).toDateString() }
                        ?: "${today.day.toPersianDigits()} / ${today.monthString} / ${today.year.toPersianDigits()}",
                    timeStamp = smsDraft?.timeStamp ?: Clock.System.now().toEpochMilliseconds(),
                    description = smsDraft?.body.orEmpty(),
                    smsDraft = smsDraft,
                    smsAmountReview = smsDraft?.let(::reviewSmsAmount),
                    isSourceManuallySelected = false,
                    amount = prefilledAmount,
                    transactionType = smsDraft?.type ?: TransactionType.EXPENSE
                )
            }
            _typeFlow.value = smsDraft?.type ?: TransactionType.EXPENSE
            viewModelScope.launch {
                val defaultSource = transactionUseCaseGroup.getDefaultFinancialSourceUseCase()
                val detectedSource = smsDraft?.let { draft ->
                    resolveSmsSource(draft, transactionUseCaseGroup.observeSourcesUseCase().firstOrNull().orEmpty())
                }
                
                // A dashboard shortcut can switch type while the source is still loading.
                val initialCategory = if (categoryRequest == categoryGeneration) {
                    smsDraft?.categoryId?.let { transactionUseCaseGroup.getCategoryUseCase(it) }
                        ?.takeIf { it.type == smsDraft.type }
                        ?: transactionUseCaseGroup.getDefaultCategoryUseCase(smsDraft?.type ?: TransactionType.EXPENSE)
                } else null

                _state.update {
                    if (generation != prefillGeneration) it else it.copy(
                        source = if (it.isSourceManuallySelected) it.source else
                            if (smsDraft != null) detectedSource else defaultSource,
                        category = if (categoryRequest == categoryGeneration) initialCategory else it.category
                    )
                }
            }
            return
        }
        _state.update {
            freshFormState(it).copy(
                oldTransaction = transactionWithRelations.transaction,
                amount = transactionWithRelations.transaction.amount.toString(),
                amountTransfer = transactionWithRelations.transaction.amountTransfer.toString(),
                description = transactionWithRelations.transaction.description ?: "",
                date = transactionWithRelations.transaction.date,
                timeStamp = transactionWithRelations.transaction.timeStamp,
                transactionType = transactionWithRelations.transaction.type,
                category = transactionWithRelations.category,
                source = transactionWithRelations.source,
                sourceEnd = transactionWithRelations.sourceEnd,
                tags = transactionWithRelations.tags.toSet(),
                persons = transactionWithRelations.persons.toSet(),
                photoBytes = null // We will load it below
            )
        }
        _typeFlow.value = transactionWithRelations.transaction.type

        transactionWithRelations.transaction.photoPath?.let { path ->
            viewModelScope.launch {
                val bytes = imageStorage.loadImage(path)
                _state.update { if (generation == prefillGeneration && !it.isPhotoChanged) it.copy(photoBytes = bytes) else it }
            }
        }
    }

    private fun freshFormState(current: AddTransactionState) = AddTransactionState(
        mostUsedCategories = current.mostUsedCategories,
        mostUsedSources = current.mostUsedSources,
        mostUsedTags = current.mostUsedTags,
        mostUsedPersons = current.mostUsedPersons
    )

    /** Prefills the form from a past transaction as a starting point for a *new* entry
     *  (today's date, no [AddTransactionState.oldTransaction]) rather than editing it. */
    private fun prefillFromTemplate(template: TransactionWithRelations) {
        ++prefillGeneration
        ++categoryGeneration
        val today = JalaliCalendar()
        _state.value = AddTransactionState(
            date = "${today.day.toPersianDigits()} / ${today.monthString} / ${today.year.toPersianDigits()}",
            timeStamp = today.toTimestamp(),
            mostUsedCategories = _state.value.mostUsedCategories,
            mostUsedSources = _state.value.mostUsedSources,
            mostUsedTags = _state.value.mostUsedTags,
            mostUsedPersons = _state.value.mostUsedPersons,
            amount = template.transaction.amount.toString(),
            amountTransfer = template.transaction.amountTransfer.toString(),
            description = template.transaction.description ?: "",
            transactionType = template.transaction.type,
            category = template.category,
            source = template.source,
            sourceEnd = template.sourceEnd,
            tags = template.tags.toSet(),
            persons = template.persons.toSet()
        )
        analytics.track(com.kazemieh.common.analytics.ProductEvent.TransactionDuplicateClicked)
        _typeFlow.value = template.transaction.type
    }

    private fun submitTransaction() {
        val current = _state.value
        if (current.isLoading) return
        _state.update { it.copy(isLoading = true, submissionError = null) }

        viewModelScope.launch {
            var savedNewPhotoPath: String? = null
            var committed = false
            try {
                savedNewPhotoPath = if (current.isPhotoChanged || current.oldTransaction == null) {
                    current.photoBytes?.let { imageStorage.saveImage(it) }
                } else null
                val committedPhotoPath = if (current.isPhotoChanged || current.oldTransaction == null)
                    savedNewPhotoPath else current.oldTransaction.photoPath
                val amountValue = current.amount.toLongOrNull() ?: 0L
                // `amountTransfer` represents an optional transfer fee (`balanceImpact` debits
                // `amount + amountTransfer` from source and credits `amount` to destination).
                // It must default to 0 rather than mirroring `amountValue`, otherwise every
                // plain transfer double-debits the source account.
                val amountTransferValue = if (current.transactionType == TransactionType.TRANSFER) {
                    current.amountTransfer?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                } else {
                    0L
                }

                val currencyValue = Currency.valueOf(
                    preferenceUseCases.getStringPreference(
                        com.kazemieh.preferences.FinTrackPreferences.PREF_CURRENCY,
                        "IRT"
                    )
                ).code

                val transaction = Transaction(
                    id = current.oldTransaction?.id ?: 0,
                    currencyCode = current.oldTransaction?.currencyCode ?: currencyValue,
                    amount = amountValue,
                    amountTransfer = amountTransferValue,
                    categoryId = current.category?.id ?: 0,
                    sourceId = current.source?.id ?: 0,
                    sourceEndId = current.sourceEnd?.id,
                    relatedDebtId = current.oldTransaction?.relatedDebtId,
                    description = current.description,
                    photoPath = committedPhotoPath,
                    timeStamp = current.timeStamp,
                    type = current.transactionType,
                    date = current.date ?: ""
                )

                val tagIds = current.tags?.mapNotNull { it.id } ?: emptyList()
                val personIds = current.persons?.mapNotNull { it.id } ?: emptyList()

                val id = if (current.oldTransaction == null) {
                    val newId = transactionUseCaseGroup.addTransactionUseCase(transaction, tagIds, personIds,
                        smsDraftId = current.smsDraft?.id)
                    newId
                } else {
                    val updatedId = transactionUseCaseGroup.updateTransactionUseCase(
                        current.oldTransaction,
                        transaction,
                        tagIds,
                        personIds
                    )
                    updatedId
                }
                if (id > 0) {
                    committed = true
                    if (current.oldTransaction == null) {
                        analytics.track(com.kazemieh.common.analytics.ProductEvent.TransactionCreated(transaction.type.name))
                    } else {
                        analytics.track(com.kazemieh.common.analytics.ProductEvent.TransactionUpdated)
                    }
                    current.oldTransaction?.photoPath?.let { oldPath ->
                        if (oldPath != committedPhotoPath) {
                            deletePhotoAfterWrite(oldPath)
                        }
                    }
                    if (current.oldTransaction == null && current.transactionType == TransactionType.EXPENSE) {
                        applyRoundUp(amountValue.toLong())
                    }
                    _effect.send(AddTransactionEffect.AddedTransaction)
                } else {
                    savedNewPhotoPath?.let { deletePhotoAfterWrite(it) }
                    _state.update { it.copy(submissionError = UiText.StringResourceText(Res.string.transaction_failed)) }
                }
            } catch (e: CancellationException) {
                if (!committed) savedNewPhotoPath?.let { deletePhotoAfterWrite(it) }
                throw e
            } catch (e: Exception) {
                if (committed) {
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureActionFailed("transaction_submit", "post_commit_failed"))
                    _effect.send(AddTransactionEffect.AddedTransaction)
                } else {
                    savedNewPhotoPath?.let { deletePhotoAfterWrite(it) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureActionFailed("transaction_submit", "write_failed"))
                    _state.update { it.copy(submissionError = UiText.StringResourceText(Res.string.transaction_failed)) }
                }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun deletePhotoAfterWrite(path: String) {
        try {
            imageStorage.deleteImage(path)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureActionFailed("transaction_photo_cleanup", "cleanup_failed"))
        }
    }

    /** Rounds a new expense up to the configured unit and deposits the difference
     *  into the user's chosen savings goal, if round-up is enabled. */
    private suspend fun applyRoundUp(expenseAmount: Long) {
        val enabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_ROUNDUP_ENABLED, false)
        if (!enabled) return
        val goalId = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_ROUNDUP_GOAL_ID, "").toLongOrNull() ?: return
        val unit = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_ROUNDUP_UNIT, "5000").toLongOrNull() ?: 5000L
        if (unit <= 0 || expenseAmount <= 0) return

        val remainder = expenseAmount % unit
        if (remainder == 0L) return
        val roundUpAmount = unit - remainder

        val goal = goalRepository.getGoalById(goalId) ?: return
        goalRepository.updateGoal(goal.copy(savedAmount = goal.savedAmount + roundUpAmount))
    }

    private fun toggleSheet(sheet: AddTransactionSheet) {
        _state.update { it.copy(sheetStack = it.sheetStack + sheet) }
    }

    private fun popSheet() {
        _state.update { it.copy(sheetStack = it.sheetStack.dropLast(1)) }
    }

    private fun clearSheets() {
        _state.update { it.copy(sheetStack = emptyList()) }
    }

    private fun validateAndUpdateErrors(): Boolean {
        val current = _state.value
        // Amount is stored as Int; reject values that don't fit so they aren't silently
        // truncated to 0 on save (toIntOrNull returns null for out-of-range values).
        val amountLong = current.amount.toLongOrNull()
        val isAmountError = amountLong == null || amountLong <= 0L || current.smsAmountReview != null
        val isCategoryError =
            current.transactionType != TransactionType.TRANSFER && current.category == null
        val incompatibleSmsCurrency = current.smsDraft != null && current.source != null &&
            !isSmsSourceCurrencyCompatible(current.source, Currency.valueOf(
                preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_CURRENCY, "")).code)
        val isSourceError = current.source == null || incompatibleSmsCurrency
        val isSourceEndError =
            current.transactionType == TransactionType.TRANSFER && current.sourceEnd == null

        _state.update {
            it.copy(
                isAmountError = isAmountError,
                isCategoryError = isCategoryError,
                isSourceError = isSourceError,
                isSourceEndError = isSourceEndError
            )
        }

        return !isAmountError && !isCategoryError && !isSourceError && !isSourceEndError
    }

    private fun onTypeChanged(type: TransactionType) {
        if (type == TransactionType.TRANSFER && _typeFlow.value != TransactionType.TRANSFER) {
            analytics.track(com.kazemieh.common.analytics.ProductEvent.SourceTransferInitiated)
        }
        val request = ++categoryGeneration
        _typeFlow.value = type
        _state.update { it.copy(transactionType = type, category = null, isCategoryError = false) }
        viewModelScope.launch {
            if (request != categoryGeneration) return@launch
            val defaultCategory = transactionUseCaseGroup.getDefaultCategoryUseCase(type)
            _state.update {
                if (request != categoryGeneration) it else it.copy(category = defaultCategory)
            }
        }
    }
}

data class AddTransactionState(
    val submissionError: UiText? = null,
    val amount: String = "",
    val amountTransfer: String? = null,
    val description: String = "",
    val date: String? = null,
    val timeStamp: Long = 0,
    val transactionType: TransactionType = TransactionType.EXPENSE,
    val category: Category? = null,
    val source: Source? = null,
    val isSourceManuallySelected: Boolean = false,
    val sourceEnd: Source? = null,
    val tags: Set<Tag>? = emptySet(),
    val persons: Set<Person>? = emptySet(),
    val photoBytes: ByteArray? = null,
    val isPhotoChanged: Boolean = false,
    val isReviewing: Boolean = false,
    val isAmountError: Boolean = false,
    val isCategoryError: Boolean = false,
    val isSourceError: Boolean = false,
    val isSourceEndError: Boolean = false,
    val isLoading: Boolean = false,
    val sheetStack: List<AddTransactionSheet> = emptyList(),
    val oldTransaction: Transaction? = null,
    val smsDraft: SmsDraft? = null,
    val smsAmountReview: SmsAmountReview? = null,
    val relatedSmsDrafts: List<SmsDraft> = emptyList(),
    val listTransactionType: List<TransactionType> = TransactionType.entries,
    val mostUsedCategories: List<Category> = emptyList(),
    val mostUsedSources: List<Source> = emptyList(),
    val mostUsedTags: List<Tag> = emptyList(),
    val mostUsedPersons: List<Person> = emptyList()
)

val AddTransactionState.topSheet: AddTransactionSheet?
    get() = sheetStack.lastOrNull()

sealed interface AddTransactionIntent {
    data object Review : AddTransactionIntent
    data object ReturnToAmount : AddTransactionIntent
    data object UseSuggestedSmsAmount : AddTransactionIntent
    data object ConfirmEnteredSmsAmount : AddTransactionIntent
    // A null key is backspace.
    data class AmountKey(val digits: String?) : AddTransactionIntent
    data class SetAmount(val amount: String) : AddTransactionIntent
    data class SetAmountTransfer(val amount: String) : AddTransactionIntent
    data class SetCategory(val category: Category?) : AddTransactionIntent
    data class SetSource(val source: Source?) : AddTransactionIntent
    data class SetSourceEnd(val source: Source?) : AddTransactionIntent
    data class SetTags(val tags: Set<Tag>?) : AddTransactionIntent
    data class SetPerson(val persons: Set<Person>?) : AddTransactionIntent
    data class SetDate(val date: String, val timeStamp: Long) : AddTransactionIntent
    data class SetTime(val hour: Int, val minute: Int) : AddTransactionIntent
    data class SetDescription(val description: String) : AddTransactionIntent
    data class SetPhoto(val bytes: ByteArray?) : AddTransactionIntent
    data object Submit : AddTransactionIntent
    data class FetchDefaultData(
        val transactionWithRelations: TransactionWithRelations?,
        val smsDraft: SmsDraft? = null
    ) : AddTransactionIntent
    data class PrefillFromTemplate(val template: TransactionWithRelations) : AddTransactionIntent

    data object OnDismiss : AddTransactionIntent
    data class SelectedType(val selectedTransactionType: TransactionType) : AddTransactionIntent
    data class ToggleSheet(val sheet: AddTransactionSheet) : AddTransactionIntent
    data object PopSheet : AddTransactionIntent
    data object ClearSheets : AddTransactionIntent
    data object Delete : AddTransactionIntent
    data class ApplySmsDraft(val draft: SmsDraft) : AddTransactionIntent
}

sealed interface AddTransactionSheet {
    data object SourcePicker : AddTransactionSheet
    data object SourceEndPicker : AddTransactionSheet
    data object CategoryPicker : AddTransactionSheet
    data object TagPicker : AddTransactionSheet
    data object PersonPicker : AddTransactionSheet
    data object DatePicker : AddTransactionSheet
    data object TimePicker : AddTransactionSheet
    data object DeleteConfirmation : AddTransactionSheet
    data object Calculator : AddTransactionSheet
    data object SmsPicker : AddTransactionSheet
}

sealed interface AddTransactionEffect {
    data object AddedTransaction : AddTransactionEffect
    data object OnDismiss : AddTransactionEffect
}

internal fun String.afterKey(digits: String?): String {
    if (digits == null) return dropLast(1)
    if (digits != "000" && (digits.length != 1 || digits[0] !in '0'..'9')) return this
    val next = (this + digits).trimStart('0').ifEmpty { "0" }
    return if (next.length <= 12) next else this
}
