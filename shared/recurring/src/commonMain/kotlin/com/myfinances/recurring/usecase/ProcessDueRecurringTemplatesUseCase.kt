package com.myfinances.recurring.usecase

import com.myfinances.ledger.usecase.CreateTransactionUseCase
import com.myfinances.recurring.domain.RecurringOccurrenceStatus
import com.myfinances.recurring.domain.RecurringScheduleService
import com.myfinances.recurring.repository.RecurringOccurrenceRepository
import com.myfinances.recurring.repository.RecurringTemplateRepository
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

/**
 * Processes every recurring template due on or before [invoke]'s `asOfDate`, generating a
 * [com.myfinances.ledger.domain.LedgerEntry] for each via the ledger module's own
 * [CreateTransactionUseCase] (never writing to the ledger repository directly, so its
 * invariants stay centralized there).
 *
 * This is a **plain callable use case**, not tied to any platform job/scheduler API — this
 * backend-only slice has no WorkManager/platform trigger yet; whoever wires a daily trigger
 * does so in a later platform-specific slice.
 *
 * Idempotent: [RecurringTemplateRepository.findDueForProcessing] already filters by
 * `nextOccurrence <= asOfDate`, but as a defense-in-depth guard any template whose
 * `lastOccurrence >= asOfDate` is additionally skipped here, so re-running this use case for
 * the same [LocalDate] never double-generates.
 *
 * The three writes (ledger entry, occurrence, template advance) are not wrapped in a single
 * cross-module database transaction — the ledger and recurring databases are
 * separate Room databases, so a real cross-module transaction isn't feasible without a
 * shared database or a coordinator (deferred to v2). As a lightweight (not fully atomic)
 * crash-retry guard, [recurringOccurrenceRepository] — the recurring module's own store — is
 * checked before each write: if an occurrence for a given (templateId, scheduledDate) is
 * already recorded, a prior run got far enough to persist it, so this run skips
 * re-generating the ledger entry/occurrence for that date and only catches the template's
 * `lastOccurrence` up. This covers a crash after the occurrence was durably saved but before
 * the template advance persisted; it does not cover a crash strictly between the ledger
 * write and the occurrence save, which would require touching the ledger module directly.
 */
class ProcessDueRecurringTemplatesUseCase(
    private val recurringTemplateRepository: RecurringTemplateRepository,
    private val recurringOccurrenceRepository: RecurringOccurrenceRepository,
    private val recurringScheduleService: RecurringScheduleService,
    private val createTransactionUseCase: CreateTransactionUseCase,
    private val idFactory: () -> String,
) {

    /** Outcome of a single processing run. */
    data class Summary(
        val processedTemplateIds: List<String>,
        val generatedEntryIds: List<String>,
    )

    suspend operator fun invoke(asOfDate: LocalDate): Summary {
        val dueTemplates = recurringTemplateRepository.findDueForProcessing(asOfDate)
            .filterNot { template -> template.lastOccurrence != null && template.lastOccurrence >= asOfDate }

        if (dueTemplates.isEmpty()) return Summary(emptyList(), emptyList())

        val occurredAt = asOfDate.atStartOfDayIn(TimeZone.UTC)
        val generated = recurringScheduleService.generateBatch(
            dueTemplates = dueTemplates,
            asOf = asOfDate,
            occurredAt = occurredAt,
            idFactory = idFactory,
        )

        val newlyGeneratedEntryIds = mutableListOf<String>()

        for (result in generated) {
            val alreadyGenerated = recurringOccurrenceRepository.findByTemplateAndDate(
                templateId = result.occurrence.templateId,
                scheduledDate = result.occurrence.scheduledDate,
            )?.status == RecurringOccurrenceStatus.GENERATED

            if (!alreadyGenerated) {
                createTransactionUseCase(result.entry)
                recurringOccurrenceRepository.save(result.occurrence)
                newlyGeneratedEntryIds += result.entry.id
            }

            for (missed in result.missedOccurrences) {
                val alreadyRecorded = recurringOccurrenceRepository.findByTemplateAndDate(
                    templateId = missed.templateId,
                    scheduledDate = missed.scheduledDate,
                ) != null
                if (!alreadyRecorded) {
                    recurringOccurrenceRepository.save(missed)
                }
            }

            recurringTemplateRepository.updateLastOccurrence(
                templateId = result.updatedTemplate.id,
                lastOccurrence = requireNotNull(result.updatedTemplate.lastOccurrence),
                nextOccurrence = result.updatedTemplate.nextOccurrence,
                status = result.updatedTemplate.status,
            )
        }

        return Summary(
            processedTemplateIds = generated.map { it.updatedTemplate.id },
            generatedEntryIds = newlyGeneratedEntryIds,
        )
    }
}
