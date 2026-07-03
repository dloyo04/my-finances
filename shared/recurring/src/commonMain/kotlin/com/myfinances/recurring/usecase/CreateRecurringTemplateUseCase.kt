package com.myfinances.recurring.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.repository.RecurringTemplateRepository
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * Creates a new recurring template after validating it against [RecurringTemplate]'s
 * invariants up front, so a bad request returns a typed [Result] instead of throwing an
 * uncaught [IllegalArgumentException] from the domain constructor.
 */
class CreateRecurringTemplateUseCase(
    private val recurringTemplateRepository: RecurringTemplateRepository,
) {

    sealed class Result {
        /** The template was created. */
        data class Created(val template: RecurringTemplate) : Result()

        /** The proposed name is blank (empty or whitespace only). */
        data object BlankName : Result()

        /** The proposed amount is not strictly greater than zero. */
        data object InvalidAmount : Result()

        /** [endDate] is present but not strictly after [startDate]. */
        data object InvalidEndDate : Result()

        /** Neither or both of sourceId/destinationId were provided. */
        data object InvalidAccountReference : Result()
    }

    suspend operator fun invoke(
        id: String,
        name: String,
        description: String? = null,
        amount: Money,
        sourceId: String? = null,
        destinationId: String? = null,
        categoryId: String? = null,
        startDate: LocalDate,
        endDate: LocalDate? = null,
        frequency: RecurringFrequency,
        now: Instant,
    ): Result {
        if (name.isBlank()) return Result.BlankName
        if (amount.amount <= BigDecimal.ZERO) return Result.InvalidAmount
        if (endDate != null && endDate <= startDate) return Result.InvalidEndDate
        if ((sourceId != null) == (destinationId != null)) return Result.InvalidAccountReference

        val template = RecurringTemplate(
            id = id,
            name = name,
            description = description,
            amount = amount,
            sourceId = sourceId,
            destinationId = destinationId,
            categoryId = categoryId,
            startDate = startDate,
            endDate = endDate,
            frequency = frequency,
            createdAt = now,
            updatedAt = now,
        )
        recurringTemplateRepository.create(template)
        return Result.Created(template)
    }
}
