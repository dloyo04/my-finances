package com.myfinances.exchange.domain

import com.myfinances.exchange.repository.ExchangeRateSourceRepository
import kotlinx.coroutines.flow.first

/**
 * Populates a fresh install with [DefaultExchangeRateSources.all].
 *
 * Idempotent: if any source already exists, seeding is skipped entirely so re-running it
 * (e.g. on every app start) never duplicates the default set. The whole set is written
 * through [ExchangeRateSourceRepository.createAll] in a single atomic insert, so a process
 * death mid-seed can never leave a partial set that the emptiness check would then treat
 * as "already seeded".
 */
class ExchangeRateSourceSeeder(
    private val exchangeRateSourceRepository: ExchangeRateSourceRepository,
) {
    suspend fun seedIfEmpty() {
        val existing = exchangeRateSourceRepository.getAll().first()
        if (existing.isNotEmpty()) return

        exchangeRateSourceRepository.createAll(DefaultExchangeRateSources.all())
    }
}
