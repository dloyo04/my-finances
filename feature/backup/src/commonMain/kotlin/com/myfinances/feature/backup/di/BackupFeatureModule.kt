package com.myfinances.feature.backup.di

import com.myfinances.feature.backup.BackupViewModel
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
