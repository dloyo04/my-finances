package com.myfinances.feature.sources

import com.myfinances.sources.domain.IncomeSource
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
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SourcesViewModelTest {

    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val archivedAt = Instant.parse("2026-01-01T00:00:00Z")

    private val freelance = IncomeSource(id = "src-freelance", name = "Freelance", sortOrder = 1)
    private val salary = IncomeSource(
        id = "src-salary",
        name = "Sueldo",
        sortOrder = 2,
        isSeparateContext = true,
    )

    private fun viewModel(
        sources: List<IncomeSource>,
        onArchive: (String) -> Unit = {},
        onUnarchive: (String) -> Unit = {},
    ) = SourcesViewModel(
        observeIncomeSources = { MutableStateFlow(sources) },
        archiveIncomeSource = { id -> onArchive(id) },
        unarchiveIncomeSource = { id -> onUnarchive(id) },
    )

    /**
     * The direct falsifier of reusing the categories tree's grouping: three
     * sources render as three siblings, with no concept of nesting anywhere
     * in the emitted rows.
     */
    @Test
    fun `active sources render as siblings with no nesting`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(freelance, salary))
        advanceUntilIdle()

        assertEquals(listOf("src-freelance", "src-salary"), viewModel.state.value.rows.map { it.id })
    }

    /** The sources arrive out of order, so a list that kept arrival order fails. */
    @Test
    fun `rows follow the saved sort order rather than arrival order`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(salary, freelance))
        advanceUntilIdle()

        assertEquals(listOf("src-freelance", "src-salary"), viewModel.state.value.rows.map { it.id })
    }

    @Test
    fun `the active tab hides an archived source`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(freelance, salary.copy(archivedAt = archivedAt)))
        advanceUntilIdle()

        assertEquals(listOf("src-freelance"), viewModel.state.value.rows.map { it.id })
    }

    @Test
    fun `an empty active list and an empty archive report different reasons`() = runTest(dispatcher) {
        val viewModel = viewModel(listOf(freelance))
        advanceUntilIdle()
        assertNull(viewModel.state.value.emptyReason)

        viewModel.onTabSelect(SourcesTab.Archived)
        advanceUntilIdle()
        assertEquals(SourcesEmptyReason.NothingArchived, viewModel.state.value.emptyReason)

        val unseeded = viewModel(emptyList())
        advanceUntilIdle()
        assertEquals(SourcesEmptyReason.NoSourcesYet, unseeded.state.value.emptyReason)
    }

    @Test
    fun `archiving an active source asks for confirmation first`() = runTest(dispatcher) {
        var archived: String? = null
        val viewModel = viewModel(listOf(freelance), onArchive = { archived = it })
        advanceUntilIdle()

        viewModel.onArchiveClick("src-freelance")

        val dialog = assertIs<SourcesDialog.ConfirmArchive>(viewModel.state.value.dialog)
        assertEquals("src-freelance", dialog.sourceId)
        assertNull(archived)
    }

    /**
     * The falsifier for a symmetric implementation: restoring from the
     * archived tab acts immediately and never opens a dialog.
     */
    @Test
    fun `unarchiving asks nothing and acts immediately`() = runTest(dispatcher) {
        var restored: String? = null
        val viewModel = viewModel(
            listOf(freelance.copy(archivedAt = archivedAt)),
            onUnarchive = { restored = it },
        )
        advanceUntilIdle()
        viewModel.onTabSelect(SourcesTab.Archived)
        advanceUntilIdle()

        viewModel.onArchiveClick("src-freelance")
        advanceUntilIdle()

        assertEquals("src-freelance", restored)
        assertNull(viewModel.state.value.dialog)
    }

    @Test
    fun `confirming closes the question and archives`() = runTest(dispatcher) {
        var archived: String? = null
        val viewModel = viewModel(listOf(freelance), onArchive = { archived = it })
        advanceUntilIdle()
        viewModel.onArchiveClick("src-freelance")

        viewModel.onConfirmArchive("src-freelance")
        advanceUntilIdle()

        assertEquals("src-freelance", archived)
        assertNull(viewModel.state.value.dialog)
    }
}
