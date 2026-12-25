package com.nomoney.ledger.domain

import com.nomoney.money.Money
import kotlin.time.Instant

/**
 * The unified economic record — income, expense, transfer, or adjustment.
 *
 * Invariants:
 *  - INCOME / EXPENSE / ADJUSTMENT: exactly 1 [Posting].
 *  - TRANSFER: exactly 2 [Posting]s (money always moves between two accounts).
 *  - TRANSFER / ADJUSTMENT: [categoryId] must be null (they don't represent spend or income).
 *  - The category axis is either single ([categoryId] set, [categoryAllocations] empty) or
 *    split ([categoryId] null, 2+ [categoryAllocations]) — never both, never exactly one
 *    allocation. Only INCOME / EXPENSE may be split; the allocation amounts must sum to
 *    exactly the entry's one posting amount, in the same currency.
 *
 * Derived:
 *  - [isEconomicEvent]: true for INCOME / EXPENSE; false for TRANSFER / ADJUSTMENT.
 *
 * v2-readiness fields (kept nullable/defaulted from v1 so a later bank-sync feature needs
 * no destructive migration):
 *  - [externalId]: nullable string; set by bank-sync in v2.
 *  - [reconciliationStatus]: defaults to [ReconciliationStatus.UNRECONCILED].
 *  - [sourceOfEntry]: defaults to [SourceOfEntry.MANUAL].
 *  - [recurringOccurrenceId]: set when materialized from a recurring template.
 *
 * Tags ([tags]) are free-form, user-defined labels attached to an entry — empty by default.
 * Use [withTag]/[withoutTag] to add or remove a tag immutably, and [hasTag] to test exact,
 * case-sensitive containment (e.g. for a contains-filter over a stream of entries). This tag
 * CRUD surface has no caller yet — it is awaiting the future tag-editing UI layer.
 *
 * [debtInfo] marks an entry as Debt Mode (money owed by or to a counterparty) — null for the
 * overwhelming majority of entries that carry no debt semantics. Use [LedgerEntry.matchesDebtFilter]
 * (see `DebtFilter.kt`) to test whether an entry participates in a computation under a given
 * debt filter mode.
 */
data class LedgerEntry(
    val id: String,
    val entryType: EntryType,
    val postings: List<Posting>,
    val occurredAt: Instant,
    val recordedAt: Instant,
    val payee: String? = null,
    val note: String? = null,
    val categoryId: String? = null,
    val incomeSourceId: String? = null,
    // v2-readiness fields — kept nullable/defaulted so a later bank-sync feature needs no destructive migration
    val externalId: String? = null,
    val reconciliationStatus: ReconciliationStatus = ReconciliationStatus.UNRECONCILED,
    val sourceOfEntry: SourceOfEntry = SourceOfEntry.MANUAL,
    val recurringOccurrenceId: String? = null,
    val archivedAt: Instant? = null,
    val categoryAllocations: List<CategoryAllocation> = emptyList(),
    val tags: List<String> = emptyList(),
    val debtInfo: DebtInfo? = null,
    val debtInfoKnown: Boolean = true,
    val tagsKnown: Boolean = true,
) {
    init {
        // an entry's leg count depends on its type: a transfer always moves money between
        // two accounts, everything else affects exactly one account
        when (entryType) {
            EntryType.TRANSFER -> require(postings.size == 2) {
                "Transfer must have exactly 2 postings, got ${postings.size}"
            }
            EntryType.INCOME,
            EntryType.EXPENSE,
            EntryType.ADJUSTMENT -> require(postings.size == 1) {
                "${entryType.name} must have exactly 1 posting, got ${postings.size}"
            }
        }

        // transfers and adjustments move or correct money without representing spend or
        // income, so they never carry a category
        if (entryType == EntryType.TRANSFER || entryType == EntryType.ADJUSTMENT) {
            require(categoryId == null) {
                "${entryType.name} must not have a categoryId, got '$categoryId'"
            }
        }

        // the category axis is either a single categoryId or a set of split allocations,
        // never both, and only income/expense entries represent spend that can be split
        if (categoryAllocations.isNotEmpty()) {
            require(categoryId == null) {
                "An entry cannot have both a categoryId and categoryAllocations"
            }
            require(categoryAllocations.size >= 2) {
                "A split entry needs at least 2 category allocations, got ${categoryAllocations.size}"
            }
            require(entryType == EntryType.INCOME || entryType == EntryType.EXPENSE) {
                "${entryType.name} entries cannot be split across categories"
            }

            // Money.plus enforces matching currencies for us, so a mismatched allocation
            // throws CurrencyMismatchException right where the mismatch happens
            val posting = postings.single()
            val allocatedTotal = categoryAllocations.fold(Money.zero(posting.currency)) { acc, allocation ->
                acc + allocation.amount
            }
            val postingAmount = Money(posting.amount.abs(), posting.currency)
            require(allocatedTotal.amount.compareTo(postingAmount.amount) == 0) {
                "Category allocations must sum to the posting amount: expected ${postingAmount.amount}, got ${allocatedTotal.amount}"
            }
        }
    }

    /**
     * True for INCOME and EXPENSE; false for TRANSFER and ADJUSTMENT.
     * Excludes this entry from P&L reporting when false.
     */
    val isEconomicEvent: Boolean
        get() = entryType == EntryType.INCOME || entryType == EntryType.EXPENSE

    /**
     * Returns a copy with [tag] added, matched exactly (case-sensitive). Idempotent — a tag
     * already present is not duplicated.
     *
     * @throws IllegalArgumentException if [tag] is blank or whitespace-only.
     */
    fun withTag(tag: String): LedgerEntry {
        require(tag.isNotBlank()) { "tag must not be blank" }
        return if (tag in tags) this else copy(tags = tags + tag)
    }

    /**
     * Returns a copy with every exact, case-sensitive occurrence of [tag] removed. A no-op
     * (returns this unchanged) if [tag] is not present.
     */
    fun withoutTag(tag: String): LedgerEntry =
        if (tag !in tags) this else copy(tags = tags.filterNot { it == tag })

    /** True when [tag] is present, matched exactly (case-sensitive). */
    fun hasTag(tag: String): Boolean = tag in tags
}
