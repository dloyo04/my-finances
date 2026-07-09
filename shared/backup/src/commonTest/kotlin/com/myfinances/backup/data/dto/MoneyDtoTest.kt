package com.myfinances.backup.data.dto

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyDtoTest {

    @Test
    fun `money round-trips through its DTO with exact precision`() {
        val original = Money(BigDecimal.parseString("19.99"), CurrencyCode("USD"))

        val dto = original.toDto()
        val restored = dto.toDomain()

        assertEquals(0, original.amount.compareTo(restored.amount))
        assertEquals(original.currency, restored.currency)
    }

    @Test
    fun `money DTO round-trips through JSON encoding`() {
        val original = Money(BigDecimal.parseString("1.12345678"), CurrencyCode("VES"))

        val encoded = Json.encodeToString(MoneyDto.serializer(), original.toDto())
        val decoded = Json.decodeFromString(MoneyDto.serializer(), encoded)

        assertEquals(0, original.amount.compareTo(decoded.toDomain().amount))
        assertEquals(original.currency, decoded.toDomain().currency)
    }
}
