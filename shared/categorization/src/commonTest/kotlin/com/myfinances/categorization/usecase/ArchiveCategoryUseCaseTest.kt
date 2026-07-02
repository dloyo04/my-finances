package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ArchiveCategoryUseCaseTest {

    @Test
    fun `archiving a category soft-deletes it`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE)),
        )
        val useCase = ArchiveCategoryUseCase(repository)

        useCase("cat-food")

        assertNotNull(repository.getById("cat-food")?.archivedAt)
    }

    @Test
    fun `archiving a parent does not touch its children`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(
                Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE),
                Category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food", kind = CategoryKind.EXPENSE),
            ),
        )
        val useCase = ArchiveCategoryUseCase(repository)

        useCase("cat-food")

        val child = repository.getById("cat-food-groceries")
        assertNull(child?.archivedAt)
        assertNotNull(child?.parentId)
    }
}
