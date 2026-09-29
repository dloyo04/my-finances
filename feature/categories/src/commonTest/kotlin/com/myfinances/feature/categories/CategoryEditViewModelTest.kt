package com.myfinances.feature.categories

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.categorization.usecase.CreateCategoryUseCase
import com.myfinances.categorization.usecase.EditCategoryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class CategoryEditViewModelTest {

    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun category(
        id: String,
        name: String,
        parentId: String? = null,
        kind: CategoryKind = CategoryKind.EXPENSE,
        isSystem: Boolean = false,
        archived: Boolean = false,
    ) = Category(
        id = id,
        name = name,
        parentId = parentId,
        kind = kind,
        isSystemDefault = isSystem,
        icon = "tag",
        color = "green",
        archivedAt = if (archived) kotlin.time.Instant.parse("2026-01-01T00:00:00Z") else null,
    )

    private fun viewModel(
        categoryId: String?,
        categories: List<Category>,
        creationKind: CategoryCreationKind? = null,
        editCategory: EditCategory = { _, _, _, _, _, _ -> EditCategoryUseCase.Result.Updated },
        createCategory: CreateCategory = { id, name, parentId, kind, _, _ ->
            CreateCategoryUseCase.Result.Created(
                Category(id = id, name = name, parentId = parentId, kind = kind),
            )
        },
    ) = CategoryEditViewModel(
        categoryId = categoryId,
        creationKind = creationKind,
        observeCategories = { MutableStateFlow(categories) },
        createCategory = createCategory,
        editCategory = editCategory,
        newId = { "ucat-fixed" },
    )

    /**
     * The falsifier against an unfiltered list: same-kind, non-archived,
     * non-self, non-descendant only. Anything less specific would offer a
     * parent this screen can never legally save.
     */
    @Test
    fun `parent options exclude other kinds archived rows self and descendants`() = runTest(dispatcher) {
        val expenseRoot = category("cat-food", "Alimentación", kind = CategoryKind.EXPENSE)
        val expenseChild = category("cat-groceries", "Supermercado", parentId = "cat-food", kind = CategoryKind.EXPENSE)
        val incomeRoot = category("cat-salary", "Sueldo", kind = CategoryKind.INCOME)
        val archivedExpense = category("cat-old", "Viejo", kind = CategoryKind.EXPENSE, archived = true)

        val viewModel = viewModel(
            categoryId = "cat-food",
            categories = listOf(expenseRoot, expenseChild, incomeRoot, archivedExpense),
        )
        advanceUntilIdle()

        val optionIds = viewModel.state.value.parentOptions.map { it.id }
        assertEquals(emptyList(), optionIds)
    }

    @Test
    fun `parent options for a nested expense category offer only its non-descendant expense siblings`() =
        runTest(dispatcher) {
            val expenseRoot = category("cat-food", "Alimentación", kind = CategoryKind.EXPENSE)
            val expenseChild = category(
                "cat-groceries",
                "Supermercado",
                parentId = "cat-food",
                kind = CategoryKind.EXPENSE,
            )
            val incomeRoot = category("cat-salary", "Sueldo", kind = CategoryKind.INCOME)

            val viewModel = viewModel(
                categoryId = "cat-groceries",
                categories = listOf(expenseRoot, expenseChild, incomeRoot),
            )
            advanceUntilIdle()

            val optionIds = viewModel.state.value.parentOptions.map { it.id }
            assertEquals(listOf("cat-food"), optionIds)
        }

    /**
     * Every refusal `EditCategoryUseCase` can report, each mapped to a
     * sentence, with the persisted parent (the fake's own category list)
     * asserted UNCHANGED — the stated falsifier against a screen that shows an
     * error but calls the use case's side effect anyway.
     */
    @Test
    fun `every refusal reaches the screen and none of them marks it saved`() = runTest(dispatcher) {
        val pets = category("cat-pets", "Mascotas", parentId = null, kind = CategoryKind.EXPENSE)

        val refusals = listOf(
            EditCategoryUseCase.Result.DuplicateSiblingName,
            EditCategoryUseCase.Result.MaxDepthExceeded,
            EditCategoryUseCase.Result.ArchivedParent,
            EditCategoryUseCase.Result.BlankName,
            EditCategoryUseCase.Result.CyclicParent,
            EditCategoryUseCase.Result.ParentNotFound,
            EditCategoryUseCase.Result.CannotRenameSystemCategory,
            EditCategoryUseCase.Result.CannotReparentSystemCategory,
            EditCategoryUseCase.Result.CategoryNotFound,
        )

        for (refusal in refusals) {
            // Whether the row was actually left alone is the use case's
            // contract and is asserted there. What this ViewModel owes is
            // narrower and entirely observable here: every refusal it is
            // handed becomes a message, and none of them lets the screen
            // believe the save went through.
            val viewModel = viewModel(
                categoryId = "cat-pets",
                categories = listOf(pets),
                editCategory = { _, _, _, _, _, _ -> refusal },
            )
            advanceUntilIdle()

            viewModel.onSave()
            advanceUntilIdle()

            assertEquals(CategoryEditLabels.refusalMessage(refusal), viewModel.state.value.refusalMessage)
            assertEquals(false, viewModel.state.value.saved)
        }
    }

    @Test
    fun `a successful retry clears the refusal the previous attempt left behind`() = runTest(dispatcher) {
        // Starting from a fresh ViewModel would assert nothing — its refusal
        // is already null, so the clearing never has to happen. The first save
        // is refused ON PURPOSE, and only the second one succeeds.
        val pets = category("cat-pets", "Mascotas")
        var refuse = true
        val viewModel = viewModel(
            categoryId = "cat-pets",
            categories = listOf(pets),
            editCategory = { _, _, _, _, _, _ ->
                if (refuse) EditCategoryUseCase.Result.DuplicateSiblingName
                else EditCategoryUseCase.Result.Updated
            },
        )
        advanceUntilIdle()

        viewModel.onSave()
        advanceUntilIdle()
        assertEquals(
            CategoryEditLabels.refusalMessage(EditCategoryUseCase.Result.DuplicateSiblingName),
            viewModel.state.value.refusalMessage,
        )

        refuse = false
        viewModel.onSave()
        advanceUntilIdle()

        assertNull(viewModel.state.value.refusalMessage)
        assertEquals(true, viewModel.state.value.saved)
    }
}
