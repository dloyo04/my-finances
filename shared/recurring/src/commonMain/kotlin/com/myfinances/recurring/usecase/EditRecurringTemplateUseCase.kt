package com.myfinances.recurring.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.repository.RecurringTemplateRepository
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * Edits the editable fields of an existing recurring template (name, description, amount,
 * category, end date, frequency). Existence-checked via [RecurringTemplateRepository.getById]
 * first, per project convention.
 *
 * Account references ([com.myfinances.recurring.domain.RecurringTemplate.sourceId] /
 * [com.myfinances.recurring.domain.RecurringTemplate.destinationId]) and [startDate] are
 * intentionally NOT editable here — changing the economic direction or schedule anchor of
 * an in-flight template is a bigger decision than a simple edit; cancel and recreate for
 * that case.
 */
class EditRecurringTemplateUseCase(
    private val recurringTemplateRepository: RecurringTemplateRepository,
) {

    sealed class Result {
        /** The template was updated. */
        data object Updated : Result()

        /** No template exists with the given id. */
        data object TemplateNotFound : Result()

        /** The proposed name is blank (empty or whitespace only). */
        data object BlankName : Result()

        /** The proposed amount is not strictly greater than zero. */
        data object InvalidAmount : Result()

        /** [endDate] is present but not strictly after the template's startDate. */
        data object InvalidEndDate : Result()
    }

    suspend operator fun invoke(
        id: String,
        name: String,
        description: String?,
        amount: Money,
        categoryId: String?,
        endDate: LocalDate?,
        frequency: RecurringFrequency,
        now: Instant,
    ): Result {
        val existing = recurringTemplateRepository.getById(id) ?: return Result.TemplateNotFound
        if (name.isBlank()) return Result.BlankName
        if (amount.amount <= BigDecimal.ZERO) return Result.InvalidAmount
        if (endDate != null && endDate <= existing.startDate) return Result.InvalidEndDate

        recurringTemplateRepository.update(
            existing.copy(
                name = name,
                description = description,
                amount = amount,
                categoryId = categoryId,
                endDate = endDate,
                frequency = frequency,
                updatedAt = now,
            ),
        )
        return Result.Updated
    }
}
