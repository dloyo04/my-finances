package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.categorization.domain.CategoryTreeService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CreateCategoryUseCaseTest {

    private fun useCase(existing: List<Category> = emptyList()): Pair<CreateCategoryUseCase, FakeCategoryRepository> {
        val repository = FakeCategoryRepository(existing)
        return CreateCategoryUseCase(repository, CategoryTreeService()) to repository
    }

    @Test
    fun `creating a root category persists it`() = runTest {
        val (useCase, repository) = useCase()

        val result = useCase(id = "cat-food", name = "Food", parentId = null, kind = CategoryKind.EXPENSE)

        assertIs<CreateCategoryUseCase.Result.Created>(result)
        assertEquals("Food", repository.getAll().first().single().name)
    }

    @Test
    fun `creating a category with a duplicate sibling name is rejected`() = runTest {
        val (useCase, _) = useCase(listOf(Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE)))

        val result = useCase(id = "cat-food-2", name = "Food", parentId = null, kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.DuplicateSiblingName, result)
    }

    @Test
    fun `creating a category beyond max depth is rejected`() = runTest {
        val existing = listOf(
            Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE),
            Category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food", kind = CategoryKind.EXPENSE),
            Category(id = "cat-food-groceries-organic", name = "Organic", parentId = "cat-food-groceries", kind = CategoryKind.EXPENSE),
        )
        val (useCase, _) = useCase(existing)

        val result = useCase(id = "cat-too-deep", name = "Too Deep", parentId = "cat-food-groceries-organic", kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.MaxDepthExceeded, result)
    }

    @Test
    fun `creating a category under a nonexistent parent is rejected`() = runTest {
        val (useCase, _) = useCase()

        val result = useCase(id = "cat-x", name = "X", parentId = "missing", kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.ParentNotFound, result)
    }

    @Test
    fun `creating a blank name returns BlankName without throwing`() = runTest {
        val (useCase, repository) = useCase()

        val result = useCase(id = "cat-x", name = "   ", parentId = null, kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.BlankName, result)
        assertTrue(repository.getAll().first().isEmpty())
    }

    @Test
    fun `creating under an archived parent is rejected`() = runTest {
        val (useCase, _) = useCase(
            listOf(
                Category(
                    id = "cat-food",
                    name = "Food",
                    kind = CategoryKind.EXPENSE,
                    archivedAt = kotlinx.datetime.Instant.DISTANT_PAST,
                ),
            ),
        )

        val result = useCase(id = "cat-food-x", name = "Groceries", parentId = "cat-food", kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.ArchivedParent, result)
    }
}
