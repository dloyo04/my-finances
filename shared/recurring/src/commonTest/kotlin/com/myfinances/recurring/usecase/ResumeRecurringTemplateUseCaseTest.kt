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

class ResumeRecurringTemplateUseCaseTest {

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun stubTemplate(status: RecurringTemplateStatus) = RecurringTemplate(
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
    fun `resuming a PAUSED template marks it ACTIVE`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate(RecurringTemplateStatus.PAUSED)))
        val useCase = ResumeRecurringTemplateUseCase(repository)

        val result = useCase("tpl-1", now)

        assertEquals(ResumeRecurringTemplateUseCase.Result.Resumed, result)
        assertEquals(RecurringTemplateStatus.ACTIVE, repository.getById("tpl-1")!!.status)
    }

    @Test
    fun `resuming a missing template returns TemplateNotFound`() = runTest {
        val repository = FakeRecurringTemplateRepository()
        val useCase = ResumeRecurringTemplateUseCase(repository)

        assertEquals(ResumeRecurringTemplateUseCase.Result.TemplateNotFound, useCase("missing", now))
    }

    @Test
    fun `resuming a COMPLETED template returns InvalidStatusTransition`() = runTest {
        val repository = FakeRecurringTemplateRepository(listOf(stubTemplate(RecurringTemplateStatus.COMPLETED)))
        val useCase = ResumeRecurringTemplateUseCase(repository)

        val result = useCase("tpl-1", now)

        assertEquals(ResumeRecurringTemplateUseCase.Result.InvalidStatusTransition, result)
        assertEquals(RecurringTemplateStatus.COMPLETED, repository.getById("tpl-1")!!.status)
    }
}
