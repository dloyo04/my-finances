package com.myfinances.exchange.sync

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json

/**
 * Builds the Ktor [HttpClient] used to talk to dolarapi.com.
 *
 * Engine choice: OkHttp — this project is Android-first (no other KMP targets
 * are built yet) and OkHttp is the de-facto standard, well-understood HTTP
 * engine on Android, with mature connection pooling/TLS behavior. CIO was
 * the other candidate considered (works on Android too, avoids the OkHttp
 * transitive dependency) but OkHttp was chosen for its wider ecosystem
 * familiarity and easier future interop with any other OkHttp-based code.
 */
internal fun createExchangeHttpClient(): HttpClient = HttpClient(OkHttp) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                isLenient = true
            },
        )
    }
}

/**
 * Ktor-based [ExchangeRateNetworkPort] implementation hitting `https://ve.dolarapi.com`.
 *
 * Maps each of the 3 verified endpoints to this project's fixed source ids
 * (see `DefaultExchangeRateSources`):
 * - `GET /v1/dolares/oficial` -> `default-bcv`
 * - `GET /v1/dolares/paralelo` -> `default-paralelo` AND `default-binance-usdt`
 *   (confirmed product decision: dolarapi has no native crypto endpoint, so the
 *   VE parallel-market rate is used as a Binance-P2P proxy for both sources)
 * - `GET /v1/euros/oficial` -> `default-eur-bcv`
 *
 * `effectiveDate` is derived by taking the date portion of `fechaActualizacion`
 * literally (e.g. `"2026-07-03T00:00:00-04:00"` -> `2026-07-03`), rather than
 * parsing the full offset-aware instant and re-deriving a calendar day from
 * it. dolarapi already reports Venezuela-local timestamps, and
 * [com.myfinances.exchange.domain.ExchangeRateQuote.effectiveDate] is a plain
 * calendar-day key (no time-of-day) — taking the literal date avoids any
 * timezone-conversion edge cases (e.g. an instant crossing midnight in UTC
 * while still being "today" in Venezuela).
 */
internal class KtorExchangeRateNetworkAdapter(
    private val httpClient: HttpClient,
) : ExchangeRateNetworkPort {

    companion object {
        private const val DOLAR_API_BASE = "https://ve.dolarapi.com"
        private const val CRIPTOYA_BINANCE_USDT_VES = "https://criptoya.com/api/binancep2p/usdt/ves/1"
        private val USD = CurrencyCode("USD")
        private val EUR = CurrencyCode("EUR")
        private val USDT = CurrencyCode("USDT")
        private val VES = CurrencyCode("VES")
    }

    override suspend fun fetchQuotes(): Result<List<FetchedQuote>> = runCatching {
        val bcv = fetchDolarApi("$DOLAR_API_BASE/v1/dolares/oficial")
        val paralelo = fetchDolarApi("$DOLAR_API_BASE/v1/dolares/paralelo")
        val eur = fetchDolarApi("$DOLAR_API_BASE/v1/euros/oficial")
        val usdtRate = fetchCriptoYaUsdtRate() ?: BigDecimal.parseString(paralelo.promedio)
        val effectiveDate = LocalDate.parse(bcv.fechaActualizacion.substringBefore('T'))

        buildList {
            add(bcv.toFetchedQuote(sourceId = "default-bcv", baseCurrency = USD))
            add(paralelo.toFetchedQuote(sourceId = "default-paralelo", baseCurrency = USD))
            add(
                FetchedQuote(
                    sourceId = "default-binance-usdt",
                    baseCurrency = USDT,
                    quoteCurrency = VES,
                    rate = usdtRate,
                    effectiveDate = effectiveDate,
                ),
            )
            add(eur.toFetchedQuote(sourceId = "default-eur-bcv", baseCurrency = EUR))
        }
    }

    private suspend fun fetchDolarApi(url: String): DolarApiQuoteDto = httpClient.get(url).body()

    private suspend fun fetchCriptoYaUsdtRate(): BigDecimal? = runCatching {
        val dto: CriptoYaQuoteDto = httpClient.get(CRIPTOYA_BINANCE_USDT_VES).body()
        val raw = dto.totalAsk ?: dto.ask ?: dto.totalBid ?: dto.bid
        raw?.let { BigDecimal.parseString(it) }?.takeIf { it > BigDecimal.ZERO }
    }.getOrNull()

    private fun DolarApiQuoteDto.toFetchedQuote(sourceId: String, baseCurrency: CurrencyCode) = FetchedQuote(
        sourceId = sourceId,
        baseCurrency = baseCurrency,
        quoteCurrency = VES,
        // parsed directly from the wire's decimal text — see DolarApiQuoteDto's kdoc for why
        // `promedio` is a String, not a Double.
        rate = BigDecimal.parseString(promedio),
        effectiveDate = LocalDate.parse(fechaActualizacion.substringBefore('T')),
    )
}
