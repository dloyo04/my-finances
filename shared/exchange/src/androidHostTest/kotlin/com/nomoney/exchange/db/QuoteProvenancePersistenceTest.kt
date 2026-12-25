package com.nomoney.exchange.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.exchange.sync.ExchangeRateNetworkPort
import com.nomoney.exchange.sync.ExchangeRateSyncManager
import com.nomoney.exchange.sync.FetchedQuote
import com.nomoney.exchange.sync.NetworkMonitor
import com.nomoney.exchange.usecase.RecordExchangeRateQuoteUseCase
import com.nomoney.money.CurrencyCode
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuoteProvenancePersistenceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val date = LocalDate(2026, 7, 3)
    private val timestamp = Instant.parse("2026-07-02T16:00:00.123456789Z")

    @Test
    fun `sync persists actual source and verified instant separately from configured source and historical date`() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, ExchangeDatabase::class.java)
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        try {
            val sources = RoomExchangeRateSourceRepository(db.exchangeRateSourceDao())
            val quotes = RoomExchangeRateQuoteRepository(db.exchangeRateQuoteDao())
            sources.create(com.nomoney.exchange.domain.ExchangeRateSource("default-binance-usdt", "USDT"))
            val fetched = FetchedQuote(
                sourceId = "default-binance-usdt",
                baseCurrency = CurrencyCode("USDT"),
                quoteCurrency = CurrencyCode("VES"),
                rate = BigDecimal.parseString("51.20"),
                effectiveDate = date,
                actualSourceId = "default-paralelo",
                verifiedAt = timestamp,
            )
            val network = object : ExchangeRateNetworkPort {
                override suspend fun fetchQuotes() = Result.success(listOf(fetched))
            }
            val manager = ExchangeRateSyncManager(
                object : NetworkMonitor { override fun isConnected() = true },
                network,
                RecordExchangeRateQuoteUseCase(sources, quotes),
                idFactory = { "quote" },
            )

            assertTrue(manager.sync().isSuccess)
            val saved = quotes.getQuotesForSource("default-binance-usdt").first().single()
            assertEquals("default-binance-usdt", saved.sourceId)
            assertEquals("default-paralelo", saved.actualSourceId)
            assertEquals(timestamp, saved.verifiedAt)
            assertEquals(date, saved.effectiveDate)
            assertEquals(0, saved.rate.compareTo(BigDecimal.parseString("51.20")))

            RecordExchangeRateQuoteUseCase(sources, quotes)(
                id = "manual",
                sourceId = "default-binance-usdt",
                baseCurrency = CurrencyCode("USDT"),
                quoteCurrency = CurrencyCode("VES"),
                rate = BigDecimal.parseString("52.00"),
                effectiveDate = date,
            )
            val replacement = quotes.getQuotesForSource("default-binance-usdt").first().single()
            assertEquals("manual", replacement.id)
            assertNull(replacement.actualSourceId)
            assertNull(replacement.verifiedAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration retains legacy quote and leaves provenance unknown`() = runTest {
        val directory = Files.createTempDirectory("exchange-migration-").toFile()
        val path = directory.resolve("exchange.db")
        try {
            SQLiteDatabase.openOrCreateDatabase(path, null).use { old ->
                old.execSQL("CREATE TABLE exchange_rate_sources (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, note TEXT, archived_at TEXT)")
                old.execSQL("CREATE TABLE exchange_rate_quotes (id TEXT NOT NULL PRIMARY KEY, source_id TEXT NOT NULL, base_currency TEXT NOT NULL, quote_currency TEXT NOT NULL, rate TEXT NOT NULL, effective_date TEXT NOT NULL, FOREIGN KEY(source_id) REFERENCES exchange_rate_sources(id) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                old.execSQL("CREATE UNIQUE INDEX index_exchange_rate_quotes_source_id_base_currency_quote_currency_effective_date ON exchange_rate_quotes (source_id, base_currency, quote_currency, effective_date)")
                old.execSQL("INSERT INTO exchange_rate_sources (id, name) VALUES ('legacy', 'Legacy')")
                old.execSQL("INSERT INTO exchange_rate_quotes VALUES ('quote', 'legacy', 'USD', 'VES', '38.10', '2024-06-01')")
                old.version = 1
            }
            val db = Room.databaseBuilder(context, ExchangeDatabase::class.java, path.absolutePath)
                .addMigrations(MIGRATION_1_2)
                .setDriver(AndroidSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.Unconfined)
                .build()
            try {
                val loaded = RoomExchangeRateQuoteRepository(db.exchangeRateQuoteDao()).getAllQuotes().first().single()
                assertEquals("quote", loaded.id)
                assertEquals("legacy", loaded.sourceId)
                assertEquals(LocalDate(2024, 6, 1), loaded.effectiveDate)
                assertEquals(0, loaded.rate.compareTo(BigDecimal.parseString("38.10")))
                assertNull(loaded.actualSourceId)
                assertNull(loaded.verifiedAt)
            } finally {
                db.close()
            }
        } finally {
            directory.deleteRecursively()
        }
    }
}
