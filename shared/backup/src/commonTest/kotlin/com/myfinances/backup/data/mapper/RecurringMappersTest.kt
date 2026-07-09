package com.myfinances.backup.data.mapper

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.domain.RecurringOccurrenceStatus
import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.domain.RecurringTemplateStatus
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class RecurringMappersTest {

    @Test
    fun `recurring template round-trips with original id and dates preserved`() {
        val original = RecurringTemplate(
            id = "tmpl-1",
            name = "Rent",
            description = "Monthly rent payment",
            amount = Money(BigDecimal.parseString("500.00"), CurrencyCode("USD")),
            sourceId = "acc-1",
            categoryId = "cat-1",
            startDate = LocalDate(2024, 1, 1),
            endDate = LocalDate(2026, 1, 1),
            frequency = RecurringFrequency.MONTHLY,
            lastOccurrence = LocalDate(2025, 12, 1),
            nextOccurrence = LocalDate(2026, 1, 1),
            status = RecurringTemplateStatus.ACTIVE,
            createdAt = Instant.parse("2024-01-01T00:00:00Z"),
            updatedAt = Instant.parse("2024-01-01T00:00:00Z"),
        )

        val restored = original.toDto().toDomain()

        assertEquals(original, restored)
    }

    @Test
    fun `recurring occurrence round-trips with generated entry link preserved`() {
        val original = RecurringOccurrence(
            id = "occ-1",
            templateId = "tmpl-1",
            scheduledDate = LocalDate(2026, 1, 1),
            status = RecurringOccurrenceStatus.GENERATED,
            generatedEntryId = "entry-1",
            notes = "auto-generated",
        )

        val restored = original.toDto().toDomain()

        assertEquals(original, restored)
    }
}
