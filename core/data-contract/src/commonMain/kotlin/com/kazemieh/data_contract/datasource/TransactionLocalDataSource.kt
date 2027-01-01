package com.kazemieh.data_contract.datasource

import com.kazemieh.common.model.GroupBill
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.DebtSettlementResult
import com.kazemieh.common.model.FixedExpensePostingRequest
import com.kazemieh.common.model.InstallmentPaymentRequest
import com.kazemieh.common.model.CategorySum
import com.kazemieh.common.model.Page
import com.kazemieh.common.model.PageRequest
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import kotlinx.coroutines.flow.Flow

interface TransactionLocalDataSource {

    fun observeGroupBills(): Flow<List<GroupBill>>
    suspend fun saveGroupBill(bill: GroupBill): GroupBill
    suspend fun settleGroupShare(id: Long, member: Int): GroupBill

    suspend fun restoreGroupBill(bill: GroupBill)

    suspend fun completeInstallmentPayment(request: InstallmentPaymentRequest, transaction: Transaction?): Boolean

    suspend fun settleDebtAtomically(
        debtId: Long,
        postAsTransaction: Boolean,
        sourceId: Long?,
        categoryId: Long?,
        description: String,
        timeStamp: Long,
        settlementAmount: Long? = null,
        expectedDebt: com.kazemieh.common.model.Debt? = null
    ): DebtSettlementResult

    suspend fun addFixedExpenseTransactionWithBalance(request: FixedExpensePostingRequest, transaction: Transaction): Long

    suspend fun addSmsTransactionWithBalance(
        smsDraftId: Long,
        transaction: Transaction,
        tagIds: List<Long>,
        personIds: List<Long>,
        balanceDeltas: Map<Long, Long>
    ): Long

    suspend fun addTransactionWithBalance(
        transaction: Transaction,
        tagIds: List<Long>,
        personIds: List<Long>,
        balanceDeltas: Map<Long, Long>
    ): Long

    suspend fun updateTransactionWithBalance(
        transaction: Transaction,
        tagIds: List<Long>,
        personIds: List<Long>,
        balanceDeltas: Map<Long, Long>
    ): Long

    /** Remove the selected live rows and reverse their stored balance impacts atomically. */
    suspend fun deleteTransactionsWithBalance(ids: Set<Long>)

    suspend fun deleteTransactionWithBalance(
        transaction: Transaction,
        balanceDeltas: Map<Long, Long>
    )

    fun observeTransactions(
        transactionFilterParams: TransactionFilterParams,
        request: PageRequest
    ): Flow<Page<TransactionWithRelations>>

    fun observeExpenseCategoryTotals(from: Long, until: Long): Flow<List<com.kazemieh.common.model.ExpenseCategoryTotal>>
    fun observeCategorySums(transactionFilterParams: TransactionFilterParams): Flow<List<CategorySum>>

    suspend fun addCategory(category: Category): Long
    /** Selects an active category by ID, atomically within its current type and parent. */
    suspend fun setDefaultCategory(id: Long): Boolean
    suspend fun updateCategory(category: Category): Int
    /** Atomically selects an active source by ID without rewriting balances or bank details. */
    suspend fun setDefaultSource(id: Long): Boolean
    suspend fun updateSource(source: Source): Int
    suspend fun updateSource(id: Long, transform: (Source) -> Source): Int
    suspend fun updateTag(tag: Tag): Int
    suspend fun updatePerson(person: Person): Int
    suspend fun deleteCategory(category: Category, moveCategory: Category?)
    suspend fun deleteTag(deleteTag: Tag, moveTag: Tag?)
    suspend fun deletePerson(deletePerson: Person, movePerson: Person?)
    suspend fun deleteSource(deleteSource: Source, moveSource: Source?)
    suspend fun addSource(source: Source): Long
    suspend fun addTag(tag: Tag): Long
    fun observeCategories(type: TransactionType?, parentId: Long? = null): Flow<List<Category>>
    fun observeCategoriesFlat(type: TransactionType?): Flow<List<Category>>
    suspend fun getCategoryById(id: Long): Category?
    fun observeSources(): Flow<List<Source>>
    fun observeSource(sourceId: Long): Flow<Source?>
    suspend fun getSourceById(id: Long): Source?
    fun observeTags(): Flow<List<Tag>>
    suspend fun getTagById(id: Long): Tag?
    suspend fun adjustSourceBalance(id: Long, delta: Int)
    suspend fun getDefaultCategory(type: TransactionType): Category
    suspend fun getTransferCategory(): Category
    suspend fun getSourceByIdentifier(identifier: String): Source?
    suspend fun getDefaultSource(): Source?


    suspend fun addPerson(person: Person): Long
    fun observePersons(): Flow<List<Person>>
    suspend fun getPersonById(id: Long): Person?

    fun observeMostUsedCategories(type: TransactionType?, limit: Long): Flow<List<Category>>
    fun observeMostUsedSources(limit: Long): Flow<List<Source>>
    fun observeMostUsedTags(limit: Long): Flow<List<Tag>>
    fun observeMostUsedPersons(limit: Long): Flow<List<Person>>

    fun searchCategories(query: String): Flow<List<Category>>
    fun searchSources(query: String): Flow<List<Source>>
    fun searchPersons(query: String): Flow<List<Person>>
    fun searchTags(query: String): Flow<List<Tag>>

    suspend fun updateCategoryPosition(id: Long, position: Int)
    suspend fun updateSourcePosition(id: Long, position: Int)
    suspend fun updateTagPosition(id: Long, position: Int)
    suspend fun updatePersonPosition(id: Long, position: Int)

    suspend fun getTransactionAmountRange(): Pair<Long, Long>

    suspend fun getTransactionCount(): Long

    suspend fun getAllTransactions(): List<Transaction>
    suspend fun insertFullTransaction(transaction: Transaction)
    suspend fun getAllCategories(): List<Category>
    suspend fun insertFullCategory(category: Category)
    suspend fun getAllSources(): List<Source>
    suspend fun insertFullSource(source: Source)
    suspend fun getAllTags(): List<Tag>
    suspend fun insertFullTag(tag: Tag)
    suspend fun getAllPersons(): List<Person>
    suspend fun insertFullPerson(person: Person)

    suspend fun getModifiedTransactions(): List<Transaction>
    suspend fun markTransactionAsSynced(id: Long)
    suspend fun getModifiedCategories(): List<Category>
    suspend fun markCategoryAsSynced(id: Long)
    suspend fun getModifiedSources(): List<Source>
    suspend fun markSourceAsSynced(id: Long)
    suspend fun getModifiedTags(): List<Tag>
    suspend fun markTagAsSynced(id: Long)
    suspend fun getModifiedPersons(): List<Person>
    suspend fun markPersonAsSynced(id: Long)

    suspend fun physicallyDeleteTransaction(id: Long)
    suspend fun physicallyDeleteCategory(id: Long)
    suspend fun physicallyDeleteSource(id: Long)
    suspend fun physicallyDeleteTag(id: Long)
    suspend fun physicallyDeletePerson(id: Long)
}
