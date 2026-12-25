package com.nomoney.ledger.di

import com.nomoney.ledger.db.AppDatabase
import com.nomoney.ledger.db.RoomAccountRepository
import com.nomoney.ledger.db.RoomDebtRepository
import com.nomoney.ledger.db.RoomLedgerBackupWriter
import com.nomoney.ledger.db.RoomLedgerEntryRepository
import com.nomoney.ledger.db.RoomProfileRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.ReconciliationService
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LedgerBackupWriter
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.repository.ProfileRepository
import com.nomoney.ledger.usecase.ArchiveAccountUseCase
import com.nomoney.ledger.usecase.ConvertAccountCurrencyUseCase
import com.nomoney.ledger.usecase.CreateAccountUseCase
import com.nomoney.ledger.usecase.EditAccountUseCase
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.ledger.usecase.CreateTransferUseCase
import com.nomoney.ledger.usecase.DeleteTransactionUseCase
import com.nomoney.ledger.usecase.DeleteTransferUseCase
import com.nomoney.ledger.usecase.EditTransactionUseCase
import com.nomoney.ledger.usecase.EditTransferUseCase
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
    single<DebtRepository> {
        RoomDebtRepository(
            dao = get<AppDatabase>().ledgerWriteDao(),
            entries = get(),
        )
    }
    single<ProfileRepository> { RoomProfileRepository(get<AppDatabase>().profileDao()) }
    single { ActiveProfileConfig() }
    single { BalanceService() }
    single { ReconciliationService() }

    factory { CreateAccountUseCase(get()) }
    factory { EditAccountUseCase(get()) }
    factory { ArchiveAccountUseCase(get()) }
    factory { ConvertAccountCurrencyUseCase(get(), get(), get(), get(), get()) }
    factory { CreateTransactionUseCase(get()) }
    factory { EditTransactionUseCase(get()) }
    factory { EditTransferUseCase(get()) }
    factory { DeleteTransactionUseCase(get()) }
    factory { CreateTransferUseCase(get()) }
    factory { DeleteTransferUseCase(get()) }
}
