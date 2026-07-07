package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ArchiveCategoryUseCaseTest {

    @Test
    fun `archiving a category soft-deletes it`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(
                Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE),
                Category(id = "cat-other", name = "Other", kind = CategoryKind.EXPENSE),
            ),
        )
        val useCase = ArchiveCategoryUseCase(repository)

        val result = useCase("cat-food")

        assertEquals(ArchiveCategoryUseCase.Result.Archived, result)
        assertNotNull(repository.getById("cat-food")?.archivedAt)
    }

    @Test
    fun `archiving a nonexistent category returns CategoryNotFound`() = runTest {
        val repository = FakeCategoryRepository()
        val useCase = ArchiveCategoryUseCase(repository)

        val result = useCase("missing")

        assertEquals(ArchiveCategoryUseCase.Result.CategoryNotFound, result)
    }

    @Test
    fun `archiving a parent does not touch its children`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(
                Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE),
                Category(id = "cat-other", name = "Other", kind = CategoryKind.EXPENSE),
                Category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food", kind = CategoryKind.EXPENSE),
            ),
        )
        val useCase = ArchiveCategoryUseCase(repository)

        useCase("cat-food")

        val child = repository.getById("cat-food-groceries")
        assertNull(child?.archivedAt)
        assertNotNull(child?.parentId)
    }

    @Test
    fun `archiving the last active category of a kind is rejected`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE)),
        )
        val useCase = ArchiveCategoryUseCase(repository)

        val result = useCase("cat-food")

        assertEquals(ArchiveCategoryUseCase.Result.CannotArchiveLastActiveCategoryOfKind, result)
    }
}
