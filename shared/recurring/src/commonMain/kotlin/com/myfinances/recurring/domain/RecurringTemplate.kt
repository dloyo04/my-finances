package com.myfinances.recurring.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * A blueprint for a recurring transaction (subscription, fixed income, standing debit,
 * etc.) that [RecurringScheduleService] uses to generate [com.myfinances.ledger.domain.LedgerEntry]
 * instances on a schedule.
 *
 * Exactly one of [sourceId] / [destinationId] is set: [sourceId] means the template
 * materializes an EXPENSE (money leaves that account); [destinationId] means it
 * materializes an INCOME (money enters that account). A recurring template never
 * represents a transfer.
 *
 * Invariants:
 *  - [name] must be non-blank.
 *  - [amount] must be > 0 (the sign/direction is derived from [direction], never stored
 *    as a negative amount here).
 *  - [endDate], if present, must be strictly after [startDate].
 *  - Exactly one of [sourceId] / [destinationId] must be non-null.
 */
data class RecurringTemplate(
    val id: String,
    val name: String,
    val description: String? = null,
    val amount: Money,
    val sourceId: String? = null,
    val destinationId: String? = null,
    val categoryId: String? = null,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val frequency: RecurringFrequency,
    val lastOccurrence: LocalDate? = null,
    val nextOccurrence: LocalDate? = null,
    val status: RecurringTemplateStatus = RecurringTemplateStatus.ACTIVE,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    init {
        require(name.isNotBlank()) { "RecurringTemplate name must not be blank" }
        require(amount.amount > BigDecimal.ZERO) { "RecurringTemplate amount must be > 0, got ${amount.amount}" }
        if (endDate != null) {
            require(endDate > startDate) { "endDate ($endDate) must be after startDate ($startDate)" }
        }
        require((sourceId != null) xor (destinationId != null)) {
            "RecurringTemplate must reference exactly one of sourceId or destinationId"
        }
    }

    /** Derived from which account reference is set (see class docs). */
    val direction: EntryDirection
        get() = if (destinationId != null) EntryDirection.INCOME else EntryDirection.EXPENSE
}
