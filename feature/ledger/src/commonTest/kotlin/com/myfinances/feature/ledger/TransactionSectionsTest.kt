package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.TransactionListItem
import com.myfinances.reporting.domain.TransactionSubtitle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals

class TransactionSectionsTest {

    private val utc = TimeZone.UTC
    private val usd = CurrencyCode("USD")
    private val today = LocalDate(2026, 3, 12)

    private fun item(id: String, date: LocalDate) = TransactionListItem(
        id = id,
        entryType = EntryType.EXPENSE,
        payee = "Payee $id",
        note = null,
        subtitle = TransactionSubtitle.Uncategorized(accountName = "Efectivo"),
        amount = Money(BigDecimal.parseString("-10"), usd),
        occurredAt = date.atStartOfDayIn(utc),
        tagCount = 0,
        debtInfo = null,
        reconciliationStatus = ReconciliationStatus.UNRECONCILED,
    )

    // dateBucketLabel

    @Test
    fun `today's date buckets as Hoy`() {
        assertEquals("Hoy", dateBucketLabel(date = today, today = today))
    }

    @Test
    fun `yesterday's date buckets as Ayer`() {
        val yesterday = LocalDate(2026, 3, 11)

        assertEquals("Ayer", dateBucketLabel(date = yesterday, today = today))
    }

    @Test
    fun `a date earlier in the same month buckets as an explicit day and month`() {
        val fiveDaysAgo = LocalDate(2026, 3, 7)

        assertEquals("7 de marzo", dateBucketLabel(date = fiveDaysAgo, today = today))
    }

    @Test
    fun `a date in a previous month within the same year buckets as day and month without year`() {
        val lastMonth = LocalDate(2026, 2, 20)

        assertEquals("20 de febrero", dateBucketLabel(date = lastMonth, today = today))
    }

    @Test
    fun `a date in a previous year buckets with an explicit year`() {
        val lastYear = LocalDate(2025, 12, 24)

        assertEquals("24 de diciembre de 2025", dateBucketLabel(date = lastYear, today = today))
    }

    // groupIntoSections

    @Test
    fun `groupIntoSections orders sections newest-first matching input order`() {
        val items = listOf(
            item("today-1", today),
            item("yesterday-1", LocalDate(2026, 3, 11)),
            item("old-1", LocalDate(2026, 3, 7)),
        )

        val sections = groupIntoSections(items, timeZone = utc, today = today)

        assertEquals(listOf("Hoy", "Ayer", "7 de marzo"), sections.map { it.label })
    }

    @Test
    fun `groupIntoSections keeps every item from the same date in one section`() {
        val items = listOf(
            item("today-1", today),
            item("today-2", today),
            item("yesterday-1", LocalDate(2026, 3, 11)),
        )

        val sections = groupIntoSections(items, timeZone = utc, today = today)

        val hoySection = sections.single { it.label == "Hoy" }
        assertEquals(listOf("today-1", "today-2"), hoySection.items.map { it.id })
    }

    @Test
    fun `groupIntoSections preserves newest-first order of items within a section`() {
        val items = listOf(
            item("today-newer", today),
            item("today-older", today),
        )

        val sections = groupIntoSections(items, timeZone = utc, today = today)

        assertEquals(listOf("today-newer", "today-older"), sections.single().items.map { it.id })
    }
}
