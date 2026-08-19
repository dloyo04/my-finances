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

    @Test
    fun `editing a category persists its icon and color`() = runTest {
        val (useCase, repository) = useCase(
            listOf(Category(id = "user-food", name = "Comida", kind = CategoryKind.EXPENSE)),
        )

        val result = useCase(
            categoryId = "user-food",
            name = "Comida",
            parentId = null,
            icon = "fork-knife",
            color = "orange",
        )

        assertEquals(EditCategoryUseCase.Result.Updated, result)
        val saved = repository.getById("user-food")
        assertEquals("fork-knife", saved?.icon)
        assertEquals("orange", saved?.color)
    }

    /**
     * Icon and color are the ONLY fields a system category exposes, so this is
     * the whole of what its edit screen can do. Asserted separately from the
     * ordinary restyle above because the system path takes a different branch,
     * and a test that only covered a user category would leave the system one
     * free to reject everything.
     */
    @Test
    fun `restyling a system category is allowed`() = runTest {
        val (useCase, repository) = useCase(
            listOf(
                Category(
                    id = "cat-food",
                    name = "Alimentación",
                    kind = CategoryKind.EXPENSE,
                    isSystemDefault = true,
                ),
            ),
        )

        val result = useCase(
            categoryId = "cat-food",
            name = "Alimentación",
            parentId = null,
            icon = "fork-knife",
            color = "green",
        )

        assertEquals(EditCategoryUseCase.Result.Updated, result)
        assertEquals("fork-knife", repository.getById("cat-food")?.icon)
    }

    @Test
    fun `renaming a system category is rejected`() = runTest {
        val (useCase, repository) = useCase(
            listOf(
                Category(
                    id = "cat-food",
                    name = "Alimentación",
                    kind = CategoryKind.EXPENSE,
                    isSystemDefault = true,
                ),
            ),
        )

        val result = useCase(categoryId = "cat-food", name = "Comida", parentId = null)

        assertEquals(EditCategoryUseCase.Result.CannotRenameSystemCategory, result)
        assertEquals("Alimentación", repository.getById("cat-food")?.name)
    }

    @Test
    fun `reparenting a system category is rejected`() = runTest {
        val (useCase, repository) = useCase(
            listOf(
                Category(id = "user-home", name = "Casa", kind = CategoryKind.EXPENSE),
                Category(
                    id = "cat-food",
                    name = "Alimentación",
                    kind = CategoryKind.EXPENSE,
                    isSystemDefault = true,
                ),
            ),
        )

        val result = useCase(categoryId = "cat-food", name = "Alimentación", parentId = "user-home")

        assertEquals(EditCategoryUseCase.Result.CannotReparentSystemCategory, result)
        assertEquals(null, repository.getById("cat-food")?.parentId)
    }

    /**
     * The screen submits every field on save, including the ones it drew as
     * locked, so the rule has to be "the name CHANGED", not "a name was sent".
     * Reading it the second way would make a system category impossible to
     * restyle at all — the exact bug this pins.
     */
    @Test
    fun `resubmitting a system category unchanged name is not treated as a rename`() = runTest {
        val (useCase, repository) = useCase(
            listOf(
                Category(
                    id = "cat-food",
                    name = "Alimentación",
                    parentId = null,
                    kind = CategoryKind.EXPENSE,
                    isSystemDefault = true,
                    icon = "bowl-food",
                ),
            ),
        )

        val result = useCase(
            categoryId = "cat-food",
            name = "Alimentación",
            parentId = null,
            icon = "fork-knife",
        )

        assertEquals(EditCategoryUseCase.Result.Updated, result)
        assertEquals("fork-knife", repository.getById("cat-food")?.icon)
    }

    /**
     * Omitting icon and color must not wipe them. Every caller that renames or
     * reparents leaves them out, and a null-means-clear reading would silently
     * strip a category's appearance on an unrelated edit.
     */
    @Test
    fun `editing without naming an icon or color leaves the existing ones in place`() = runTest {
        val (useCase, repository) = useCase(
            listOf(
                Category(
                    id = "user-food",
                    name = "Comida",
                    kind = CategoryKind.EXPENSE,
                    icon = "fork-knife",
                    color = "orange",
                ),
            ),
        )

        useCase(categoryId = "user-food", name = "Comidas", parentId = null)

        val saved = repository.getById("user-food")
        assertEquals("fork-knife", saved?.icon)
        assertEquals("orange", saved?.color)
    }
}
