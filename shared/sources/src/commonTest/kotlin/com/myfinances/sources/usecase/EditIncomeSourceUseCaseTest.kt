package com.myfinances.sources.usecase

import com.myfinances.sources.domain.IncomeSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditIncomeSourceUseCaseTest {

    @Test
    fun `renaming an income source persists the new name`() = runTest {
        val repository = FakeIncomeSourceRepository(
            listOf(IncomeSource(id = "src-1", name = "Freelance Client A")),
        )
        val useCase = EditIncomeSourceUseCase(repository)

        val result = useCase(incomeSourceId = "src-1", name = "Freelance Client B", isSeparateContext = false)

        assertEquals(EditIncomeSourceUseCase.Result.Updated, result)
        assertEquals("Freelance Client B", repository.getById("src-1")?.name)
    }

    @Test
    fun `toggling isSeparateContext persists the new value`() = runTest {
        val repository = FakeIncomeSourceRepository(
            listOf(IncomeSource(id = "src-1", name = "Side Business", isSeparateContext = false)),
        )
        val useCase = EditIncomeSourceUseCase(repository)

        val result = useCase(incomeSourceId = "src-1", name = "Side Business", isSeparateContext = true)

        assertEquals(EditIncomeSourceUseCase.Result.Updated, result)
        assertTrue(repository.getById("src-1")!!.isSeparateContext)
    }

    @Test
    fun `restyling updates icon and color`() = runTest {
        val repository = FakeIncomeSourceRepository(
            listOf(IncomeSource(id = "src-1", name = "Freelance Client A")),
        )
        val useCase = EditIncomeSourceUseCase(repository)

        useCase(incomeSourceId = "src-1", name = "Freelance Client A", isSeparateContext = false, icon = "briefcase", color = "#00FF00")

        val updated = repository.getById("src-1")!!
        assertEquals("briefcase", updated.icon)
        assertEquals("#00FF00", updated.color)
    }

    @Test
    fun `editing an income source that does not exist is reported as not found`() = runTest {
        val repository = FakeIncomeSourceRepository()
        val useCase = EditIncomeSourceUseCase(repository)

        val result = useCase(incomeSourceId = "missing", name = "X", isSeparateContext = false)

        assertEquals(EditIncomeSourceUseCase.Result.IncomeSourceNotFound, result)
    }

    @Test
    fun `renaming to a blank name is rejected and does not change the source`() = runTest {
        val repository = FakeIncomeSourceRepository(
            listOf(IncomeSource(id = "src-1", name = "Freelance Client A")),
        )
        val useCase = EditIncomeSourceUseCase(repository)

        val result = useCase(incomeSourceId = "src-1", name = "  ", isSeparateContext = false)

        assertEquals(EditIncomeSourceUseCase.Result.BlankName, result)
        assertEquals("Freelance Client A", repository.getById("src-1")?.name)
    }
}
