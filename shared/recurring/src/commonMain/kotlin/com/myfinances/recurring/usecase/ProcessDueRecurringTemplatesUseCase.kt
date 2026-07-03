package com.myfinances.recurring.usecase

import com.myfinances.ledger.usecase.CreateTransactionUseCase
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
 * This is a **plain callable use case**, not tied to any platform job/scheduler API — the
 * PR-4 spec calls this "RecurringProcessingJob", but this backend-only slice has no
 * WorkManager/platform trigger yet; whoever wires a daily trigger does so in a later
 * platform-specific slice.
 *
 * Idempotent: [RecurringTemplateRepository.findDueForProcessing] already filters by
 * `nextOccurrence <= asOfDate`, but as a defense-in-depth guard (per the spec's own
 * idempotency note) any template whose `lastOccurrence >= asOfDate` is additionally
 * skipped here, so re-running this use case for the same [LocalDate] never double-generates.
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

        for (result in generated) {
            createTransactionUseCase(result.entry)
            recurringOccurrenceRepository.save(result.occurrence)
            recurringTemplateRepository.updateLastOccurrence(
                templateId = result.updatedTemplate.id,
                lastOccurrence = requireNotNull(result.updatedTemplate.lastOccurrence),
                nextOccurrence = result.updatedTemplate.nextOccurrence,
                status = result.updatedTemplate.status,
            )
        }

        return Summary(
            processedTemplateIds = generated.map { it.updatedTemplate.id },
            generatedEntryIds = generated.map { it.entry.id },
        )
    }
}
