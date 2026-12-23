package com.nomoney.exchange.sync

import com.nomoney.exchange.domain.RateFreshnessPolicy
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrustedDisplayQuoteTest {
    @Test
    fun `fallback retains historic effective date independently of freshness`() = runTest {
        val engine = MockEngine { request ->
            val body = when {
                request.url.toString().contains("criptoya") -> "{}"
                request.url.toString().contains("paralelo") -> dto("2026-07-02T12:00:00-04:00")
                else -> dto("2026-07-03T12:00:00-04:00")
            }
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true; isLenient = true }) }
        }
        val quote = KtorExchangeRateNetworkAdapter(client).fetchQuotes().getOrThrow()
            .first { it.sourceId == "default-binance-usdt" }
        assertEquals(LocalDate(2026, 7, 3), quote.effectiveDate)
        client.close()
    }

    @Test
    fun `fallback reports paralelo as actual source without changing configured source`() = runTest {
        val quote = syntheticUsdtQuote("{}")
        assertEquals("default-binance-usdt", quote.sourceId)
        assertEquals("default-paralelo", quote.actualSourceId)
    }

    @Test
    fun `fallback freshness uses paralelo timestamp rather than bcv timestamp`() = runTest {
        val quote = syntheticUsdtQuote("{}")
        val verifiedAt = quote.verifiedAt
        val policy = RateFreshnessPolicy()
        assertEquals(Instant.parse("2026-07-02T16:00:00Z"), verifiedAt)
        assertTrue(policy.isEligibleForAccountDisplay(verifiedAt, Instant.parse("2026-07-03T15:00:00Z")))
        assertFalse(policy.isEligibleForAccountDisplay(verifiedAt, Instant.parse("2026-07-03T16:00:00Z")))
        assertFalse(policy.isEligibleForAccountDisplay(verifiedAt, Instant.parse("2026-07-03T17:00:00Z")))
    }

    @Test
    fun `quote without verified source timestamp is not eligible for account display`() = runTest {
        val quote = syntheticUsdtQuote("""{"ask": "50.00"}""")
        val verifiedAt = quote.verifiedAt
        assertNull(verifiedAt)
        assertFalse(RateFreshnessPolicy().isEligibleForAccountDisplay(verifiedAt, Instant.parse("2026-07-03T16:00:00Z")))
    }

    @Test
    fun `criptoya timestamp marks binance usdt quote eligible for account display`() = runTest {
        val quote = syntheticUsdtQuote("""{"totalAsk": "51.25", "time": 1751472000}""")
        assertEquals("default-binance-usdt", quote.sourceId)
        assertEquals("default-binance-usdt", quote.actualSourceId)
        assertEquals(Instant.fromEpochSeconds(1751472000L), quote.verifiedAt)
        assertTrue(
            RateFreshnessPolicy().isEligibleForAccountDisplay(
                quote.verifiedAt,
                Instant.fromEpochSeconds(1751472000L + 3600L),
            ),
        )
    }

    @Test
    fun `future source timestamp is not eligible for account display`() = runTest {
        val quote = syntheticUsdtQuote("{}")
        assertFalse(RateFreshnessPolicy().isEligibleForAccountDisplay(quote.verifiedAt, Instant.parse("2026-07-02T15:59:59Z")))
    }

    private suspend fun syntheticUsdtQuote(criptoYa: String): FetchedQuote {
        val engine = MockEngine { request ->
            val body = when {
                request.url.toString().contains("criptoya") -> criptoYa
                request.url.toString().contains("paralelo") -> dto("2026-07-02T12:00:00-04:00")
                else -> dto("2026-07-03T12:00:00-04:00")
            }
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true; isLenient = true }) }
        }
        return try {
            KtorExchangeRateNetworkAdapter(client).fetchQuotes().getOrThrow()
                .first { it.sourceId == "default-binance-usdt" }
        } finally {
            client.close()
        }
    }

    private fun dto(date: String) =
        """{"moneda":"USD","fuente":"oficial","nombre":"n","promedio":38.10,"fechaActualizacion":"$date"}"""
}
