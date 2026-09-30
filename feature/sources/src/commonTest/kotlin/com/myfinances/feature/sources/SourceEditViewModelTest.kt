package com.myfinances.feature.sources

import com.myfinances.sources.domain.IncomeSource
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase
import com.myfinances.sources.usecase.EditIncomeSourceUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SourceEditViewModelTest {

    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun source(
        id: String = "source-1",
        name: String = "Freelance",
        isSeparateContext: Boolean = true,
    ) = IncomeSource(id = id, name = name, isSeparateContext = isSeparateContext, icon = "briefcase", color = "green")

    private fun viewModel(
        sourceId: String?,
        existingSource: IncomeSource? = null,
        getIncomeSource: GetIncomeSource = { existingSource },
        hasIncomeSourceMovements: HasIncomeSourceMovements = { true },
        createIncomeSource: CreateIncomeSource = { id, name, _, _, _, _ ->
            CreateIncomeSourceUseCase.Result.Created(IncomeSource(id = id, name = name))
        },
        editIncomeSource: EditIncomeSource = { _, _, _, _, _ -> EditIncomeSourceUseCase.Result.Updated },
        newId: () -> String = { "usrc-fixed" },
    ) = SourceEditViewModel(
        sourceId = sourceId,
        getIncomeSource = getIncomeSource,
        hasIncomeSourceMovements = hasIncomeSourceMovements,
        createIncomeSource = createIncomeSource,
        editIncomeSource = editIncomeSource,
        newId = newId,
    )

    @Test
    fun `opening the form for an existing source queries movements exactly once`() = runTest(dispatcher) {
        var invocationCount = 0
        viewModel(
            sourceId = "source-1",
            existingSource = source(),
            hasIncomeSourceMovements = { invocationCount++; true },
        )
        advanceUntilIdle()

        assertEquals(1, invocationCount)
    }

    /**
     * A create flow has no source id to query movements for, so the count
     * must be zero after everything pending has run, not merely "not yet one".
     */
    @Test
    fun `creating a new source never queries movements`() = runTest(dispatcher) {
        var invocationCount = 0
        viewModel(
            sourceId = null,
            hasIncomeSourceMovements = { invocationCount++; true },
        )
        advanceUntilIdle()

        assertEquals(0, invocationCount)
    }

    @Test
    fun `opening the form for an existing source looks it up exactly once`() = runTest(dispatcher) {
        var lookupCount = 0
        viewModel(
            sourceId = "source-1",
            getIncomeSource = { lookupCount++; source() },
        )
        advanceUntilIdle()

        assertEquals(1, lookupCount)
    }

    @Test
    fun `hydrates every field from the persisted source`() = runTest(dispatcher) {
        val viewModel = viewModel(sourceId = "source-1", existingSource = source())
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("Freelance", state.name)
        assertEquals("briefcase", state.iconKey)
        assertEquals("green", state.colorKey)
        assertTrue(state.isSeparateContext)
        assertTrue(state.sourceWasSeparate)
        assertTrue(state.hasMovements)
    }

    /**
     * Refused first, then accepted, with no keystroke in between: typing
     * clears the refusal on its own, so only a retry straight after the
     * refusal proves that the success itself clears it.
     */
    @Test
    fun `a successful create clears any refusal and marks the screen saved`() = runTest(dispatcher) {
        var attempt = 0
        val viewModel = viewModel(
            sourceId = null,
            createIncomeSource = { id, name, _, _, _, _ ->
                if (++attempt == 1) {
                    CreateIncomeSourceUseCase.Result.BlankName
                } else {
                    CreateIncomeSourceUseCase.Result.Created(IncomeSource(id = id, name = name))
                }
            },
        )
        viewModel.onNameChange("Freelance")
        viewModel.onSave()
        advanceUntilIdle()
        assertEquals(BLANK_NAME_REFUSAL, viewModel.state.value.refusalMessage)

        viewModel.onSave()
        advanceUntilIdle()

        assertNull(viewModel.state.value.refusalMessage)
        assertTrue(viewModel.state.value.saved)
    }

    @Test
    fun `a successful edit clears any refusal and marks the screen saved`() = runTest(dispatcher) {
        var attempt = 0
        val viewModel = viewModel(
            sourceId = "source-1",
            existingSource = source(),
            editIncomeSource = { _, _, _, _, _ ->
                if (++attempt == 1) {
                    EditIncomeSourceUseCase.Result.IncomeSourceNotFound
                } else {
                    EditIncomeSourceUseCase.Result.Updated
                }
            },
        )
        advanceUntilIdle()
        viewModel.onSave()
        advanceUntilIdle()
        assertEquals(NOT_FOUND_REFUSAL, viewModel.state.value.refusalMessage)

        viewModel.onSave()
        advanceUntilIdle()

        assertNull(viewModel.state.value.refusalMessage)
        assertTrue(viewModel.state.value.saved)
    }

    @Test
    fun `a create refused for a blank name tells the user and stays on the form`() = runTest(dispatcher) {
        val viewModel = viewModel(
            sourceId = null,
            createIncomeSource = { _, _, _, _, _, _ -> CreateIncomeSourceUseCase.Result.BlankName },
        )
        viewModel.onNameChange("Freelance")

        viewModel.onSave()
        advanceUntilIdle()

        assertEquals(BLANK_NAME_REFUSAL, viewModel.state.value.refusalMessage)
        assertFalse(viewModel.state.value.saved)
    }

    @Test
    fun `an edit refused because the source is gone tells the user and stays on the form`() = runTest(dispatcher) {
        val viewModel = viewModel(
            sourceId = "source-1",
            existingSource = source(),
            editIncomeSource = { _, _, _, _, _ -> EditIncomeSourceUseCase.Result.IncomeSourceNotFound },
        )
        advanceUntilIdle()

        viewModel.onSave()
        advanceUntilIdle()

        assertEquals(NOT_FOUND_REFUSAL, viewModel.state.value.refusalMessage)
        assertFalse(viewModel.state.value.saved)
    }

    /**
     * Every attempt is refused so that a second one runs at all; the id handed
     * to each is what is compared. A fresh id per attempt would make the
     * created row's id depend on how many times the user was refused first.
     */
    @Test
    fun `every save attempt reuses the id drawn when the form opened`() = runTest(dispatcher) {
        var drawn = 0
        val idsUsed = mutableListOf<String>()
        val viewModel = viewModel(
            sourceId = null,
            newId = { drawn++; "usrc-$drawn" },
            createIncomeSource = { id, _, _, _, _, _ ->
                idsUsed += id
                CreateIncomeSourceUseCase.Result.BlankName
            },
        )
        viewModel.onNameChange("Freelance")

        viewModel.onSave()
        advanceUntilIdle()
        viewModel.onSave()
        advanceUntilIdle()

        assertEquals(listOf("usrc-1", "usrc-1"), idsUsed)
    }

    /**
     * The create is held open on a gate so the second tap lands while the
     * first is genuinely still running, which is exactly the double tap that
     * would otherwise persist two sources.
     */
    @Test
    fun `a second save tap while the first is still running does not create again`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        var createCount = 0
        val viewModel = viewModel(
            sourceId = null,
            createIncomeSource = { id, name, _, _, _, _ ->
                createCount++
                gate.await()
                CreateIncomeSourceUseCase.Result.Created(IncomeSource(id = id, name = name))
            },
        )
        viewModel.onNameChange("Freelance")
        viewModel.onSave()
        advanceUntilIdle()

        viewModel.onSave()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, createCount)
    }

    @Test
    fun `turning the toggle off changes state immediately with no refusal`() = runTest(dispatcher) {
        val viewModel = viewModel(sourceId = "source-1", existingSource = source(isSeparateContext = true))
        advanceUntilIdle()

        viewModel.onSeparateContextChange(false)

        assertEquals(false, viewModel.state.value.isSeparateContext)
        assertNull(viewModel.state.value.refusalMessage)
    }

    private companion object {
        const val BLANK_NAME_REFUSAL = "El nombre no puede estar vacío."
        const val NOT_FOUND_REFUSAL = "La fuente ya no existe."
    }
}
