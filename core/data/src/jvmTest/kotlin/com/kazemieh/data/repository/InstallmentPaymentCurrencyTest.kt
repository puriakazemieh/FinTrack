package com.kazemieh.data.repository

import com.kazemieh.common.model.*
import com.kazemieh.data_contract.datasource.TransactionLocalDataSource
import com.kazemieh.domain.repository.PreferenceRepository
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class InstallmentPaymentCurrencyTest {
    @Test fun atomicPaymentDoesNotReplaceTheSavedCurrencyWithCurrentPreference() = runBlocking {
        val model = Installment(id = 7, title = "USD", totalAmount = 300, installmentAmount = 100,
            totalInstallments = 3, paidInstallments = 0, categoryId = 1, sourceId = 1,
            startDate = 100, nextDueDate = 100, frequency = InstallmentFrequency.MONTHLY, currencyCode = "USD")
        val request = InstallmentPaymentRequest(model, 200)
        val transaction = Transaction(id = 0, amount = 100, currencyCode = "USD", categoryId = 1, sourceId = 1,
            type = TransactionType.EXPENSE)
        var writes = 0
        val local = proxy<TransactionLocalDataSource> { name, args ->
            assertEquals("completeInstallmentPayment", name)
            assertSame(request, args[0]); assertSame(transaction, args[1]); writes++; true
        }
        val preferences = proxy<PreferenceRepository> { name, args ->
            check(name == "getString" && args[0] == "recent_searches") { "Unexpected preference access $name" }
            ""
        }
        assertTrue(TransactionRepositoryImpl(local, preferences).completeInstallmentPayment(request, transaction))
        assertEquals(1, writes)
    }
    private inline fun <reified T> proxy(crossinline call: (String, Array<out Any?>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            call(method.name, args ?: emptyArray())
        } as T
}
