package com.myfinances.ledger.di

import com.myfinances.ledger.db.AppDatabase
import com.myfinances.ledger.db.RoomAccountRepository
import com.myfinances.ledger.db.RoomLedgerBackupWriter
import com.myfinances.ledger.db.RoomLedgerEntryRepository
import com.myfinances.ledger.db.RoomProfileRepository
import com.myfinances.ledger.domain.ActiveProfileConfig
import com.myfinances.ledger.domain.BalanceService
import com.myfinances.ledger.domain.ReconciliationService
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerBackupWriter
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.ledger.repository.ProfileRepository
import com.myfinances.ledger.usecase.ArchiveAccountUseCase
import com.myfinances.ledger.usecase.CreateAccountUseCase
import com.myfinances.ledger.usecase.EditAccountUseCase
import com.myfinances.ledger.usecase.CreateTransactionUseCase
import com.myfinances.ledger.usecase.CreateTransferUseCase
import com.myfinances.ledger.usecase.DeleteTransactionUseCase
import com.myfinances.ledger.usecase.DeleteTransferUseCase
import com.myfinances.ledger.usecase.EditTransactionUseCase
import com.myfinances.ledger.usecase.EditTransferUseCase
import org.koin.dsl.module

/**
 * Koin module for the ledger capability.
 *
 * Wires the Room-backed repository adapters against the [AppDatabase] singleton, which
 * is provided by the platform-specific factory (see androidMain `ledgerAndroidModule`).
 * Also wires the account and transaction use cases, which depend only on the repository
 * ports above.
 */
val ledgerModule = module {
    single<AccountRepository> { RoomAccountRepository(get<AppDatabase>().accountDao()) }
    single<LedgerEntryRepository> {
        val database = get<AppDatabase>()
        RoomLedgerEntryRepository(
            ledgerEntryDao = database.ledgerEntryDao(),
            postingDao = database.postingDao(),
            ledgerWriteDao = database.ledgerWriteDao(),
            categoryAllocationDao = database.categoryAllocationDao(),
            corruptionReporter = get(),
        )
    }
    single<LedgerBackupWriter> { RoomLedgerBackupWriter(get<AppDatabase>().ledgerWriteDao()) }
    single<ProfileRepository> { RoomProfileRepository(get<AppDatabase>().profileDao()) }
    single { ActiveProfileConfig() }
    single { BalanceService() }
    single { ReconciliationService() }

    factory { CreateAccountUseCase(get()) }
    factory { EditAccountUseCase(get()) }
    factory { ArchiveAccountUseCase(get()) }
    factory { CreateTransactionUseCase(get()) }
    factory { EditTransactionUseCase(get()) }
    factory { EditTransferUseCase(get()) }
    factory { DeleteTransactionUseCase(get()) }
    factory { CreateTransferUseCase(get()) }
    factory { DeleteTransferUseCase(get()) }
}
