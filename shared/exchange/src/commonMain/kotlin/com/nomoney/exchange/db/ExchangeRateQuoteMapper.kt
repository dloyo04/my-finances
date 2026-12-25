package com.nomoney.exchange.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.exchange.domain.ExchangeRateQuote
import com.nomoney.money.CurrencyCode
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * Converts a persisted [ExchangeRateQuoteEntity] back into the domain [ExchangeRateQuote]
 * it represents.
 *
 * [ExchangeRateQuoteEntity.rate] is restored from its full-precision string form via
 * `BigDecimal.parseString(...)` — never rounded.
 */
fun ExchangeRateQuoteEntity.toDomain(): ExchangeRateQuote = ExchangeRateQuote(
    id = id,
    sourceId = sourceId,
    baseCurrency = CurrencyCode(baseCurrency),
    quoteCurrency = CurrencyCode(quoteCurrency),
    rate = BigDecimal.parseString(rate),
    effectiveDate = LocalDate.parse(effectiveDate),
    actualSourceId = actualSourceId,
    verifiedAt = verifiedAt?.let { Instant.parse(it) },
)

/**
 * Converts a domain [ExchangeRateQuote] into its Room persistence adapter.
 *
 * [ExchangeRateQuote.rate] is stored as a full-precision string via `toStringExpanded()` —
 * never rounded or truncated.
 */
fun ExchangeRateQuote.toEntity(): ExchangeRateQuoteEntity = ExchangeRateQuoteEntity(
    id = id,
    sourceId = sourceId,
    baseCurrency = baseCurrency.value,
    quoteCurrency = quoteCurrency.value,
    rate = rate.toStringExpanded(),
    effectiveDate = effectiveDate.toString(),
    actualSourceId = actualSourceId,
    verifiedAt = verifiedAt?.toString(),
)
