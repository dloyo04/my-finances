package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

class UnarchiveCategoryUseCaseTest {

    private val archivedAt = Instant.fromEpochMilliseconds(1_700_000_000_000)

    @Test
    fun `restoring an archived category clears its archived stamp`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(
                Category(
                    id = "user-snacks",
                    name = "Meriendas",
                    kind = CategoryKind.EXPENSE,
                    archivedAt = archivedAt,
                ),
            ),
        )
        val useCase = UnarchiveCategoryUseCase(repository)

        val result = useCase("user-snacks")

        assertEquals(UnarchiveCategoryUseCase.Result.Restored, result)
        assertNull(repository.getById("user-snacks")?.archivedAt)
    }

    @Test
    fun `restoring a nonexistent category returns CategoryNotFound`() = runTest {
        val useCase = UnarchiveCategoryUseCase(FakeCategoryRepository())

        assertEquals(UnarchiveCategoryUseCase.Result.CategoryNotFound, useCase("missing"))
    }

    /**
     * Restoring a child while its parent stays archived would put an active
     * category under a parent the active tree never renders — the row would
     * simply vanish from both tabs. Rejecting it names the fix for the user
     * rather than dropping the category into a place nothing draws.
     */
    @Test
    fun `restoring a category whose parent is still archived is rejected`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(
                Category(
                    id = "user-food",
                    name = "Comida",
                    kind = CategoryKind.EXPENSE,
                    archivedAt = archivedAt,
                ),
                Category(
                    id = "user-snacks",
                    name = "Meriendas",
                    parentId = "user-food",
                    kind = CategoryKind.EXPENSE,
                    archivedAt = archivedAt,
                ),
            ),
        )
        val useCase = UnarchiveCategoryUseCase(repository)

        val result = useCase("user-snacks")

        assertEquals(UnarchiveCategoryUseCase.Result.ParentStillArchived, result)
        assertNotNull(repository.getById("user-snacks")?.archivedAt)
    }

    /**
     * The name check is why restoring is not simply the inverse of archiving:
     * while the category sat archived, nothing stopped the user creating a new
     * one with the same name beside it. Restoring blind would seat two active
     * siblings sharing a name, which every other path in this module refuses.
     */
    @Test
    fun `restoring a category whose name was taken while it was archived is rejected`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(
                Category(
                    id = "user-snacks",
                    name = "Meriendas",
                    kind = CategoryKind.EXPENSE,
                    archivedAt = archivedAt,
                ),
                Category(id = "user-snacks-2", name = "Meriendas", kind = CategoryKind.EXPENSE),
            ),
        )
        val useCase = UnarchiveCategoryUseCase(repository)

        val result = useCase("user-snacks")

        assertEquals(UnarchiveCategoryUseCase.Result.DuplicateSiblingName, result)
        assertNotNull(repository.getById("user-snacks")?.archivedAt)
    }

    @Test
    fun `restoring a category that is already active leaves it active`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(Category(id = "user-snacks", name = "Meriendas", kind = CategoryKind.EXPENSE)),
        )
        val useCase = UnarchiveCategoryUseCase(repository)

        assertEquals(UnarchiveCategoryUseCase.Result.Restored, useCase("user-snacks"))
        assertNull(repository.getById("user-snacks")?.archivedAt)
    }
}
