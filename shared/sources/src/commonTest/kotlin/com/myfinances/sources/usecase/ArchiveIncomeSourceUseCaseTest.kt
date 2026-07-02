package com.myfinances.sources.usecase

import com.myfinances.sources.domain.IncomeSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ArchiveIncomeSourceUseCaseTest {

    @Test
    fun `archiving an income source soft-deletes it`() = runTest {
        val repository = FakeIncomeSourceRepository(
            listOf(IncomeSource(id = "src-1", name = "Freelance Client A")),
        )
        val useCase = ArchiveIncomeSourceUseCase(repository)

        val result = useCase("src-1")

        assertEquals(ArchiveIncomeSourceUseCase.Result.Archived, result)
        assertNotNull(repository.getById("src-1")?.archivedAt)
    }

    @Test
    fun `archiving a nonexistent income source returns IncomeSourceNotFound`() = runTest {
        val repository = FakeIncomeSourceRepository()
        val useCase = ArchiveIncomeSourceUseCase(repository)

        val result = useCase("missing")

        assertEquals(ArchiveIncomeSourceUseCase.Result.IncomeSourceNotFound, result)
    }
}
