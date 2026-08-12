package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.CurrencyCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TransactionEditValidationTest {

    private val usd = CurrencyCode("USD")

    private fun form(
        amountText: String = "10.00",
        accountId: String = "a1",
        categoryId: String? = "c1",
        allocations: List<AllocationDraft> = emptyList(),
        payee: String = "",
        note: String = "",
        dateText: String = "5 de marzo de 2026",
        tags: List<String> = emptyList(),
    ) = TransactionEditFormState(
        amountText = amountText,
        accountId = accountId,
        categoryId = categoryId,
        allocations = allocations,
        payee = payee,
        note = note,
        dateText = dateText,
        tags = tags,
    )

    @Test
    fun `a valid form has no problems and is valid`() {
        val validation = TransactionEditValidation.of(form(), EntryType.EXPENSE, usd)

        assertNull(validation.amountProblem)
        assertNull(validation.allocationProblem)
        assertNull(validation.dateProblem)
        assertTrue(validation.isValid)
    }

    @Test
    fun `an unparseable amount reports NotANumber`() {
        val validation = TransactionEditValidation.of(form(amountText = "abc"), EntryType.EXPENSE, usd)

        assertEquals(AmountProblem.NotANumber, validation.amountProblem)
        assertTrue(!validation.isValid)
    }

    @Test
    fun `an ambiguously grouped amount reports Ambiguous`() {
        val validation = TransactionEditValidation.of(form(amountText = "1.500"), EntryType.EXPENSE, usd)

        assertEquals(AmountProblem.Ambiguous, validation.amountProblem)
    }

    @Test
    fun `a zero amount reports NotPositive`() {
        val validation = TransactionEditValidation.of(form(amountText = "0"), EntryType.EXPENSE, usd)

        assertEquals(AmountProblem.NotPositive, validation.amountProblem)
    }

    @Test
    fun `a negative amount reports NotPositive`() {
        val validation = TransactionEditValidation.of(form(amountText = "-5"), EntryType.EXPENSE, usd)

        assertEquals(AmountProblem.NotPositive, validation.amountProblem)
    }

    @Test
    fun `a blank date reports Missing`() {
        val validation = TransactionEditValidation.of(form(dateText = ""), EntryType.EXPENSE, usd)

        assertEquals(DateProblem.Missing, validation.dateProblem)
    }

    @Test
    fun `an allocation missing a category reports NoCategory`() {
        val allocations = listOf(AllocationDraft(categoryId = null, amountText = "5.00"))
        val validation = TransactionEditValidation.of(form(allocations = allocations), EntryType.EXPENSE, usd)

        assertEquals(AllocationProblem.NoCategory, validation.allocationProblem)
    }

    @Test
    fun `an allocation with an unparseable amount reports EmptySlice`() {
        val allocations = listOf(
            AllocationDraft(categoryId = "c1", amountText = "abc"),
            AllocationDraft(categoryId = "c2", amountText = "5.00"),
        )
        val validation = TransactionEditValidation.of(form(allocations = allocations), EntryType.EXPENSE, usd)

        assertEquals(AllocationProblem.EmptySlice, validation.allocationProblem)
    }

    @Test
    fun `allocations that do not sum to the total amount report SumMismatch with the remaining amount`() {
        val allocations = listOf(
            AllocationDraft(categoryId = "c1", amountText = "3.00"),
            AllocationDraft(categoryId = "c2", amountText = "3.00"),
        )
        val validation = TransactionEditValidation.of(
            form(amountText = "10.00", allocations = allocations),
            EntryType.EXPENSE,
            usd,
        )

        val problem = validation.allocationProblem
        assertIs<AllocationProblem.SumMismatch>(problem)
        assertEquals(0, problem.remaining.amount.compareTo(BigDecimal.parseString("4.00")))
        assertEquals(usd, problem.remaining.currency)
    }

    @Test
    fun `allocations that exactly sum to the total amount have no allocation problem`() {
        val allocations = listOf(
            AllocationDraft(categoryId = "c1", amountText = "4.00"),
            AllocationDraft(categoryId = "c2", amountText = "6.00"),
        )
        val validation = TransactionEditValidation.of(
            form(amountText = "10.00", allocations = allocations),
            EntryType.EXPENSE,
            usd,
        )

        assertNull(validation.allocationProblem)
    }

    @Test
    fun `an invalid total amount does not also report a compounding allocation problem`() {
        val allocations = listOf(
            AllocationDraft(categoryId = "c1", amountText = "4.00"),
            AllocationDraft(categoryId = "c2", amountText = "6.00"),
        )
        val validation = TransactionEditValidation.of(
            form(amountText = "abc", allocations = allocations),
            EntryType.EXPENSE,
            usd,
        )

        assertEquals(AmountProblem.NotANumber, validation.amountProblem)
        assertNull(validation.allocationProblem)
    }

    @Test
    fun `a transfer never reports an allocation problem even with allocations present`() {
        val allocations = listOf(AllocationDraft(categoryId = null, amountText = "abc"))
        val validation = TransactionEditValidation.of(
            form(allocations = allocations),
            EntryType.TRANSFER,
            usd,
        )

        assertNull(validation.allocationProblem)
    }

    @Test
    fun `no allocations means no allocation problem regardless of categoryId`() {
        val validation = TransactionEditValidation.of(form(categoryId = null, allocations = emptyList()), EntryType.EXPENSE, usd)

        assertNull(validation.allocationProblem)
    }

    @Test
    fun `the remaining allocation is the full amount when there are no allocations yet`() {
        val remaining = TransactionEditValidation.remainingAllocation("10.00", emptyList(), usd)

        assertEquals(0, remaining?.amount?.compareTo(BigDecimal.parseString("10.00")))
    }

    @Test
    fun `the remaining allocation is zero once the allocations balance the total`() {
        val allocations = listOf(
            AllocationDraft(categoryId = "c1", amountText = "4.00"),
            AllocationDraft(categoryId = "c2", amountText = "6.00"),
        )
        val remaining = TransactionEditValidation.remainingAllocation("10.00", allocations, usd)

        assertEquals(0, remaining?.amount?.compareTo(BigDecimal.ZERO))
    }

    @Test
    fun `the remaining allocation reports the outstanding difference while under-filled`() {
        val allocations = listOf(AllocationDraft(categoryId = "c1", amountText = "3.00"))
        val remaining = TransactionEditValidation.remainingAllocation("10.00", allocations, usd)

        assertEquals(0, remaining?.amount?.compareTo(BigDecimal.parseString("7.00")))
    }

    @Test
    fun `the remaining allocation is null while the total amount cannot be parsed yet`() {
        val remaining = TransactionEditValidation.remainingAllocation("abc", emptyList(), usd)

        assertNull(remaining)
    }

    @Test
    fun `the remaining allocation is null while an allocation amount cannot be parsed yet`() {
        val allocations = listOf(AllocationDraft(categoryId = "c1", amountText = "abc"))
        val remaining = TransactionEditValidation.remainingAllocation("10.00", allocations, usd)

        assertNull(remaining)
    }
}
