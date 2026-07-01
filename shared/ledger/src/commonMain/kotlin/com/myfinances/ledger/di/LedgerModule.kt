package com.myfinances.ledger.di

import com.myfinances.ledger.db.AppDatabase
import com.myfinances.ledger.db.RoomAccountRepository
import com.myfinances.ledger.db.RoomLedgerEntryRepository
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import org.koin.dsl.module

/**
 * Koin module for the ledger capability.
 *
 * Wires the Room-backed repository adapters against the [AppDatabase] singleton, which
 * is provided by the platform-specific factory (see androidMain `ledgerAndroidModule`).
 */
val ledgerModule = module {
    single<AccountRepository> { RoomAccountRepository(get<AppDatabase>().accountDao()) }
    single<LedgerEntryRepository> {
        val database = get<AppDatabase>()
        RoomLedgerEntryRepository(
            ledgerEntryDao = database.ledgerEntryDao(),
            postingDao = database.postingDao(),
            ledgerWriteDao = database.ledgerWriteDao(),
        )
    }
}
