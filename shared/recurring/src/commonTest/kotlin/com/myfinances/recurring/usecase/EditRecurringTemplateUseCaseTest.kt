package com.myfinances.recurring.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringTemplate
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class EditRecurringTemplateUseCaseTest {

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun stubTemplate() = RecurringTemplate(
        id = "tpl-1",
        name = "Netflix",
        amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
        sourceId = "acc-1",
        startDate = LocalDate(2026, 1, 1),
        frequency = RecurringFrequency.MONTHLY,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `editing an existing template persists the change`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate()))
        val useCase = EditRecurringTemplateUseCase(repository)

        val result = useCase(
            id = "tpl-1",
            name = "Netflix Premium",
            description = null,
            amount = Money(BigDecimal.parseString("15.99"), CurrencyCode("USD")),
            categoryId = null,
            endDate = null,
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(EditRecurringTemplateUseCase.Result.Updated, result)
        assertEquals("Netflix Premium", repository.getById("tpl-1")!!.name)
    }

    @Test
    fun `editing a missing template returns TemplateNotFound`() = runTest {
        val repository = FakeRecurringTemplateRepository()
        val useCase = EditRecurringTemplateUseCase(repository)

        val result = useCase(
            id = "missing",
            name = "Netflix",
            description = null,
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            categoryId = null,
            endDate = null,
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(EditRecurringTemplateUseCase.Result.TemplateNotFound, result)
    }

    @Test
    fun `editing with a blank name returns BlankName without persisting`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate()))
        val useCase = EditRecurringTemplateUseCase(repository)

        val result = useCase(
            id = "tpl-1",
            name = "   ",
            description = null,
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            categoryId = null,
            endDate = null,
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(EditRecurringTemplateUseCase.Result.BlankName, result)
        assertEquals("Netflix", repository.getById("tpl-1")!!.name)
    }

    @Test
    fun `editing with zero amount returns InvalidAmount`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate()))
        val useCase = EditRecurringTemplateUseCase(repository)

        val result = useCase(
            id = "tpl-1",
            name = "Netflix",
            description = null,
            amount = Money(BigDecimal.ZERO, CurrencyCode("USD")),
            categoryId = null,
            endDate = null,
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(EditRecurringTemplateUseCase.Result.InvalidAmount, result)
    }

    @Test
    fun `editing with negative amount returns InvalidAmount`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate()))
        val useCase = EditRecurringTemplateUseCase(repository)

        val result = useCase(
            id = "tpl-1",
            name = "Netflix",
            description = null,
            amount = Money(BigDecimal.parseString("-15.99"), CurrencyCode("USD")),
            categoryId = null,
            endDate = null,
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )

        assertEquals(EditRecurringTemplateUseCase.Result.InvalidAmount, result)
    }

    @Test
    fun `editing with endDate on or before startDate returns InvalidEndDate`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate()))
        val useCase = EditRecurringTemplateUseCase(repository)

        // The startDate of stubTemplate is 2026-01-01
        val resultEqual = useCase(
            id = "tpl-1",
            name = "Netflix",
            description = null,
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            categoryId = null,
            endDate = LocalDate(2026, 1, 1),
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )
        assertEquals(EditRecurringTemplateUseCase.Result.InvalidEndDate, resultEqual)

        val resultBefore = useCase(
            id = "tpl-1",
            name = "Netflix",
            description = null,
            amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
            categoryId = null,
            endDate = LocalDate(2025, 12, 31),
            frequency = RecurringFrequency.MONTHLY,
            now = now,
        )
        assertEquals(EditRecurringTemplateUseCase.Result.InvalidEndDate, resultBefore)
    }
}
