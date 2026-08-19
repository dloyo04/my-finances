package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ReorderCategoriesUseCaseTest {

    private fun siblings(vararg names: String, parentId: String? = null) =
        names.mapIndexed { index, name ->
            Category(
                id = name,
                name = name,
                parentId = parentId,
                kind = CategoryKind.EXPENSE,
                sortOrder = index,
            )
        }

    private suspend fun FakeCategoryRepository.orderUnder(parentId: String?) =
        getAll().first()
            .filter { it.parentId == parentId && it.archivedAt == null }
            .sortedBy { it.sortOrder }
            .map { it.id }

    @Test
    fun `reordering roots rewrites their sort order`() = runTest {
        val repository = FakeCategoryRepository(siblings("a", "b", "c"))
        val useCase = ReorderCategoriesUseCase(repository)

        val result = useCase(parentId = null, orderedIds = listOf("c", "a", "b"))

        assertEquals(ReorderCategoriesUseCase.Result.Reordered, result)
        assertEquals(listOf("c", "a", "b"), repository.orderUnder(null))
    }

    /**
     * Sort order is scoped to a parent, so reordering one branch must not
     * renumber another. Asserted by checking the untouched branch rather than
     * only the moved one — renumbering every category from a single counter
     * would still satisfy an assertion that only read the branch being sorted.
     */
    @Test
    fun `reordering one branch leaves its siblings elsewhere untouched`() = runTest {
        val repository = FakeCategoryRepository(
            siblings("root-a", "root-b") + siblings("x", "y", "z", parentId = "root-a"),
        )
        val useCase = ReorderCategoriesUseCase(repository)

        useCase(parentId = "root-a", orderedIds = listOf("z", "y", "x"))

        assertEquals(listOf("z", "y", "x"), repository.orderUnder("root-a"))
        assertEquals(listOf("root-a", "root-b"), repository.orderUnder(null))
    }

    /**
     * A partial list is refused rather than applied to the ids it does name.
     * Applying it would leave the categories left out holding stale positions
     * that collide with the new ones, and a collision resolves arbitrarily —
     * the list would reshuffle on its own the next time it was read.
     */
    @Test
    fun `an order that omits a sibling is rejected`() = runTest {
        val repository = FakeCategoryRepository(siblings("a", "b", "c"))
        val useCase = ReorderCategoriesUseCase(repository)

        val result = useCase(parentId = null, orderedIds = listOf("c", "a"))

        assertEquals(ReorderCategoriesUseCase.Result.IncompleteOrder, result)
        assertEquals(listOf("a", "b", "c"), repository.orderUnder(null))
    }

    @Test
    fun `an order naming a category from another parent is rejected`() = runTest {
        val repository = FakeCategoryRepository(
            siblings("a", "b") + siblings("x", parentId = "a"),
        )
        val useCase = ReorderCategoriesUseCase(repository)

        val result = useCase(parentId = null, orderedIds = listOf("a", "b", "x"))

        assertEquals(ReorderCategoriesUseCase.Result.IncompleteOrder, result)
        assertEquals(listOf("a", "b"), repository.orderUnder(null))
    }

    /**
     * Archived categories keep whatever position they had. They are drawn on a
     * flat list in their own tab, never in the ordered tree, so including them
     * would let a hidden row consume a position in the visible sequence.
     */
    @Test
    fun `archived siblings are neither required nor renumbered`() = runTest {
        val repository = FakeCategoryRepository(
            siblings("a", "b") + listOf(
                Category(
                    id = "gone",
                    name = "gone",
                    kind = CategoryKind.EXPENSE,
                    sortOrder = 99,
                    archivedAt = Instant.fromEpochMilliseconds(1_700_000_000_000),
                ),
            ),
        )
        val useCase = ReorderCategoriesUseCase(repository)

        val result = useCase(parentId = null, orderedIds = listOf("b", "a"))

        assertEquals(ReorderCategoriesUseCase.Result.Reordered, result)
        assertEquals(listOf("b", "a"), repository.orderUnder(null))
        assertEquals(99, repository.getById("gone")?.sortOrder)
    }

    /**
     * A repeated id passes a set comparison as long as every sibling is named
     * somewhere in the list, so it needs its own check. Applied as given it
     * would seat one category twice and leave the first position empty.
     */
    @Test
    fun `an order that names the same category twice is rejected`() = runTest {
        val repository = FakeCategoryRepository(siblings("a", "b", "c"))
        val useCase = ReorderCategoriesUseCase(repository)

        val result = useCase(parentId = null, orderedIds = listOf("a", "a", "b", "c"))

        assertEquals(ReorderCategoriesUseCase.Result.IncompleteOrder, result)
        assertEquals(listOf("a", "b", "c"), repository.orderUnder(null))
    }
}
