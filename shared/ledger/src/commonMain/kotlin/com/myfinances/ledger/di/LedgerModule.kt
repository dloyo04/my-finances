package com.myfinances.ledger.di

import com.myfinances.ledger.repository.LedgerRepository
import com.myfinances.ledger.repository.StubLedgerRepository
import org.koin.dsl.module

/**
 * Koin module for the ledger capability.
 *
 * In PR-0 this wires a [StubLedgerRepository] so the DI graph can be validated
 * before the real Room entities are implemented in PR-2 (T-024..T-026).
 *
 * The AppDatabase singleton is provided by the platform-specific factory
 * (see androidMain AppDatabaseFactory) and injected by the Android-level module.
 */
val ledgerModule = module {
    single<LedgerRepository> { StubLedgerRepository() }
}
