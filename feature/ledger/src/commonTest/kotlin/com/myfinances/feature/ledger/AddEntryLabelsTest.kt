package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryCategoryOption
import com.myfinances.reporting.domain.EntrySourceOption
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class AddEntryLabelsTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")

    private fun account(name: String, currency: CurrencyCode, balance: String = "0") = EntryAccountOption(
        id = name,
        name = name,
        currency = currency,
        balance = Money(BigDecimal.parseString(balance), currency),
        isArchived = false,
    )

    private fun category(name: String, parentName: String? = null) = EntryCategoryOption(
        id = name,
        name = name,
        parentName = parentName,
        kind = CategoryKind.EXPENSE,
        icon = null,
        color = null,
        isArchived = false,
    )

    @Test
    fun `an expense is titled and prompted as money going out`() {
        assertEquals("Salió biyuyo", AddEntryLabels.title(EntryKind.EXPENSE))
        assertEquals("¿Cuánto salió?", AddEntryLabels.amountPrompt(EntryKind.EXPENSE))
        assertEquals("Gasto", AddEntryLabels.segment(EntryKind.EXPENSE))
    }

    @Test
    fun `an income is titled and prompted as money coming in`() {
        assertEquals("Entró biyuyo", AddEntryLabels.title(EntryKind.INCOME))
        assertEquals("¿Cuánto entró?", AddEntryLabels.amountPrompt(EntryKind.INCOME))
        assertEquals("Ingreso", AddEntryLabels.segment(EntryKind.INCOME))
    }

    @Test
    fun `the currency label is the catalogue symbol and not the code`() {
        assertEquals("$", AddEntryLabels.currencyLabel(usd))
        assertEquals("Bs.", AddEntryLabels.currencyLabel(ves))
        assertEquals("", AddEntryLabels.currencyLabel(null))
    }

    @Test
    fun `the placeholder is zero in the precision of the currency`() {
        assertEquals("0.00", AddEntryLabels.amountPlaceholder(usd))
        assertEquals("0", AddEntryLabels.amountPlaceholder(CurrencyCode("JPY")))
        assertEquals("0.000", AddEntryLabels.amountPlaceholder(CurrencyCode("KWD")))
        assertEquals("0.00", AddEntryLabels.amountPlaceholder(null))
    }

    @Test
    fun `an account reads as its name and currency symbol`() {
        assertEquals("Mercantil · Bs.", AddEntryLabels.accountValue(account("Mercantil", ves)))
        assertEquals("Zinli · $", AddEntryLabels.accountValue(account("Zinli", usd)))
    }

    @Test
    fun `no account asks for one`() {
        assertEquals("Elige una cuenta", AddEntryLabels.accountValue(null))
    }

    @Test
    fun `an account balance carries its sign and symbol`() {
        assertEquals("$ 320.00", AddEntryLabels.balance(account("Efectivo", usd, "320")))
        assertEquals("−Bs. 1,250.50", AddEntryLabels.balance(account("Mercantil", ves, "-1250.5")))
    }

    @Test
    fun `a subcategory reads as parent then child`() {
        assertEquals("Alimentación › Supermercado", AddEntryLabels.categoryValue(category("Supermercado", parentName = "Alimentación")))
    }

    @Test
    fun `a root category reads as its name and none reads as uncategorised`() {
        assertEquals("Transporte", AddEntryLabels.categoryValue(category("Transporte")))
        assertEquals("Sin categoría", AddEntryLabels.categoryValue(null))
    }

    @Test
    fun `an income source reads as its name and none reads as optional`() {
        val source = EntrySourceOption(id = "s", name = "Negocio de ropa", isSeparateContext = true, isArchived = false)
        assertEquals("Negocio de ropa", AddEntryLabels.sourceValue(source))
        assertEquals("Opcional", AddEntryLabels.sourceValue(null))
    }

    @Test
    fun `only a separate context source carries the hint`() {
        val separate = EntrySourceOption(id = "a", name = "Negocio", isSeparateContext = true, isArchived = false)
        val shared = EntrySourceOption(id = "b", name = "Sueldo", isSeparateContext = false, isArchived = false)
        assertEquals("contexto aparte", AddEntryLabels.sourceHint(separate))
        assertNull(AddEntryLabels.sourceHint(shared))
        assertNull(AddEntryLabels.sourceHint(null))
    }

    @Test
    fun `today reads with the Hoy prefix`() {
        val occurredAt = Instant.parse("2025-07-02T15:00:00Z")
        assertEquals("Hoy · 2 jul 2025", AddEntryLabels.dateValue(occurredAt, LocalDate(2025, 7, 2), TimeZone.UTC))
    }

    @Test
    fun `an earlier day reads without the Hoy prefix`() {
        val occurredAt = Instant.parse("2025-06-30T00:00:00Z")
        assertEquals("30 jun 2025", AddEntryLabels.dateValue(occurredAt, LocalDate(2025, 7, 2), TimeZone.UTC))
    }

    @Test
    fun `every month has its own abbreviation`() {
        val months = (1..12).map {
            AddEntryLabels.dateValue(Instant.parse("2025-${it.toString().padStart(2, '0')}-10T12:00:00Z"), LocalDate(2026, 1, 1), TimeZone.UTC)
        }
        assertEquals(
            listOf(
                "10 ene 2025", "10 feb 2025", "10 mar 2025", "10 abr 2025", "10 may 2025", "10 jun 2025",
                "10 jul 2025", "10 ago 2025", "10 sep 2025", "10 oct 2025", "10 nov 2025", "10 dic 2025",
            ),
            months,
        )
    }

    @Test
    fun `the date is read in the given time zone`() {
        // 23:30 UTC on the 2nd is already the 3rd in Auckland.
        val occurredAt = Instant.parse("2025-07-02T23:30:00Z")
        assertEquals("3 jul 2025", AddEntryLabels.dateValue(occurredAt, LocalDate(2025, 7, 10), TimeZone.of("Pacific/Auckland")))
    }

    @Test
    fun `a zero amount is explained and a missing one is not`() {
        assertNull(AddEntryLabels.amountProblemMessage(EntryAmountProblem.Missing))
        assertEquals("El monto debe ser mayor a cero.", AddEntryLabels.amountProblemMessage(EntryAmountProblem.NotPositive))
    }

    @Test
    fun `too many decimals names the limit of the account`() {
        assertEquals("Esta cuenta admite hasta 2 decimales.", AddEntryLabels.amountProblemMessage(EntryAmountProblem.TooPrecise(2)))
        assertEquals("Esta cuenta no admite decimales.", AddEntryLabels.amountProblemMessage(EntryAmountProblem.TooPrecise(0)))
    }

    @Test
    fun `a future date is explained`() {
        assertEquals("La fecha no puede ser posterior a hoy.", AddEntryLabels.dateProblemMessage(EntryDateProblem.InTheFuture))
    }
}
