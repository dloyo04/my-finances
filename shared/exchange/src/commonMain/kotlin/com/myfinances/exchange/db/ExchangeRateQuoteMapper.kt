package com.myfinances.exchange.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.money.CurrencyCode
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
)
