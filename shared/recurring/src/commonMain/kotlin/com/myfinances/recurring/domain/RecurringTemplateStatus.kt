package com.myfinances.recurring.domain

/**
 * Lifecycle state of a [RecurringTemplate].
 *
 * - [ACTIVE]: eligible for processing by [RecurringScheduleService.getDueOccurrences].
 * - [PAUSED]: temporarily excluded from processing; can be resumed back to [ACTIVE].
 * - [COMPLETED]: reached its [RecurringTemplate.endDate]; terminal, never processed again.
 * - [CANCELLED]: manually stopped before completion; terminal, never processed again.
 */
enum class RecurringTemplateStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    CANCELLED,
}
