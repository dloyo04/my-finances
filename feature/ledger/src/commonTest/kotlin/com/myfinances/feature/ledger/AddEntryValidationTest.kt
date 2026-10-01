package com.myfinances.feature.ledger

import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryForm
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class AddEntryValidationTest {

    private val usd = CurrencyCode("USD")
    private val jpy = CurrencyCode("JPY")
    private val kwd = CurrencyCode("KWD")
    private val today = LocalDate(2025, 7, 2)
    private val noon = Instant.parse("2025-07-02T12:00:00Z")

    private fun account(id: String, currency: CurrencyCode) = EntryAccountOption(
        id = id,
        name = id,
        currency = currency,
        balance = Money.zero(currency),
        isArchived = false,
    )

    private val options = EntryForm(
        entry = null,
        accounts = listOf(account("usd-acc", usd), account("jpy-acc", jpy), account("kwd-acc", kwd)),
        categories = emptyList(),
        sources = emptyList(),
    )

    private fun draft(
        amountText: String = "12.50",
        accountId: String? = "usd-acc",
        occurredAt: Instant = noon,
    ) = EntryDraft(amountText = amountText, accountId = accountId, occurredAt = occurredAt)

    private fun validate(draft: EntryDraft, timeZone: TimeZone = TimeZone.UTC) =
        AddEntryValidation.of(draft, options, today, timeZone)

    @Test
    fun `a positive amount on a known account today is valid`() {
        val validation = validate(draft())

        assertTrue(validation.isValid)
        assertNull(validation.amountProblem)
        assertNull(validation.accountProblem)
        assertNull(validation.dateProblem)
    }

    @Test
    fun `an empty amount is missing`() {
        val validation = validate(draft(amountText = ""))

        assertEquals(EntryAmountProblem.Missing, validation.amountProblem)
        assertFalse(validation.isValid)
    }

    @Test
    fun `zero in any form is not positive`() {
        for (text in listOf("0", "0.", "0.00", "0.0")) {
            assertEquals(EntryAmountProblem.NotPositive, validate(draft(amountText = text)).amountProblem, "text '$text'")
        }
    }

    @Test
    fun `a trailing point does not make a positive amount invalid`() {
        assertTrue(validate(draft(amountText = "12.")).isValid)
    }

    @Test
    fun `a missing account blocks the save`() {
        val validation = validate(draft(accountId = null))

        assertEquals(EntryAccountProblem.Missing, validation.accountProblem)
        assertFalse(validation.isValid)
    }

    @Test
    fun `an account that is not among the loaded options blocks the save`() {
        assertEquals(EntryAccountProblem.Missing, validate(draft(accountId = "vieja")).accountProblem)
    }

    @Test
    fun `an amount with more decimals than the account currency allows blocks the save`() {
        val validation = validate(draft(amountText = "3.25", accountId = "jpy-acc"))

        assertEquals(EntryAmountProblem.TooPrecise(maxDecimals = 0), validation.amountProblem)
        assertFalse(validation.isValid)
    }

    @Test
    fun `precision is judged against the currency of the selected account`() {
        assertTrue(validate(draft(amountText = "3.25", accountId = "usd-acc")).isValid)
        assertEquals(
            EntryAmountProblem.TooPrecise(maxDecimals = 2),
            validate(draft(amountText = "3.255", accountId = "usd-acc")).amountProblem,
        )
        assertTrue(validate(draft(amountText = "3.255", accountId = "kwd-acc")).isValid)
    }

    @Test
    fun `a whole amount is valid on a zero decimal currency`() {
        assertTrue(validate(draft(amountText = "500", accountId = "jpy-acc")).isValid)
    }

    @Test
    fun `trailing zeros in the fraction do not count as precision`() {
        assertTrue(validate(draft(amountText = "5.00", accountId = "jpy-acc")).isValid)
        assertEquals(
            EntryAmountProblem.TooPrecise(maxDecimals = 0),
            validate(draft(amountText = "5.01", accountId = "jpy-acc")).amountProblem,
        )
    }

    @Test
    fun `without an account the precision is not judged`() {
        assertEquals(EntryAmountProblem.NotPositive, validate(draft(amountText = "0.00", accountId = null)).amountProblem)
        assertNull(validate(draft(amountText = "3.25", accountId = null)).amountProblem)
    }

    @Test
    fun `a date after today blocks the save`() {
        val validation = validate(draft(occurredAt = Instant.parse("2025-07-03T00:00:00Z")))

        assertEquals(EntryDateProblem.InTheFuture, validation.dateProblem)
        assertFalse(validation.isValid)
    }

    @Test
    fun `earlier today and the past are valid dates`() {
        assertNull(validate(draft(occurredAt = Instant.parse("2025-07-02T00:00:00Z"))).dateProblem)
        assertNull(validate(draft(occurredAt = Instant.parse("2025-06-30T12:00:00Z"))).dateProblem)
    }

    @Test
    fun `the date is judged in the given time zone and not in UTC`() {
        val caracas = TimeZone.of("America/Caracas")
        // 02:00 UTC on the 3rd is still 22:00 on the 2nd in Caracas.
        val lateEvening = Instant.parse("2025-07-03T02:00:00Z")

        assertNull(validate(draft(occurredAt = lateEvening), caracas).dateProblem)
        assertEquals(EntryDateProblem.InTheFuture, validate(draft(occurredAt = lateEvening), TimeZone.UTC).dateProblem)
    }

    @Test
    fun `blank optional text becomes absent`() {
        assertNull("   ".asOptionalText())
        assertNull("".asOptionalText())
    }

    @Test
    fun `optional text is trimmed`() {
        assertEquals("Kiosko", "  Kiosko ".asOptionalText())
    }
}
