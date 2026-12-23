package com.nomoney.exchange.sync

import com.nomoney.money.CurrencyCode
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Unit tests for [KtorExchangeRateNetworkAdapter] against a [MockEngine] — no real HTTP
 * calls are made, so these tests don't depend on dolarapi.com's live availability.
 */
class KtorExchangeRateNetworkAdapterTest {

    private val usd = CurrencyCode("USD")
    private val usdt = CurrencyCode("USDT")
    private val eur = CurrencyCode("EUR")
    private val ves = CurrencyCode("VES")

    private fun clientReturning(bodyForUrl: (String) -> String): HttpClient {
        val engine = MockEngine { request ->
            respond(
                content = bodyForUrl(request.url.toString()),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        return HttpClient(engine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true; isLenient = true })
            }
        }
    }

    @Test
    fun `fetchQuotes maps oficial, paralelo, and euro endpoints to the four fixed sources`() = runTest {
        val client = clientReturning { url ->
            when {
                url.contains("dolares/oficial") -> dto("USD", "oficial", 38.10)
                url.contains("dolares/paralelo") -> dto("USD", "paralelo", 51.20)
                url.contains("euros/oficial") -> dto("EUR", "oficial", 41.00)
                else -> error("Unexpected URL: $url")
            }
        }
        val adapter = KtorExchangeRateNetworkAdapter(client)

        val result = adapter.fetchQuotes()

        assertTrue(result.isSuccess)
        val quotes = result.getOrThrow()
        assertEquals(4, quotes.size)

        val bySource = quotes.associateBy { it.sourceId }
        assertEquals(usd, bySource.getValue("default-bcv").baseCurrency)
        assertEquals(ves, bySource.getValue("default-bcv").quoteCurrency)
        assertEquals(usd, bySource.getValue("default-paralelo").baseCurrency)
        assertEquals(usdt, bySource.getValue("default-binance-usdt").baseCurrency)
        assertEquals(eur, bySource.getValue("default-eur-bcv").baseCurrency)
        // paralelo and binance-usdt both derive from the same "paralelo" endpoint response
        assertEquals(bySource.getValue("default-paralelo").rate, bySource.getValue("default-binance-usdt").rate)
    }

    @Test
    fun `fetchQuotes parses effectiveDate from the date portion of fechaActualizacion`() = runTest {
        val client = clientReturning { dto("USD", "oficial", 38.10, "2026-07-03T00:00:00-04:00") }
        val adapter = KtorExchangeRateNetworkAdapter(client)

        val result = adapter.fetchQuotes()

        assertTrue(result.isSuccess)
        val bcv = result.getOrThrow().first { it.sourceId == "default-bcv" }
        assertEquals(LocalDate(2026, 7, 3), bcv.effectiveDate)
    }

    @Test
    fun `fetchQuotes returns failure when the HTTP call throws`() = runTest {
        val engine = MockEngine { throw RuntimeException("network down") }
        val client = HttpClient(engine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
        val adapter = KtorExchangeRateNetworkAdapter(client)

        val result = adapter.fetchQuotes()

        assertTrue(result.isFailure)
    }

    private fun dto(
        moneda: String,
        fuente: String,
        promedio: Double,
        fecha: String = "2026-07-03T00:00:00-04:00",
    ) = """{"moneda":"$moneda","fuente":"$fuente","nombre":"n","compra":null,"venta":null,"promedio":$promedio,"fechaActualizacion":"$fecha"}"""
}
