package com.kazemieh.data.repository

import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.data_contract.datasource.TransactionLocalDataSource
import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.preferences.FinTrackPreferences
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class SelectedCurrencyPersistenceTest {
    private val usd = """{"code":"USD","symbol":"$","displayName":"currency_name_usd"}"""
    private val preferences = Proxy.newProxyInstance(PreferenceRepository::class.java.classLoader,
        arrayOf(PreferenceRepository::class.java)) { _, method, args ->
        check(method.name == "getString")
        if (args[0] == FinTrackPreferences.PREF_CURRENCY) usd else args[1]
    } as PreferenceRepository

    @Test fun sourceCreationUsesTheCurrencySavedBySettings() = runBlocking {
        var saved: Source? = null
        val local = Proxy.newProxyInstance(TransactionLocalDataSource::class.java.classLoader,
            arrayOf(TransactionLocalDataSource::class.java)) { _, method, args ->
            check(method.name == "addSource")
            saved = args[0] as Source
            71L
        } as TransactionLocalDataSource
        val repository = TransactionRepositoryImpl(local, preferences)
        repository.addSource(Source(name = "USD cash", balance = 50, colorId = 1, iconId = 1))
        assertEquals("USD", saved!!.currencyCode)
        assertEquals(50L, saved!!.balance)
    }

    @Test fun transactionCreationUsesTheSameCanonicalCurrencySetting() = runBlocking {
        var saved: Transaction? = null
        val local = Proxy.newProxyInstance(TransactionLocalDataSource::class.java.classLoader,
            arrayOf(TransactionLocalDataSource::class.java)) { _, method, args ->
            check(method.name == "addTransactionWithBalance")
            saved = args[0] as Transaction
            72L
        } as TransactionLocalDataSource
        val repository = TransactionRepositoryImpl(local, preferences)
        repository.addTransactionWithBalance(Transaction(id = 0, amount = 50, categoryId = 1,
            sourceId = 1, type = TransactionType.INCOME, timeStamp = 1700000000000),
            emptyList(), emptyList(), mapOf(1L to 50L))
        assertEquals("USD", saved!!.currencyCode)
        assertEquals(50L, saved!!.amount)
    }
}
