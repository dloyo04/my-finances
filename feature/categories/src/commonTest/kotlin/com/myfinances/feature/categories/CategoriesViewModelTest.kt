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

    /** The third level the domain allows: Alimentación › Supermercado › Frutas. */
    private val fruit = category("cat-fruit", "Frutas", parentId = "cat-groceries", sortOrder = 1)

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
            groups.first().descendants.map { it.id },
        )
    }

    /**
     * `CategoryTreeService` allows three levels, so all three have to reach the
     * screen. Asserted with the DEPTHS as well as the order, because a flat
     * list in the right order and a flat list that forgot which level each row
     * sits on look identical from the ids alone — and the second one draws a
     * grandchild beside its own parent.
     */
    @Test
    fun `a grandchild reaches the screen under its own parent`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(fruit, restaurants, food, groceries))

        advanceUntilIdle()

        val group = viewModel.state.value.groups.single()
        assertEquals(0, group.root.depth)
        assertEquals(
            listOf("cat-groceries" to 1, "cat-fruit" to 2, "cat-restaurants" to 1),
            group.descendants.map { it.id to it.depth },
        )
    }

    /**
     * The archived tab is flat, so the breadcrumb is the only thing saying
     * where a row came from. One parent name is not enough at three levels:
     * "Supermercado › subcategoría" would read the same for a grandchild of
     * Alimentación as for a child of a different root that also owns a
     * Supermercado.
     */
    @Test
    fun `an archived grandchild names its whole ancestry`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(food, groceries, fruit.copy(archivedAt = archivedAt)))

        advanceUntilIdle()

        viewModel.onTabSelect(CategoriesTab.Archived)

        assertEquals(
            listOf("Alimentación › Supermercado" + CategoriesLabels.BREADCRUMB_CHILD_SUFFIX),
            viewModel.state.value.groups.map { it.root.breadcrumb },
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

        assertEquals(emptyList(), viewModel.state.value.groups.first().descendants)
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

    /**
     * The whole add sheet as ONE chain, because the transitions only mean
     * anything together. Asserting "the callback fired" in one test and "this
     * pre-built state renders the kind step" in another leaves the seam
     * between them — the part that can actually break — covered by neither.
     */
    @Test
    fun `the add sheet walks from the first choice to the kind step and back`() = runTest(dispatcher) {
        val viewModel = viewModel(categories = emptyList())
        advanceUntilIdle()

        viewModel.onAddClick()
        assertEquals(CategoriesDialog.AddChoice, viewModel.state.value.dialog)

        viewModel.onAddRootChosen()
        assertEquals(CategoriesDialog.AddRootKind, viewModel.state.value.dialog)

        viewModel.onBackToAddChoice()
        assertEquals(CategoriesDialog.AddChoice, viewModel.state.value.dialog)
    }

    /**
     * Picking a kind is the sheet's last question, so nothing is left holding
     * it open. Dismissing from the kind step has to land in the same place —
     * never on a stranded first step reappearing underneath.
     */
    @Test
    fun `the sheet closes once a kind is picked and closes on dismiss too`() = runTest(dispatcher) {
        val viewModel = viewModel(categories = emptyList())
        advanceUntilIdle()

        viewModel.onAddClick()
        viewModel.onAddRootChosen()
        viewModel.onRootKindChosen()
        assertNull(viewModel.state.value.dialog)

        viewModel.onAddClick()
        viewModel.onAddRootChosen()
        viewModel.onDismissDialog()
        assertNull(viewModel.state.value.dialog)
    }
}
