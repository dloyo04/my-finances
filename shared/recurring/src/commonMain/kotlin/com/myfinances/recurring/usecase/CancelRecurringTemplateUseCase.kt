package com.myfinances.recurring.usecase

import com.myfinances.recurring.domain.RecurringTemplateStatus
import com.myfinances.recurring.repository.RecurringTemplateRepository
import kotlinx.datetime.Instant

/**
 * Cancels a recurring template, permanently excluding it from processing.
 *
 * Terminal: a CANCELLED template can never be resumed (unlike PAUSED). Both ACTIVE and
 * PAUSED templates can be cancelled; COMPLETED/CANCELLED templates cannot (they are
 * already terminal).
 */
class CancelRecurringTemplateUseCase(
    private val recurringTemplateRepository: RecurringTemplateRepository,
) {

    sealed class Result {
        /** The template was cancelled. */
        data object Cancelled : Result()

        /** No template exists with the given id. */
        data object TemplateNotFound : Result()

        /** The template is already terminal (COMPLETED or CANCELLED). */
        data object InvalidStatusTransition : Result()
    }

    suspend operator fun invoke(templateId: String, now: Instant): Result {
        val existing = recurringTemplateRepository.getById(templateId) ?: return Result.TemplateNotFound
        if (existing.status == RecurringTemplateStatus.COMPLETED || existing.status == RecurringTemplateStatus.CANCELLED) {
            return Result.InvalidStatusTransition
        }

        recurringTemplateRepository.update(
            existing.copy(status = RecurringTemplateStatus.CANCELLED, updatedAt = now),
        )
        return Result.Cancelled
    }
}
