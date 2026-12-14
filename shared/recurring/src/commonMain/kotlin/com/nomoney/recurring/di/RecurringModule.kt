package com.nomoney.recurring.di

import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.recurring.db.RecurringDatabase
import com.nomoney.recurring.db.RoomRecurringBackupWriter
import com.nomoney.recurring.db.RoomRecurringOccurrenceRepository
import com.nomoney.recurring.db.RoomRecurringTemplateRepository
import com.nomoney.recurring.domain.RecurringScheduleService
import com.nomoney.recurring.repository.RecurringBackupWriter
import com.nomoney.recurring.repository.RecurringOccurrenceRepository
import com.nomoney.recurring.repository.RecurringTemplateRepository
import com.nomoney.recurring.usecase.CancelRecurringTemplateUseCase
import com.nomoney.recurring.usecase.CreateRecurringTemplateUseCase
import com.nomoney.recurring.usecase.EditRecurringTemplateUseCase
import com.nomoney.recurring.usecase.PauseRecurringTemplateUseCase
import com.nomoney.recurring.usecase.ProcessDueRecurringTemplatesUseCase
import com.nomoney.recurring.usecase.ResumeRecurringTemplateUseCase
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
