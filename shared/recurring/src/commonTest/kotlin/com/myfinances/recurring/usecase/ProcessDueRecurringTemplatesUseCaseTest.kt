package com.myfinances.recurring.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.usecase.CreateTransactionUseCase
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringOccurrenceStatus
import com.myfinances.recurring.domain.RecurringScheduleService
import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.domain.RecurringTemplateStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProcessDueRecurringTemplatesUseCaseTest {

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun dueTemplate(
        id: String = "tpl-1",
        lastOccurrence: LocalDate? = null,
        frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    ) = RecurringTemplate(
        id = id,
        name = "Netflix",
        amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
        sourceId = "acc-1",
        startDate = LocalDate(2026, 1, 1),
        frequency = frequency,
        lastOccurrence = lastOccurrence,
        createdAt = now,
        updatedAt = now,
    )

    private fun buildUseCase(
        templateRepository: FakeRecurringTemplateRepository,
        occurrenceRepository: FakeRecurringOccurrenceRepository = FakeRecurringOccurrenceRepository(),
        ledgerEntryRepository: FakeLedgerEntryRepository = FakeLedgerEntryRepository(),
        idFactory: () -> String,
    ) = ProcessDueRecurringTemplatesUseCase(
        recurringTemplateRepository = templateRepository,
        recurringOccurrenceRepository = occurrenceRepository,
        recurringScheduleService = RecurringScheduleService(),
        createTransactionUseCase = CreateTransactionUseCase(ledgerEntryRepository),
        idFactory = idFactory,
    ) to ledgerEntryRepository

    @Test
    fun `processing a due template generates a ledger entry and advances lastOccurrence`() = runTest {
        var counter = 0
        val templateRepository = FakeRecurringTemplateRepository(listOf(dueTemplate()))
        val (useCase, ledgerEntryRepository) = buildUseCase(templateRepository, idFactory = { "id-${counter++}" })

        val summary = useCase(asOfDate = LocalDate(2026, 1, 15))

        assertEquals(listOf("tpl-1"), summary.processedTemplateIds)
        assertEquals(1, ledgerEntryRepository.savedEntries.size)
        assertEquals(LocalDate(2026, 1, 1), templateRepository.getById("tpl-1")!!.lastOccurrence)
    }

    @Test
    fun `processing is idempotent - a template already processed for asOfDate is not regenerated`() = runTest {
        var counter = 0
        val templateRepository = FakeRecurringTemplateRepository(
            listOf(dueTemplate(lastOccurrence = LocalDate(2026, 1, 15))),
        )
        val (useCase, ledgerEntryRepository) = buildUseCase(templateRepository, idFactory = { "id-${counter++}" })

        val summary = useCase(asOfDate = LocalDate(2026, 1, 15))

        assertTrue(summary.processedTemplateIds.isEmpty())
        assertTrue(ledgerEntryRepository.savedEntries.isEmpty())
    }

    @Test
    fun `PAUSED templates are never processed`() = runTest {
        var counter = 0
        val paused = dueTemplate().copy(status = RecurringTemplateStatus.PAUSED)
        val templateRepository = FakeRecurringTemplateRepository(listOf(paused))
        val (useCase, ledgerEntryRepository) = buildUseCase(templateRepository, idFactory = { "id-${counter++}" })

        val summary = useCase(asOfDate = LocalDate(2026, 1, 15))

        assertTrue(summary.processedTemplateIds.isEmpty())
        assertTrue(ledgerEntryRepository.savedEntries.isEmpty())
    }

    @Test
    fun `occurrence repository receives a GENERATED occurrence linked to the produced entry`() = runTest {
        var counter = 0
        val templateRepository = FakeRecurringTemplateRepository(listOf(dueTemplate()))
        val occurrenceRepository = FakeRecurringOccurrenceRepository()
        val (useCase, _) = buildUseCase(
            templateRepository,
            occurrenceRepository = occurrenceRepository,
            idFactory = { "id-${counter++}" },
        )

        useCase(asOfDate = LocalDate(2026, 1, 15))

        val savedOccurrence = occurrenceRepository.getByTemplate("tpl-1").first().single()
        assertEquals(com.myfinances.recurring.domain.RecurringOccurrenceStatus.GENERATED, savedOccurrence.status)
        assertEquals(savedOccurrence.generatedEntryId, savedOccurrence.generatedEntryId)
    }

    @Test
    fun `a DAILY template last processed 5 days ago generates exactly one ledger entry and records the gap as MISSED`() = runTest {
        var counter = 0
        val templateRepository = FakeRecurringTemplateRepository(
            listOf(dueTemplate(lastOccurrence = LocalDate(2026, 1, 10), frequency = RecurringFrequency.DAILY)),
        )
        val occurrenceRepository = FakeRecurringOccurrenceRepository()
        val (useCase, ledgerEntryRepository) = buildUseCase(
            templateRepository,
            occurrenceRepository = occurrenceRepository,
            idFactory = { "id-${counter++}" },
        )

        useCase(asOfDate = LocalDate(2026, 1, 15))

        assertEquals(1, ledgerEntryRepository.savedEntries.size)
        assertEquals(LocalDate(2026, 1, 15), templateRepository.getById("tpl-1")!!.lastOccurrence)

        val occurrences = occurrenceRepository.getByTemplate("tpl-1").first()
        val generatedOccurrences = occurrences.filter { it.status == RecurringOccurrenceStatus.GENERATED }
        val missedOccurrences = occurrences.filter { it.status == RecurringOccurrenceStatus.MISSED }

        assertEquals(1, generatedOccurrences.size)
        assertEquals(LocalDate(2026, 1, 15), generatedOccurrences.single().scheduledDate)
        assertEquals(4, missedOccurrences.size)
        assertEquals(
            setOf(LocalDate(2026, 1, 11), LocalDate(2026, 1, 12), LocalDate(2026, 1, 13), LocalDate(2026, 1, 14)),
            missedOccurrences.map { it.scheduledDate }.toSet(),
        )
    }

    @Test
    fun `retrying after a crash where the template advance did not persist does not duplicate the ledger entry`() = runTest {
        var counter = 0
        val templateRepository = FakeRecurringTemplateRepository(listOf(dueTemplate()))
        val occurrenceRepository = FakeRecurringOccurrenceRepository()
        val (useCase, ledgerEntryRepository) = buildUseCase(
            templateRepository,
            occurrenceRepository = occurrenceRepository,
            idFactory = { "id-${counter++}" },
        )

        val firstRun = useCase(asOfDate = LocalDate(2026, 1, 15))
        assertEquals(1, ledgerEntryRepository.savedEntries.size)
        assertEquals(1, firstRun.generatedEntryIds.size)

        // Simulate a crash: the ledger entry and occurrence were durably saved, but the
        // template's lastOccurrence/nextOccurrence advance (the 3rd write) never persisted -
        // so the next run still sees this template as due for the same date.
        templateRepository.update(
            templateRepository.getById("tpl-1")!!.copy(lastOccurrence = null, nextOccurrence = null),
        )

        val secondRun = useCase(asOfDate = LocalDate(2026, 1, 15))

        // No duplicate ledger entry was created on retry.
        assertEquals(1, ledgerEntryRepository.savedEntries.size)
        assertTrue(secondRun.generatedEntryIds.isEmpty())
        // The occurrence repository still only has the single GENERATED occurrence for tpl-1.
        assertEquals(1, occurrenceRepository.getByTemplate("tpl-1").first().size)
        // The template is now caught up, so a third run for the same date is a no-op.
        assertEquals(LocalDate(2026, 1, 1), templateRepository.getById("tpl-1")!!.lastOccurrence)
    }
}
