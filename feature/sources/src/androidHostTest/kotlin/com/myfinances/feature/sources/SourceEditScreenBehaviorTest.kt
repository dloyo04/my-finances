package com.myfinances.feature.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.modal.ModalScrimTestTag
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SourceEditScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun Screen(
        state: SourceEditUiState,
        onNameChange: (String) -> Unit = {},
        onIconSelect: (com.myfinances.designsystem.icon.EntityIcon) -> Unit = {},
        onColorSelect: (com.myfinances.designsystem.color.EntitySwatch) -> Unit = {},
        onSeparateContextChange: (Boolean) -> Unit = {},
        onClose: () -> Unit = {},
        onSave: () -> Unit = {},
    ) {
        BiyuyoTheme {
            SourceEditScreen(
                state = state,
                onNameChange = onNameChange,
                onIconSelect = onIconSelect,
                onColorSelect = onColorSelect,
                onSeparateContextChange = onSeparateContextChange,
                onClose = onClose,
                onSave = onSave,
            )
        }
    }

    @Test
    fun `create mode shows the create title placeholder and preview subtitle`() {
        composeTestRule.setContent { Screen(state = SourceEditUiState(mode = SourceEditMode.Create)) }

        composeTestRule.onNodeWithText(SourceEditLabels.TITLE_CREATE).assertIsDisplayed()
        composeTestRule.onNodeWithText(SourceEditLabels.NAME_PLACEHOLDER).assertIsDisplayed()
        composeTestRule.onNodeWithText(SourceEditLabels.PREVIEW_SUBTITLE).assertIsDisplayed()
    }

    /** Distinguishes edit mode from create mode — a hardcoded title fails one of the two. */
    @Test
    fun `edit mode shows the edit title`() {
        composeTestRule.setContent {
            Screen(state = SourceEditUiState(mode = SourceEditMode.Edit, sourceId = "source-1", name = "Freelance"))
        }

        composeTestRule.onNodeWithText(SourceEditLabels.TITLE_EDIT).assertIsDisplayed()
    }

    @Test
    fun `save stays disabled while the name field holds only whitespace`() {
        var saved = false
        composeTestRule.setContent {
            Screen(
                state = SourceEditUiState(mode = SourceEditMode.Create, name = "   "),
                onSave = { saved = true },
            )
        }

        composeTestRule.onNodeWithText(SourceEditLabels.SAVE_LABEL).performClick()

        assertFalse(saved)
    }

    @Test
    fun `save becomes enabled once the name field holds a real character`() {
        var saved = false
        composeTestRule.setContent {
            Screen(
                state = SourceEditUiState(mode = SourceEditMode.Create, name = "Freelance"),
                onSave = { saved = true },
            )
        }

        composeTestRule.onNodeWithText(SourceEditLabels.SAVE_LABEL).performClick()

        assertTrue(saved)
    }

    @Test
    fun `the toggle description reads the reference copy when the source has no movements`() {
        composeTestRule.setContent {
            Screen(
                state = SourceEditUiState(
                    mode = SourceEditMode.Edit,
                    sourceId = "source-1",
                    name = "Freelance",
                    isSeparateContext = true,
                    sourceWasSeparate = true,
                    hasMovements = false,
                ),
            )
        }

        composeTestRule.onNodeWithText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION)
            .performScrollTo()
            .assertIsDisplayed()
    }

    /**
     * The falsifier against rendering the reference copy unconditionally: a
     * source WITH movements must show DIFFERENT text while the toggle is on.
     */
    @Test
    fun `the toggle description differs when the source has movements`() {
        composeTestRule.setContent {
            Screen(
                state = SourceEditUiState(
                    mode = SourceEditMode.Edit,
                    sourceId = "source-1",
                    name = "Freelance",
                    isSeparateContext = true,
                    sourceWasSeparate = true,
                    hasMovements = true,
                ),
            )
        }

        composeTestRule.onNodeWithText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION_WARNING)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION).assertDoesNotExist()
    }

    /**
     * The falsifier against an over-cautious implementation that adds a
     * confirmation nobody asked for: turning the toggle off on a source with
     * movements must never show a dialog, and the state must change on the
     * very same tap.
     *
     * Two detectors, because a dialog can arrive two ways: every modal in the
     * kit draws its scrim under one shared tag, and a platform dialog window
     * carries the dialog semantics role instead. Neither depends on what the
     * dialog would say.
     */
    @Test
    fun `turning the toggle off never shows a confirmation dialog`() {
        var reportedValue: Boolean? = null
        composeTestRule.setContent {
            Screen(
                state = SourceEditUiState(
                    mode = SourceEditMode.Edit,
                    sourceId = "source-1",
                    name = "Freelance",
                    isSeparateContext = true,
                    sourceWasSeparate = true,
                    hasMovements = true,
                ),
                onSeparateContextChange = { reportedValue = it },
            )
        }

        composeTestRule.onNodeWithTag(separateContextSwitchTestTag)
            .performScrollTo()
            .performClick()

        assertFalse(reportedValue == null)
        assertFalse(reportedValue == true)
        composeTestRule.onAllNodesWithTag(ModalScrimTestTag, useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    }

    @Test
    fun `a refused save shows the refusal to the user`() {
        composeTestRule.setContent {
            Screen(
                state = SourceEditUiState(
                    mode = SourceEditMode.Create,
                    name = "Freelance",
                    refusalMessage = REFUSAL,
                ),
            )
        }

        composeTestRule.onNodeWithText(REFUSAL).performScrollTo().assertIsDisplayed()
    }

    /**
     * Turning the toggle on for a source that has movements swaps the reference
     * copy for the warning. A few frames after the flip, the outgoing copy must
     * still be on screen fading out: a swap that snaps has already removed it.
     */
    @Test
    fun `the toggle description fades between its two copies instead of snapping`() {
        var state by mutableStateOf(
            SourceEditUiState(
                mode = SourceEditMode.Edit,
                sourceId = "source-1",
                name = "Freelance",
                isSeparateContext = false,
                sourceWasSeparate = false,
                hasMovements = true,
            ),
        )
        composeTestRule.setContent { Screen(state = state) }
        composeTestRule.onNodeWithText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION)
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread { state = state.copy(isSeparateContext = true) }
        // Frame by frame, not one long jump: a single jump runs the flip and
        // the whole fade in one step, leaving nothing in between to observe.
        // Each frame is followed by an idle sync so the recomposition it
        // scheduled lands before the next one, with the clock still paused.
        repeat(midFadeFrames) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
        }

        composeTestRule.onNodeWithText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION).assertExists()
        composeTestRule.onNodeWithText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION_WARNING).assertExists()

        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION).assertDoesNotExist()
    }

    private companion object {
        const val REFUSAL = "El nombre no puede estar vacío."

        /**
         * About 64ms: past the frame that composes the incoming copy, and well
         * short of the fade's end, so both copies are on screen together.
         */
        const val midFadeFrames = 4
    }
}
