package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.AmountInput
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money

/** Why the typed amount cannot be used, or null when it is fine. Three causes, not one flag —
 * same reasoning `OnboardingState.BalanceProblem` already documents: they fail for unrelated
 * reasons and the fix differs for each. */
sealed interface AmountProblem {
    data object NotANumber : AmountProblem
    data object Ambiguous : AmountProblem
    data object NotPositive : AmountProblem
}

/** Why the split-category allocations cannot be used, or null when there is no problem (which
 * includes the common case of no allocations at all — a single-category or uncategorized entry
 * never has one). */
sealed interface AllocationProblem {
    /** The allocations do not sum to the entry's total amount; [remaining] is what is left over
     * (positive: under-allocated, negative: over-allocated). */
    data class SumMismatch(val remaining: Money) : AllocationProblem
    data object EmptySlice : AllocationProblem
    data object NoCategory : AllocationProblem
}

/** Why the date field cannot be used, or null when it is fine. The date is only ever written by
 * the date picker (design D12), never typed, so [Missing] is the sole cause today. */
sealed interface DateProblem {
    data object Missing : DateProblem
}

/**
 * Pure, side-effect-free validation of [TransactionEditFormState] — the
 * `OnboardingState.BalanceProblem` precedent design.md cites, moved into its own type because
 * this form has three independent problem axes instead of one.
 *
 * Not `internal`: it is carried as a field on the public [EditTransactionUiState.Editing], and
 * Kotlin does not allow a public declaration to expose an internal type in its own public API.
 * In practice only [EditTransactionViewModel] and this module's own tests construct one via [of]
 * — the screen just reads the already-computed [amountProblem]/[allocationProblem]/[dateProblem].
 */
data class TransactionEditValidation(
    val amountProblem: AmountProblem?,
    val allocationProblem: AllocationProblem?,
    val dateProblem: DateProblem?,
) {
    val isValid: Boolean get() = amountProblem == null && allocationProblem == null && dateProblem == null

    companion object {
        /**
         * [currency] is the entry's own posting currency — the amount and every allocation are
         * interpreted in it, since this form does not offer a currency picker (an edit never
         * changes what currency an entry is denominated in).
         */
        fun of(form: TransactionEditFormState, entryType: EntryType, currency: CurrencyCode): TransactionEditValidation {
            val amountProblem = amountProblem(form.amountText)
            return TransactionEditValidation(
                amountProblem = amountProblem,
                // Transfers never carry a category (LedgerEntry.init forbids it), so the split
                // editor is not offered for one and its allocations, if any linger in state, are
                // never validated.
                allocationProblem = if (entryType == EntryType.TRANSFER) {
                    null
                } else {
                    allocationProblem(form, currency, amountProblem)
                },
                dateProblem = if (form.dateText.isBlank()) DateProblem.Missing else null,
            )
        }

        private fun amountProblem(amountText: String): AmountProblem? {
            val trimmed = amountText.trim()
            val parsed = AmountInput.toDecimalOrNull(trimmed)
            return when {
                parsed == null && AmountInput.isAmbiguousGrouping(trimmed) -> AmountProblem.Ambiguous
                parsed == null -> AmountProblem.NotANumber
                BigDecimal.parseString(parsed).compareTo(BigDecimal.ZERO) <= 0 -> AmountProblem.NotPositive
                else -> null
            }
        }

        private fun allocationProblem(
            form: TransactionEditFormState,
            currency: CurrencyCode,
            amountProblem: AmountProblem?,
        ): AllocationProblem? {
            if (form.allocations.isEmpty()) return null
            if (form.allocations.any { it.categoryId.isNullOrBlank() }) return AllocationProblem.NoCategory

            var sum = Money.zero(currency)
            for (draft in form.allocations) {
                val parsed = AmountInput.toDecimalOrNull(draft.amountText.trim())?.let { BigDecimal.parseString(it) }
                if (parsed == null || parsed.compareTo(BigDecimal.ZERO) <= 0) return AllocationProblem.EmptySlice
                sum += Money(parsed, currency)
            }

            // The total amount is invalid on its own terms — nothing meaningful to compare the
            // allocations against yet, and reporting both would just be the same mistake twice.
            if (amountProblem != null) return null

            val total = Money(BigDecimal.parseString(AmountInput.toDecimalOrNull(form.amountText.trim())!!).abs(), currency)
            val remaining = total - sum
            return if (remaining.amount.compareTo(BigDecimal.ZERO) != 0) AllocationProblem.SumMismatch(remaining) else null
        }

        /**
         * The split-allocation editor's own live "remaining" line — `|amountText| - Σ
         * allocations` — shown while the user types, independent of [AllocationProblem].
         * Deliberately a separate, shorter pass rather than reused from [allocationProblem]:
         * that function also gates on each slice being positive and non-blank (so it can report
         * [AllocationProblem.EmptySlice]/[AllocationProblem.NoCategory]), while this is a plain
         * display value with no gating of its own — it shows whatever the arithmetic is, even a
         * negative "over-allocated" remaining. Returns `null` only when the total or an
         * allocation's amount cannot be parsed yet, since there is nothing to subtract.
         */
        fun remainingAllocation(amountText: String, allocations: List<AllocationDraft>, currency: CurrencyCode): Money? {
            val totalText = AmountInput.toDecimalOrNull(amountText.trim()) ?: return null
            var sum = Money.zero(currency)
            for (draft in allocations) {
                val parsedText = AmountInput.toDecimalOrNull(draft.amountText.trim()) ?: return null
                sum += Money(BigDecimal.parseString(parsedText), currency)
            }
            return Money(BigDecimal.parseString(totalText).abs(), currency) - sum
        }
    }
}
