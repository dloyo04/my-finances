package com.myfinances.sources.di

import com.myfinances.sources.db.RoomIncomeSourceRepository
import com.myfinances.sources.db.RoomSourcesBackupWriter
import com.myfinances.sources.db.SourcesDatabase
import com.myfinances.sources.repository.IncomeSourceRepository
import com.myfinances.sources.repository.SourcesBackupWriter
import com.myfinances.sources.usecase.ArchiveIncomeSourceUseCase
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase
import com.myfinances.sources.usecase.EditIncomeSourceUseCase
import com.myfinances.sources.usecase.HasIncomeSourceMovementsUseCase
import com.myfinances.sources.usecase.UnarchiveIncomeSourceUseCase
import org.koin.dsl.module

/**
 * Koin module for the income-sources capability.
 *
 * Wires the Room-backed repository adapter against the [SourcesDatabase] singleton, which
 * is provided by the platform-specific factory (see androidMain `sourcesAndroidModule`).
 * Also wires the income-source use cases.
 */
val sourcesModule = module {
    single<IncomeSourceRepository> { RoomIncomeSourceRepository(get<SourcesDatabase>().incomeSourceDao()) }
    single<SourcesBackupWriter> {
        RoomSourcesBackupWriter(get<SourcesDatabase>().incomeSourceWriteDao())
    }

    factory { CreateIncomeSourceUseCase(get()) }
    factory { EditIncomeSourceUseCase(get()) }
    factory { ArchiveIncomeSourceUseCase(get()) }
    factory { UnarchiveIncomeSourceUseCase(get()) }
    factory { HasIncomeSourceMovementsUseCase(get()) }
}
