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

        val result = useCase(id = "food", name = "Food", parentId = null, kind = CategoryKind.EXPENSE)

        assertIs<CreateCategoryUseCase.Result.Created>(result)
        assertEquals("Food", repository.getAll().first().single().name)
    }

    @Test
    fun `creating a category with a duplicate sibling name is rejected`() = runTest {
        val (useCase, _) = useCase(listOf(Category(id = "food", name = "Food", kind = CategoryKind.EXPENSE)))

        val result = useCase(id = "food-2", name = "Food", parentId = null, kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.DuplicateSiblingName, result)
    }

    @Test
    fun `creating a category beyond max depth is rejected`() = runTest {
        val existing = listOf(
            Category(id = "food", name = "Food", kind = CategoryKind.EXPENSE),
            Category(id = "food-groceries", name = "Groceries", parentId = "food", kind = CategoryKind.EXPENSE),
            Category(id = "food-groceries-organic", name = "Organic", parentId = "food-groceries", kind = CategoryKind.EXPENSE),
        )
        val (useCase, _) = useCase(existing)

        val result = useCase(id = "too-deep", name = "Too Deep", parentId = "food-groceries-organic", kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.MaxDepthExceeded, result)
    }

    @Test
    fun `creating a category under a nonexistent parent is rejected`() = runTest {
        val (useCase, _) = useCase()

        val result = useCase(id = "x", name = "X", parentId = "missing", kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.ParentNotFound, result)
    }

    @Test
    fun `creating a blank name returns BlankName without throwing`() = runTest {
        val (useCase, repository) = useCase()

        val result = useCase(id = "x", name = "   ", parentId = null, kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.BlankName, result)
        assertTrue(repository.getAll().first().isEmpty())
    }

    @Test
    fun `creating under an archived parent is rejected`() = runTest {
        val (useCase, _) = useCase(
            listOf(
                Category(
                    id = "food",
                    name = "Food",
                    kind = CategoryKind.EXPENSE,
                    archivedAt = kotlin.time.Instant.DISTANT_PAST,
                ),
            ),
        )

        val result = useCase(id = "food-x", name = "Groceries", parentId = "food", kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.ArchivedParent, result)
    }

    @Test
    fun `creating with reserved prefix cat- is rejected`() = runTest {
        val (useCase, repository) = useCase()

        val result = useCase(id = "cat-food", name = "Food", parentId = null, kind = CategoryKind.EXPENSE)

        assertEquals(CreateCategoryUseCase.Result.ReservedIdPrefix, result)
        assertTrue(repository.getAll().first().isEmpty())
    }

    @Test
    fun `creating a category persists its icon and color`() = runTest {
        val repository = FakeCategoryRepository()
        val useCase = CreateCategoryUseCase(repository, CategoryTreeService())

        val result = useCase(
            id = "user-pets",
            name = "Mascotas",
            parentId = null,
            kind = CategoryKind.EXPENSE,
            icon = "paw-print",
            color = "teal",
        )

        assertTrue(result is CreateCategoryUseCase.Result.Created)
        val saved = repository.getById("user-pets")
        assertEquals("paw-print", saved?.icon)
        assertEquals("teal", saved?.color)
    }
}
