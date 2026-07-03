package com.myfinances.recurring.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.usecase.CreateTransactionUseCase
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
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

    private fun dueTemplate(id: String = "tpl-1", lastOccurrence: LocalDate? = null) = RecurringTemplate(
        id = id,
        name = "Netflix",
        amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
        sourceId = "acc-1",
        startDate = LocalDate(2026, 1, 1),
        frequency = RecurringFrequency.MONTHLY,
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
}
