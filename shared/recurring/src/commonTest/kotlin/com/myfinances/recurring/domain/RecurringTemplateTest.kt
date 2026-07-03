package com.myfinances.recurring.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RecurringTemplateTest {

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun template(
        amount: Money = Money(BigDecimal.TEN, CurrencyCode("USD")),
        sourceId: String? = "acc-1",
        destinationId: String? = null,
        startDate: LocalDate = LocalDate(2026, 1, 1),
        endDate: LocalDate? = null,
    ) = RecurringTemplate(
        id = "tpl-1",
        name = "Netflix",
        amount = amount,
        sourceId = sourceId,
        destinationId = destinationId,
        startDate = startDate,
        endDate = endDate,
        frequency = RecurringFrequency.MONTHLY,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `creating a valid expense template succeeds`() {
        val tpl = template()

        assertEquals(RecurringTemplateStatus.ACTIVE, tpl.status)
        assertEquals(EntryDirection.EXPENSE, tpl.direction)
    }

    @Test
    fun `creating a valid income template succeeds`() {
        val tpl = template(sourceId = null, destinationId = "acc-2")

        assertEquals(EntryDirection.INCOME, tpl.direction)
    }

    @Test
    fun `amount must be greater than zero`() {
        assertFailsWith<IllegalArgumentException> {
            template(amount = Money(BigDecimal.ZERO, CurrencyCode("USD")))
        }
    }

    @Test
    fun `endDate before or equal to startDate is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            template(startDate = LocalDate(2026, 2, 1), endDate = LocalDate(2026, 1, 1))
        }
    }

    @Test
    fun `must reference exactly one of sourceId or destinationId`() {
        assertFailsWith<IllegalArgumentException> {
            template(sourceId = null, destinationId = null)
        }
        assertFailsWith<IllegalArgumentException> {
            template(sourceId = "acc-1", destinationId = "acc-2")
        }
    }

    @Test
    fun `blank name is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            RecurringTemplate(
                id = "tpl-1",
                name = "   ",
                amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
                sourceId = "acc-1",
                startDate = LocalDate(2026, 1, 1),
                frequency = RecurringFrequency.MONTHLY,
                createdAt = now,
                updatedAt = now,
            )
        }
    }
}
