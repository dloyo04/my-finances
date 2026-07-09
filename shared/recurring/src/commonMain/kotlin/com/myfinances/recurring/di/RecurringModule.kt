package com.myfinances.recurring.di

import com.myfinances.ledger.usecase.CreateTransactionUseCase
import com.myfinances.recurring.db.RecurringDatabase
import com.myfinances.recurring.db.RoomRecurringBackupWriter
import com.myfinances.recurring.db.RoomRecurringOccurrenceRepository
import com.myfinances.recurring.db.RoomRecurringTemplateRepository
import com.myfinances.recurring.domain.RecurringScheduleService
import com.myfinances.recurring.repository.RecurringBackupWriter
import com.myfinances.recurring.repository.RecurringOccurrenceRepository
import com.myfinances.recurring.repository.RecurringTemplateRepository
import com.myfinances.recurring.usecase.CancelRecurringTemplateUseCase
import com.myfinances.recurring.usecase.CreateRecurringTemplateUseCase
import com.myfinances.recurring.usecase.EditRecurringTemplateUseCase
import com.myfinances.recurring.usecase.PauseRecurringTemplateUseCase
import com.myfinances.recurring.usecase.ProcessDueRecurringTemplatesUseCase
import com.myfinances.recurring.usecase.ResumeRecurringTemplateUseCase
import org.koin.dsl.module
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Koin module for the recurring-templates capability.
 *
 * Wires the Room-backed repository adapters against the [RecurringDatabase] singleton,
 * which is provided by the platform-specific factory (see androidMain
 * `recurringAndroidModule`). Also wires the pure [RecurringScheduleService], the recurring
 * template lifecycle use cases, and [ProcessDueRecurringTemplatesUseCase] — which pulls in
 * `ledger`'s [CreateTransactionUseCase] via Koin (requires `ledgerModule` to also be loaded).
 *
 * [ProcessDueRecurringTemplatesUseCase.idFactory] uses [Uuid.random] since the project has
 * no dedicated uuid dependency; ids for manually-created templates are still supplied by
 * the caller, matching every other module's convention.
 */
@OptIn(ExperimentalUuidApi::class)
val recurringModule = module {
    single<RecurringTemplateRepository> {
        RoomRecurringTemplateRepository(get<RecurringDatabase>().recurringTemplateDao())
    }
    single<RecurringOccurrenceRepository> {
        RoomRecurringOccurrenceRepository(get<RecurringDatabase>().recurringOccurrenceDao())
    }
    single<RecurringBackupWriter> { RoomRecurringBackupWriter(get<RecurringDatabase>().recurringWriteDao()) }
    single { RecurringScheduleService() }

    factory { CreateRecurringTemplateUseCase(get()) }
    factory { EditRecurringTemplateUseCase(get()) }
    factory { PauseRecurringTemplateUseCase(get()) }
    factory { ResumeRecurringTemplateUseCase(get()) }
    factory { CancelRecurringTemplateUseCase(get()) }
    factory {
        ProcessDueRecurringTemplatesUseCase(
            recurringTemplateRepository = get(),
            recurringOccurrenceRepository = get(),
            recurringScheduleService = get(),
            createTransactionUseCase = get<CreateTransactionUseCase>(),
            idFactory = { Uuid.random().toString() },
        )
    }
}
