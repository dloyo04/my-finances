package com.myfinances.onboarding.usecase

import com.myfinances.sources.domain.IncomeSource
import com.myfinances.sources.repository.IncomeSourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.Clock

/**
 * In-memory fake of [IncomeSourceRepository] for [SetupUseCase] tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeIncomeSourceRepository(
    initialSources: List<IncomeSource> = emptyList(),
    private val throwOnCreate: Throwable? = null,
) : IncomeSourceRepository {

    private val sources = linkedMapOf<String, IncomeSource>().apply {
        initialSources.forEach { put(it.id, it) }
    }

    var createCallCount: Int = 0
        private set

    override suspend fun create(source: IncomeSource) {
        throwOnCreate?.let { throw it }
        createCallCount++
        sources[source.id] = source
    }

    override suspend fun update(source: IncomeSource) {
        sources[source.id] = source
    }

    override suspend fun archive(id: String) {
        val existing = sources[id] ?: return
        sources[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override suspend fun getById(id: String): IncomeSource? = sources[id]

    override fun getActive(): Flow<List<IncomeSource>> =
        flowOf(sources.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<IncomeSource>> = flowOf(sources.values.toList())
}
