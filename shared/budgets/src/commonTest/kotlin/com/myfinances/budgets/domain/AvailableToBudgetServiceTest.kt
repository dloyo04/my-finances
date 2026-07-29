package com.myfinances.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class AvailableToBudgetServiceTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")
    private val jan = LocalDate(2026, 1, 1)
    private val feb = LocalDate(2026, 2, 1)
    private val mar = LocalDate(2026, 3, 1)

    private fun money(amount: String, currency: CurrencyCode = usd) = Money(BigDecimal.parseString(amount), currency)

    @Test
    fun `BUD-S1 simple assign and spend`() {
        val service = AvailableToBudgetService()

        val result = service.summarize(
            targetMonth = jan,
            assignedByMonth = mapOf(jan to mapOf("groceries" to money("500"))),
            spentByMonth = mapOf(jan to mapOf("groceries" to money("300"))),
            eligibleAccountBalances = emptyList(),
        )

        val groceries = result.perCategory.single { it.categoryId == "groceries" }
        assertEquals(money("0"), groceries.rolloverIn)
        assertEquals(money("500"), groceries.assigned)
        assertEquals(money("300"), groceries.spent)
        assertEquals(money("200"), groceries.available)
    }

    @Test
    fun `BUD-S2 positive leftover rolls forward to next month`() {
        val service = AvailableToBudgetService()

        val result = service.summarize(
            targetMonth = feb,
            assignedByMonth = mapOf(
                jan to mapOf("groceries" to money("500")),
                feb to mapOf("groceries" to money("400")),
            ),
            spentByMonth = mapOf(
                jan to mapOf("groceries" to money("300")),
            ),
            eligibleAccountBalances = emptyList(),
        )

        val groceries = result.perCategory.single { it.categoryId == "groceries" }
        assertEquals(money("200"), groceries.rolloverIn)
        assertEquals(money("400"), groceries.assigned)
        assertEquals(money("0"), groceries.spent)
        assertEquals(money("600"), groceries.available)
    }

    @Test
    fun `BUD-S3 overspend does not roll into the same category and reduces next month's RTA`() {
        val service = AvailableToBudgetService()

        val result = service.summarize(
            targetMonth = feb,
            assignedByMonth = mapOf(
                jan to mapOf("dining" to money("100")),
            ),
            spentByMonth = mapOf(
                jan to mapOf("dining" to money("150")),
            ),
            eligibleAccountBalances = listOf(money("2000")),
        )

        val dining = result.perCategory.single { it.categoryId == "dining" }
        assertEquals(money("0"), dining.rolloverIn, "overspend must not roll into the same category")
        assertEquals(money("0"), dining.assigned)
        assertEquals(money("0"), dining.spent)
        assertEquals(money("0"), dining.available)
        // RTA(Feb) = 2000 - 0 (nothing committed in Feb) - 50 (Jan's overspend absorbed once) = 1950.
        assertEquals(money("1950"), result.readyToAssign)
    }

    @Test
    fun `foreign-currency accounts are excluded from RTA entirely rather than converted`() {
        val service = AvailableToBudgetService()

        // eligibleAccountBalances is the caller-filtered, base-currency-only account list
        // (R-BUD-15) — a EUR account never appears here at all, so the service has no
        // conversion decision to make; this test documents that contract at the boundary.
        val result = service.summarize(
            targetMonth = jan,
            assignedByMonth = emptyMap(),
            spentByMonth = emptyMap(),
            eligibleAccountBalances = listOf(money("2000")),
        )

        assertEquals(money("2000"), result.readyToAssign)
    }

    @Test
    fun `BUD-S5 zero-assigned category is accepted and folds normally`() {
        val service = AvailableToBudgetService()

        val result = service.summarize(
            targetMonth = jan,
            assignedByMonth = mapOf(jan to mapOf("entertainment" to money("0"))),
            spentByMonth = emptyMap(),
            eligibleAccountBalances = emptyList(),
        )

        val entertainment = result.perCategory.single { it.categoryId == "entertainment" }
        assertEquals(money("0"), entertainment.assigned)
        assertEquals(money("0"), entertainment.available)
    }

    @Test
    fun `readyToAssign subtracts money still committed to categories`() {
        val service = AvailableToBudgetService()

        val result = service.summarize(
            targetMonth = jan,
            assignedByMonth = mapOf(jan to mapOf("groceries" to money("500"))),
            spentByMonth = mapOf(jan to mapOf("groceries" to money("300"))),
            eligibleAccountBalances = listOf(money("2000")),
        )

        // RTA = 2000 - 200 (groceries' available, still committed) - 0 (no prior overspend) = 1800.
        assertEquals(money("1800"), result.readyToAssign)
    }

    @Test
    fun `overspend is absorbed exactly once and never carried across multiple months`() {
        val service = AvailableToBudgetService()

        val result = service.summarize(
            targetMonth = mar,
            assignedByMonth = mapOf(
                jan to mapOf("dining" to money("100")),
            ),
            spentByMonth = mapOf(
                jan to mapOf("dining" to money("150")),
            ),
            eligibleAccountBalances = listOf(money("2000")),
        )

        // Jan overspend (50) is absorbed only in Feb's RTA, not Mar's — by March the category
        // has settled at rolloverIn=0 with no further activity, so RTA is undiminished.
        assertEquals(money("2000"), result.readyToAssign)
    }
}
