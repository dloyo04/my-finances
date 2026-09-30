package com.myfinances.feature.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.smallestPhoneViewport
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A duplicate of `CategoryEditFrame` rather than a reuse — test source sets are
 * not published, so a module cannot import another's test code. `BiyuyoTheme`
 * paints no background of its own, so the explicit fill is what keeps a dark
 * capture from rendering light-on-light. Sized to the VIEWPORT, not to the
 * screen's own content — necessary but NOT sufficient on its own: the toggle
 * card is the LAST section of this form, so a capture that stops at the
 * viewport's edge without scrolling would crop away the very row the
 * has-movements golden exists to show.
 */
@Composable
private fun SourceEditFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    BiyuyoTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .size(smallestPhoneViewport)
                .background(BiyuyoTheme.colors.background),
        ) {
            content()
        }
    }
}

@Composable
private fun Screen(state: SourceEditUiState) {
    SourceEditScreen(
        state = state,
        onNameChange = {},
        onIconSelect = {},
        onColorSelect = {},
        onSeparateContextChange = {},
        onClose = {},
        onSave = {},
    )
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SourceEditScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val createState = SourceEditUiState(
        mode = SourceEditMode.Create,
        iconKey = "piggy-bank",
        colorKey = "teal",
    )

    private val editZeroMovementsState = SourceEditUiState(
        mode = SourceEditMode.Edit,
        sourceId = "source-1",
        name = "Freelance",
        iconKey = "briefcase",
        colorKey = "teal",
        isSeparateContext = true,
        sourceWasSeparate = true,
        hasMovements = false,
    )

    /**
     * The one variant whose description text differs from the reference copy
     * — worth its own frame, not folded into the zero-movements golden, since
     * this is exactly the state the falsifiable spec scenario turns on.
     */
    private val editHasMovementsState = SourceEditUiState(
        mode = SourceEditMode.Edit,
        sourceId = "source-2",
        name = "Sueldo",
        iconKey = "bank",
        colorKey = "green",
        isSeparateContext = true,
        sourceWasSeparate = true,
        hasMovements = true,
    )

    @Test
    fun `create mode renders in light theme`() {
        composeTestRule.setContent { SourceEditFrame(darkTheme = false) { Screen(createState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `create mode renders in dark theme`() {
        composeTestRule.setContent { SourceEditFrame(darkTheme = true) { Screen(createState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Scrolled to the DESCRIPTION text, not merely to the toggle's title row —
     * scrolling only far enough to reveal the header would leave the very
     * line this golden exists to show sitting just past the bottom edge,
     * exactly the crop defect an earlier form's golden shipped with.
     */
    @Test
    fun `edit mode with zero movements renders in light theme`() {
        composeTestRule.setContent { SourceEditFrame(darkTheme = false) { Screen(editZeroMovementsState) } }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION))

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `edit mode with zero movements renders in dark theme`() {
        composeTestRule.setContent { SourceEditFrame(darkTheme = true) { Screen(editZeroMovementsState) } }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION))

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Scrolled to the toggle card on purpose: it is the LAST section of this
     * form, so on the smallest phone it sits below the fold — and this golden
     * exists precisely to show its description line, which the earlier
     * category-form defect proved a capture can silently crop away.
     */
    @Test
    fun `edit mode with movements shows the differing description once scrolled to it in light theme`() {
        composeTestRule.setContent { SourceEditFrame(darkTheme = false) { Screen(editHasMovementsState) } }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION_WARNING))

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `edit mode with movements shows the differing description once scrolled to it in dark theme`() {
        composeTestRule.setContent { SourceEditFrame(darkTheme = true) { Screen(editHasMovementsState) } }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText(SourceEditLabels.SEPARATE_CONTEXT_DESCRIPTION_WARNING))

        composeTestRule.onRoot().captureRoboImage()
    }
}
