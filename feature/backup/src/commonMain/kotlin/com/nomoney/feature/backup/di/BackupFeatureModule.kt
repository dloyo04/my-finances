package com.nomoney.feature.backup.di

import com.nomoney.feature.backup.BackupViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val backupFeatureModule = module {
    viewModel {
        BackupViewModel(
            createBackupUseCase = get(),
            restoreBackupUseCase = get(),
            ledgerEntryRepository = get(),
            reportExportService = get(),
        )
    }
}
