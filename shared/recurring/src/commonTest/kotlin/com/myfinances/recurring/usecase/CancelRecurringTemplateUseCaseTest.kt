package com.myfinances.recurring.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.domain.RecurringTemplateStatus
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CancelRecurringTemplateUseCaseTest {

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun stubTemplate(status: RecurringTemplateStatus = RecurringTemplateStatus.ACTIVE) = RecurringTemplate(
        id = "tpl-1",
        name = "Netflix",
        amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
        sourceId = "acc-1",
        startDate = LocalDate(2026, 1, 1),
        frequency = RecurringFrequency.MONTHLY,
        status = status,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `cancelling an ACTIVE template marks it CANCELLED`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate()))
        val useCase = CancelRecurringTemplateUseCase(repository)

        val result = useCase("tpl-1", now)

        assertEquals(CancelRecurringTemplateUseCase.Result.Cancelled, result)
        assertEquals(RecurringTemplateStatus.CANCELLED, repository.getById("tpl-1")!!.status)
    }

    @Test
    fun `cancelling a missing template returns TemplateNotFound`() = runTest {
        val repository = FakeRecurringTemplateRepository()
        val useCase = CancelRecurringTemplateUseCase(repository)

        assertEquals(CancelRecurringTemplateUseCase.Result.TemplateNotFound, useCase("missing", now))
    }

    @Test
    fun `cancelling an already CANCELLED template returns InvalidStatusTransition`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate(RecurringTemplateStatus.CANCELLED)))
        val useCase = CancelRecurringTemplateUseCase(repository)

        assertEquals(CancelRecurringTemplateUseCase.Result.InvalidStatusTransition, useCase("tpl-1", now))
    }
}
