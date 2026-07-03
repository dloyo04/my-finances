package com.myfinances.recurring.usecase

import com.myfinances.recurring.domain.RecurringTemplateStatus
import com.myfinances.recurring.repository.RecurringTemplateRepository
import kotlinx.datetime.Instant

/**
 * Pauses an [com.myfinances.recurring.domain.RecurringTemplateStatus.ACTIVE] template,
 * excluding it from processing until [ResumeRecurringTemplateUseCase] reactivates it.
 */
class PauseRecurringTemplateUseCase(
    private val recurringTemplateRepository: RecurringTemplateRepository,
) {

    sealed class Result {
        /** The template was paused. */
        data object Paused : Result()

        /** No template exists with the given id. */
        data object TemplateNotFound : Result()

        /** The template is not currently ACTIVE, so it cannot be paused. */
        data object InvalidStatusTransition : Result()
    }

    suspend operator fun invoke(templateId: String, now: Instant): Result {
        val existing = recurringTemplateRepository.getById(templateId) ?: return Result.TemplateNotFound
        if (existing.status != RecurringTemplateStatus.ACTIVE) return Result.InvalidStatusTransition

        recurringTemplateRepository.update(
            existing.copy(status = RecurringTemplateStatus.PAUSED, updatedAt = now),
        )
        return Result.Paused
    }
}
