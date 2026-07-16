package com.myfinances.exchange.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * Integration tests for [RoomExchangeRateQuoteRepository] against an in-memory Room
 * database.
 *
 * Covers entity/domain mapping and the overwrite-on-same-key upsert behavior enforced by
 * the unique index on [ExchangeRateQuoteEntity].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomExchangeRateQuoteRepositoryTest {

    private lateinit var database: ExchangeDatabase
    private lateinit var repository: RoomExchangeRateQuoteRepository

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val date = LocalDate(2024, 6, 1)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = ExchangeDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()

        val sourceDao = database.exchangeRateSourceDao()
        runBlocking {
            sourceDao.insert(ExchangeRateSourceEntity(id = "bcv", name = "BCV", note = "Official", archivedAt = null))
            sourceDao.insert(ExchangeRateSourceEntity(id = "paralelo", name = "Paralelo", note = "Unofficial", archivedAt = null))
        }

        repository = RoomExchangeRateQuoteRepository(database.exchangeRateQuoteDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubQuote(id: String = "q1", rate: String = "38.10") = ExchangeRateQuote(
        id = id,
        sourceId = "bcv",
        baseCurrency = usd,
        quoteCurrency = ves,
        rate = BigDecimal.parseString(rate),
        effectiveDate = date,
    )

    @Test
    fun `upsert persists a new quote`() = runTest {
        repository.upsert(stubQuote())

        val quotes = repository.getAllQuotes().first()
        assertEquals(1, quotes.size)
        assertEquals(0, BigDecimal.parseString("38.10").compareTo(quotes.first().rate))
    }

    @Test
    fun `upsert with same source, pair, and date overwrites the prior quote`() = runTest {
        repository.upsert(stubQuote(id = "q1", rate = "38.10"))
        repository.upsert(stubQuote(id = "q2", rate = "39.00"))

        val quotes = repository.getAllQuotes().first()
        assertEquals(1, quotes.size)
        assertEquals(0, BigDecimal.parseString("39.00").compareTo(quotes.first().rate))
    }

    @Test
    fun `getQuotesForSource filters by sourceId`() = runTest {
        repository.upsert(stubQuote(id = "q1"))
        repository.upsert(
            ExchangeRateQuote(
                id = "q2",
                sourceId = "paralelo",
                baseCurrency = usd,
                quoteCurrency = ves,
                rate = BigDecimal.parseString("51.20"),
                effectiveDate = date,
            ),
        )

        val bcvQuotes = repository.getQuotesForSource("bcv").first()
        assertEquals(1, bcvQuotes.size)
        assertEquals("bcv", bcvQuotes.first().sourceId)
    }
}
