package com.myfinances.exchange.usecase

import com.myfinances.exchange.domain.ExchangeRateSource
import com.myfinances.exchange.repository.ExchangeRateSourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * In-memory fake of [ExchangeRateSourceRepository] for use-case unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeExchangeRateSourceRepository(
    initialSources: List<ExchangeRateSource> = emptyList(),
) : ExchangeRateSourceRepository {

    private val sources = linkedMapOf<String, ExchangeRateSource>().apply {
        initialSources.forEach { put(it.id, it) }
    }

    override suspend fun create(source: ExchangeRateSource) {
        sources[source.id] = source
    }

    override suspend fun createAll(sources: List<ExchangeRateSource>) {
        sources.forEach { this.sources[it.id] = it }
    }

    override suspend fun update(source: ExchangeRateSource) {
        sources[source.id] = source
    }

    override suspend fun archive(id: String) {
        val existing = sources[id] ?: return
        sources[id] = existing.copy(archivedAt = Clock.System.todayIn(TimeZone.currentSystemDefault()))
    }

    override suspend fun getById(id: String): ExchangeRateSource? = sources[id]

    override fun getActive(): Flow<List<ExchangeRateSource>> =
        flowOf(sources.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<ExchangeRateSource>> = flowOf(sources.values.toList())
}
