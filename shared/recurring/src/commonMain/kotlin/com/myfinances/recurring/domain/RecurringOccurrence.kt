package com.myfinances.recurring.domain

import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.domain.SourceOfEntry
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * A single scheduled materialization of a [RecurringTemplate] on a specific
 * [scheduledDate].
 *
 * [generate] and [skip] never mutate in place — like [RecurringTemplate], this is an
 * immutable value; callers persist the returned copy.
 */
data class RecurringOccurrence(
    val id: String,
    val templateId: String,
    val scheduledDate: LocalDate,
    val status: RecurringOccurrenceStatus = RecurringOccurrenceStatus.PENDING,
    val generatedEntryId: String? = null,
    val notes: String? = null,
) {
    /**
     * Builds the [LedgerEntry] this occurrence represents, from [template].
     *
     * Direction and account are derived from [RecurringTemplate.direction]: an EXPENSE
     * posts a negative amount to [RecurringTemplate.sourceId]; an INCOME posts a positive
     * amount to [RecurringTemplate.destinationId]. Does not persist anything or mutate
     * this occurrence — callers are responsible for marking the occurrence GENERATED
     * (via `copy(status = RecurringOccurrenceStatus.GENERATED, generatedEntryId = entry.id)`)
     * once the returned entry is durably saved.
     */
    fun generate(
        template: RecurringTemplate,
        ledgerEntryId: String,
        postingId: String,
        occurredAt: Instant,
        recordedAt: Instant = occurredAt,
    ): LedgerEntry {
        require(template.id == templateId) {
            "Occurrence templateId ($templateId) does not match template.id (${template.id})"
        }

        val accountId = when (template.direction) {
            EntryDirection.INCOME -> requireNotNull(template.destinationId)
            EntryDirection.EXPENSE -> requireNotNull(template.sourceId)
        }
        val signedAmount = when (template.direction) {
            EntryDirection.INCOME -> template.amount.amount
            EntryDirection.EXPENSE -> template.amount.amount.negate()
        }
        val entryType = when (template.direction) {
            EntryDirection.INCOME -> EntryType.INCOME
            EntryDirection.EXPENSE -> EntryType.EXPENSE
        }

        return LedgerEntry(
            id = ledgerEntryId,
            entryType = entryType,
            postings = listOf(
                Posting(
                    id = postingId,
                    ledgerEntryId = ledgerEntryId,
                    accountId = accountId,
                    amount = signedAmount,
                    currency = template.amount.currency,
                ),
            ),
            occurredAt = occurredAt,
            recordedAt = recordedAt,
            payee = template.name,
            note = template.description,
            categoryId = template.categoryId,
            sourceOfEntry = SourceOfEntry.RECURRING,
            recurringOccurrenceId = id,
        )
    }

    /** Omits this occurrence without generating an entry, recording an optional [reason]. */
    fun skip(reason: String? = null): RecurringOccurrence =
        copy(status = RecurringOccurrenceStatus.SKIPPED, notes = reason ?: notes)
}
