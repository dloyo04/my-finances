package com.myfinances.feature.categories

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {

    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val archivedAt = Instant.parse("2026-01-01T00:00:00Z")

    private fun category(
        id: String,
        name: String,
        parentId: String? = null,
        sortOrder: Int = 0,
        isSystem: Boolean = false,
        archived: Boolean = false,
    ) = Category(
        id = id,
        name = name,
        parentId = parentId,
        kind = CategoryKind.EXPENSE,
        isSystemDefault = isSystem,
        sortOrder = sortOrder,
        icon = "tag",
        color = "green",
        archivedAt = if (archived) archivedAt else null,
    )

    private val food = category("cat-food", "Alimentación", sortOrder = 1, isSystem = true)
    private val groceries = category("cat-groceries", "Supermercado", parentId = "cat-food", sortOrder = 1)
    private val restaurants = category("cat-restaurants", "Restaurantes", parentId = "cat-food", sortOrder = 2)
    private val pets = category("cat-pets", "Mascotas", sortOrder = 2)

    private fun viewModel(
        categories: List<Category>,
        onArchive: (String) -> Unit = {},
        onUnarchive: (String) -> Unit = {},
    ) = CategoriesViewModel(
        observeCategories = { MutableStateFlow(categories) },
        archiveCategory = { id -> onArchive(id) },
        unarchiveCategory = { id -> onUnarchive(id) },
    )

    @Test
    fun `children hang off their own root in sort order`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(restaurants, food, groceries, pets))

        advanceUntilIdle()

        val groups = viewModel.state.value.groups
        assertEquals(listOf("cat-food", "cat-pets"), groups.map { it.root.id })
        assertEquals(
            listOf("cat-groceries", "cat-restaurants"),
            groups.first().children.map { it.id },
        )
    }

    /**
     * Asserted on the emitted list rather than on a supplied order: the input is
     * deliberately scrambled, so a state holder that simply forwarded whatever
     * order the repository handed it would fail here and pass on sorted input.
     */
    @Test
    fun `an archived category leaves the active tree`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(food, groceries.copy(archivedAt = archivedAt)))

        advanceUntilIdle()

        assertEquals(emptyList(), viewModel.state.value.groups.first().children)
    }

    /**
     * The archived tab spells out a place instead of drawing one. Both cases are
     * checked because a breadcrumb that only handled the nested case would leave
     * an archived ROOT with a blank line where its place should be.
     */
    @Test
    fun `the archived tab names each row's place`() = runTest(dispatcher) {
        val viewModel = viewModel(
            listOf(
                food,
                groceries.copy(archivedAt = archivedAt),
                pets.copy(archivedAt = archivedAt),
            ),
        )
        advanceUntilIdle()

        viewModel.onTabSelect(CategoriesTab.Archived)
        advanceUntilIdle()

        val breadcrumbs = viewModel.state.value.groups.associate { it.root.id to it.root.breadcrumb }
        assertEquals(
            "Alimentación" + CategoriesLabels.BREADCRUMB_CHILD_SUFFIX,
            breadcrumbs["cat-groceries"],
        )
        assertEquals(CategoriesLabels.BREADCRUMB_ROOT, breadcrumbs["cat-pets"])
    }

    @Test
    fun `a system category asks nothing and explains instead`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(food))
        advanceUntilIdle()

        viewModel.onArchiveClick("cat-food")

        val dialog = assertIs<CategoriesDialog.SystemBlocked>(viewModel.state.value.dialog)
        assertEquals("Alimentación", dialog.name)
    }

    @Test
    fun `a user category is asked about before it is archived`() = runTest(dispatcher) {
        var archived: String? = null
        val viewModel = viewModel(listOf(pets), onArchive = { archived = it })
        advanceUntilIdle()

        viewModel.onArchiveClick("cat-pets")

        val dialog = assertIs<CategoriesDialog.ConfirmArchive>(viewModel.state.value.dialog)
        assertEquals("cat-pets", dialog.categoryId)
        assertNull(archived)
    }

    /**
     * Restoring asks nothing. It puts a row back where it was and the user can
     * archive it again in one tap, so a confirmation would be a question with
     * only one sensible answer.
     */
    @Test
    fun `restoring from the archived tab asks nothing`() = runTest(dispatcher) {
        var restored: String? = null
        val viewModel = viewModel(
            listOf(pets.copy(archivedAt = archivedAt)),
            onUnarchive = { restored = it },
        )
        advanceUntilIdle()
        viewModel.onTabSelect(CategoriesTab.Archived)
        advanceUntilIdle()

        viewModel.onArchiveClick("cat-pets")
        advanceUntilIdle()

        assertEquals("cat-pets", restored)
        assertNull(viewModel.state.value.dialog)
    }

    @Test
    fun `confirming closes the question and archives`() = runTest(dispatcher) {
        var archived: String? = null
        val viewModel = viewModel(listOf(pets), onArchive = { archived = it })
        advanceUntilIdle()
        viewModel.onArchiveClick("cat-pets")

        viewModel.onConfirmArchive("cat-pets")
        advanceUntilIdle()

        assertEquals("cat-pets", archived)
        assertNull(viewModel.state.value.dialog)
    }

    @Test
    fun `an empty archive and an unseeded app report different reasons`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(food))
        advanceUntilIdle()
        assertNull(viewModel.state.value.emptyReason)

        viewModel.onTabSelect(CategoriesTab.Archived)
        advanceUntilIdle()
        assertEquals(CategoriesEmptyReason.NothingArchived, viewModel.state.value.emptyReason)

        val unseeded = viewModel(emptyList())
        advanceUntilIdle()
        assertEquals(CategoriesEmptyReason.NoCategoriesYet, unseeded.state.value.emptyReason)
    }

    /**
     * Collapsing is the user's own choice, so it has to survive the tree being
     * rebuilt around it — which happens on every tab switch and every write.
     */
    @Test
    fun `a closed group stays closed across a tab round trip`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(food, groceries))
        advanceUntilIdle()
        viewModel.onToggleGroup("cat-food")

        viewModel.onTabSelect(CategoriesTab.Archived)
        viewModel.onTabSelect(CategoriesTab.Active)
        advanceUntilIdle()

        assertTrue("cat-food" in viewModel.state.value.collapsedIds)
    }
}
