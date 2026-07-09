package com.myfinances.backup.data.dto

import com.myfinances.backup.data.serialization.BigDecimalSerializer
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.serialization.Serializable

/**
 * Serializable form of [Money]. [amount] carries the full-precision decimal string so no
 * monetary value ever passes through a `Double`/`Float` on the way in or out of a backup.
 */
@Serializable
data class MoneyDto(
    @Serializable(with = BigDecimalSerializer::class)
    val amount: com.ionspin.kotlin.bignum.decimal.BigDecimal,
    val currency: String,
)

fun Money.toDto(): MoneyDto = MoneyDto(amount = amount, currency = currency.value)

fun MoneyDto.toDomain(): Money = Money(amount = amount, currency = CurrencyCode(currency))
