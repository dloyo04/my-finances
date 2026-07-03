package com.myfinances.recurring.usecase

import com.myfinances.recurring.domain.RecurringTemplateStatus
import com.myfinances.recurring.repository.RecurringTemplateRepository
import kotlinx.datetime.Instant

/**
 * Resumes a [com.myfinances.recurring.domain.RecurringTemplateStatus.PAUSED] template back
 * to [com.myfinances.recurring.domain.RecurringTemplateStatus.ACTIVE], making it eligible
 * for processing again.
 */
class ResumeRecurringTemplateUseCase(
    private val recurringTemplateRepository: RecurringTemplateRepository,
) {

    sealed class Result {
        /** The template was resumed. */
        data object Resumed : Result()

        /** No template exists with the given id. */
        data object TemplateNotFound : Result()

        /** The template is not currently PAUSED, so it cannot be resumed. */
        data object InvalidStatusTransition : Result()
    }

    suspend operator fun invoke(templateId: String, now: Instant): Result {
        val existing = recurringTemplateRepository.getById(templateId) ?: return Result.TemplateNotFound
        if (existing.status != RecurringTemplateStatus.PAUSED) return Result.InvalidStatusTransition

        recurringTemplateRepository.update(
            existing.copy(status = RecurringTemplateStatus.ACTIVE, updatedAt = now),
        )
        return Result.Resumed
    }
}
