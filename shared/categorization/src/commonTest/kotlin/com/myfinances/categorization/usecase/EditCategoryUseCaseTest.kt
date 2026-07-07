package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.categorization.domain.CategoryTreeService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EditCategoryUseCaseTest {

    private fun useCase(existing: List<Category>): Pair<EditCategoryUseCase, FakeCategoryRepository> {
        val repository = FakeCategoryRepository(existing)
        return EditCategoryUseCase(repository, CategoryTreeService()) to repository
    }

    @Test
    fun `renaming a category in place persists the new name`() = runTest {
        val (useCase, repository) = useCase(
            listOf(Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE)),
        )

        val result = useCase(categoryId = "cat-food", name = "Food & Dining", parentId = null)

        assertEquals(EditCategoryUseCase.Result.Updated, result)
        assertEquals("Food & Dining", repository.getById("cat-food")?.name)
    }

    @Test
    fun `renaming to a name already used by a sibling is rejected`() = runTest {
        val (useCase, _) = useCase(
            listOf(
                Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE),
                Category(id = "cat-transport", name = "Transportation", kind = CategoryKind.EXPENSE),
            ),
        )

        val result = useCase(categoryId = "cat-transport", name = "Food", parentId = null)

        assertEquals(EditCategoryUseCase.Result.DuplicateSiblingName, result)
    }

    @Test
    fun `reparenting under its own descendant is rejected as a cycle`() = runTest {
        val (useCase, _) = useCase(
            listOf(
                Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE),
                Category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food", kind = CategoryKind.EXPENSE),
            ),
        )

        val result = useCase(categoryId = "cat-food", name = "Food", parentId = "cat-food-groceries")

        assertEquals(EditCategoryUseCase.Result.CyclicParent, result)
    }

    @Test
    fun `reparenting to a valid new parent updates the category`() = runTest {
        val (useCase, repository) = useCase(
            listOf(
                Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE),
                Category(id = "cat-transport", name = "Transportation", kind = CategoryKind.EXPENSE),
                Category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food", kind = CategoryKind.EXPENSE),
            ),
        )

        val result = useCase(categoryId = "cat-food-groceries", name = "Groceries", parentId = "cat-transport")

        assertEquals(EditCategoryUseCase.Result.Updated, result)
        assertEquals("cat-transport", repository.getById("cat-food-groceries")?.parentId)
    }

    @Test
    fun `editing a category that does not exist is reported as not found`() = runTest {
        val (useCase, _) = useCase(emptyList())

        val result = useCase(categoryId = "missing", name = "X", parentId = null)

        assertEquals(EditCategoryUseCase.Result.CategoryNotFound, result)
    }

    @Test
    fun `renaming to a blank name is rejected and does not change the category`() = runTest {
        val (useCase, repository) = useCase(
            listOf(Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE)),
        )

        val result = useCase(categoryId = "cat-food", name = "  ", parentId = null)

        assertEquals(EditCategoryUseCase.Result.BlankName, result)
        assertEquals("Food", repository.getById("cat-food")?.name)
    }

    @Test
    fun `renaming while reparenting into a colliding destination name is rejected`() = runTest {
        val (useCase, _) = useCase(
            listOf(
                Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE),
                Category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food", kind = CategoryKind.EXPENSE),
                Category(id = "cat-transport", name = "Transportation", kind = CategoryKind.EXPENSE),
                Category(id = "cat-transport-fuel", name = "Fuel", parentId = "cat-transport", kind = CategoryKind.EXPENSE),
            ),
        )

        // move "Fuel" under "Food" and rename it "Groceries" — collides with Food's child
        val result = useCase(categoryId = "cat-transport-fuel", name = "Groceries", parentId = "cat-food")

        assertEquals(EditCategoryUseCase.Result.DuplicateSiblingName, result)
    }

    @Test
    fun `editing category kind changes the kind`() = runTest {
        val (useCase, repository) = useCase(
            listOf(Category(id = "cat-food", name = "Food", kind = CategoryKind.EXPENSE)),
        )

        val result = useCase(
            categoryId = "cat-food",
            name = "Food",
            parentId = null,
            kind = CategoryKind.INCOME,
        )

        assertEquals(EditCategoryUseCase.Result.Updated, result)
        assertEquals(CategoryKind.INCOME, repository.getById("cat-food")?.kind)
    }
}
