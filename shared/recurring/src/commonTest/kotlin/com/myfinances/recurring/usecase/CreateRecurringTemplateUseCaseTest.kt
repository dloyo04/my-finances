package com.myfinances.recurring.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CreateRecurringTemplateUseCaseTest {

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun useCase(repository: FakeRecurringTemplateRepository = FakeRecurringTemplateRepository()) =
        CreateRecurringTemplateUseCase(repository) to repository

    @Test
    fun `creating a valid template persists it`() = runTest {
        val (useCase, repository) = useCase()

        val result = useCase(
            id = "tpl-1",
            name = "Netflix",
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            sourceId = "acc-1",
            destinationId = null,
            startDate = LocalDate(2026, 1, 1),
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertIs<CreateRecurringTemplateUseCase.Result.Created>(result)
        assertEquals("Netflix", repository.getAll().first().single().name)
    }

    @Test
    fun `blank name returns BlankName without persisting`() = runTest {
        val (useCase, repository) = useCase()

        val result = useCase(
            id = "tpl-1",
            name = "   ",
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            sourceId = "acc-1",
            destinationId = null,
            startDate = LocalDate(2026, 1, 1),
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(CreateRecurringTemplateUseCase.Result.BlankName, result)
        assertEquals(0, repository.getAll().first().size)
    }

    @Test
    fun `non-positive amount returns InvalidAmount without persisting`() = runTest {
        val (useCase, repository) = useCase()

        val result = useCase(
            id = "tpl-1",
            name = "Netflix",
            amount = Money(BigDecimal.ZERO, CurrencyCode("USD")),
            sourceId = "acc-1",
            destinationId = null,
            startDate = LocalDate(2026, 1, 1),
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(CreateRecurringTemplateUseCase.Result.InvalidAmount, result)
        assertEquals(0, repository.getAll().first().size)
    }

    @Test
    fun `endDate before startDate returns InvalidEndDate without persisting`() = runTest {
        val (useCase, repository) = useCase()

        val result = useCase(
            id = "tpl-1",
            name = "Netflix",
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            sourceId = "acc-1",
            destinationId = null,
            startDate = LocalDate(2026, 2, 1),
            endDate = LocalDate(2026, 1, 1),
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(CreateRecurringTemplateUseCase.Result.InvalidEndDate, result)
        assertEquals(0, repository.getAll().first().size)
    }

    @Test
    fun `both or neither account reference returns InvalidAccountReference without persisting`() = runTest {
        val (useCase, repository) = useCase()

        val bothSet = useCase(
            id = "tpl-1",
            name = "Netflix",
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            sourceId = "acc-1",
            destinationId = "acc-2",
            startDate = LocalDate(2026, 1, 1),
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )
        val neitherSet = useCase(
            id = "tpl-2",
            name = "Netflix",
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            sourceId = null,
            destinationId = null,
            startDate = LocalDate(2026, 1, 1),
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(CreateRecurringTemplateUseCase.Result.InvalidAccountReference, bothSet)
        assertEquals(CreateRecurringTemplateUseCase.Result.InvalidAccountReference, neitherSet)
        assertEquals(0, repository.getAll().first().size)
    }
}
