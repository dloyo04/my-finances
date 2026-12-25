package com.nomoney.sources.di

import com.nomoney.sources.db.RoomIncomeSourceRepository
import com.nomoney.sources.db.RoomSourcesBackupWriter
import com.nomoney.sources.db.SourcesDatabase
import com.nomoney.sources.repository.IncomeSourceRepository
import com.nomoney.sources.repository.SourcesBackupWriter
import com.nomoney.sources.usecase.ArchiveIncomeSourceUseCase
import com.nomoney.sources.usecase.CreateIncomeSourceUseCase
import com.nomoney.sources.usecase.EditIncomeSourceUseCase
import com.nomoney.sources.usecase.HasIncomeSourceMovementsUseCase
import com.nomoney.sources.usecase.UnarchiveIncomeSourceUseCase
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
