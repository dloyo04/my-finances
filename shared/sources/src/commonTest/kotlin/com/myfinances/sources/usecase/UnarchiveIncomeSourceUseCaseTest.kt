package com.myfinances.sources.usecase

import com.myfinances.sources.domain.IncomeSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class UnarchiveIncomeSourceUseCaseTest {

    @Test
    fun `unarchiving an income source clears its archived timestamp`() = runTest {
        val repository = FakeIncomeSourceRepository(
            listOf(
                IncomeSource(
                    id = "src-1",
                    name = "Freelance Client A",
                    archivedAt = Instant.parse("2026-01-01T00:00:00Z"),
                ),
            ),
        )
        val useCase = UnarchiveIncomeSourceUseCase(repository)

        val result = useCase("src-1")

        assertEquals(UnarchiveIncomeSourceUseCase.Result.Unarchived, result)
        assertNull(repository.getById("src-1")?.archivedAt)
    }

    @Test
    fun `unarchiving a nonexistent income source returns IncomeSourceNotFound`() = runTest {
        val repository = FakeIncomeSourceRepository()
        val useCase = UnarchiveIncomeSourceUseCase(repository)

        val result = useCase("missing")

        assertEquals(UnarchiveIncomeSourceUseCase.Result.IncomeSourceNotFound, result)
    }
}
