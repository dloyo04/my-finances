package com.myfinances.feature.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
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
 * A duplicate of the frame in `feature/categories` rather than a reuse: test
 * source sets are not published, so a module cannot import another's test
 * code. `BiyuyoTheme` paints no background of its own, so the explicit fill
 * is what keeps a dark capture from rendering light-on-light.
 */
@Composable
private fun SourcesFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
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

private fun row(
    id: String,
    name: String,
    iconKey: String,
    colorKey: String,
    isSeparateContext: Boolean = false,
) = SourceRowUiState(
    id = id,
    name = name,
    iconKey = iconKey,
    colorKey = colorKey,
    isSeparateContext = isSeparateContext,
)

private val activeState = SourcesUiState(
    tab = SourcesTab.Active,
    rows = listOf(
        row("src-salary", "Sueldo", "bank", "green", isSeparateContext = true),
        row("src-freelance", "Freelance", "briefcase", "teal"),
        row("src-gifts", "Regalos", "gift", "purple"),
    ),
)

@Composable
private fun Screen(state: SourcesUiState) {
    SourcesScreen(
        state = state,
        onTabSelect = {},
        onRowClick = {},
        onArchiveClick = {},
        onAddClick = {},
        onDismissDialog = {},
        onConfirmArchive = {},
    )
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SourcesScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the active list renders in light theme`() {
        composeTestRule.setContent { SourcesFrame(darkTheme = false) { Screen(activeState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the active list renders in dark theme`() {
        composeTestRule.setContent { SourcesFrame(darkTheme = true) { Screen(activeState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty active list renders its own copy in light theme`() {
        val empty = SourcesUiState(tab = SourcesTab.Active, emptyReason = SourcesEmptyReason.NoSourcesYet)
        composeTestRule.setContent { SourcesFrame(darkTheme = false) { Screen(empty) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty active list renders its own copy in dark theme`() {
        val empty = SourcesUiState(tab = SourcesTab.Active, emptyReason = SourcesEmptyReason.NoSourcesYet)
        composeTestRule.setContent { SourcesFrame(darkTheme = true) { Screen(empty) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty archive renders its own copy in light theme`() {
        val empty = SourcesUiState(tab = SourcesTab.Archived, emptyReason = SourcesEmptyReason.NothingArchived)
        composeTestRule.setContent { SourcesFrame(darkTheme = false) { Screen(empty) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty archive renders its own copy in dark theme`() {
        val empty = SourcesUiState(tab = SourcesTab.Archived, emptyReason = SourcesEmptyReason.NothingArchived)
        composeTestRule.setContent { SourcesFrame(darkTheme = true) { Screen(empty) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Captured OVER the list rather than alone, same reasoning
     * `CategoriesScreenshotTest`'s own KDoc gives: a dialog rendered on an
     * empty ground proves it draws, not that the scrim actually separates it
     * from what it interrupts.
     */
    @Test
    fun `the archive question renders over the list in light theme`() {
        val state = activeState.copy(
            dialog = SourcesDialog.ConfirmArchive(sourceId = "src-freelance", name = "Freelance"),
        )
        composeTestRule.setContent { SourcesFrame(darkTheme = false) { Screen(state) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the archive question renders over the list in dark theme`() {
        val state = activeState.copy(
            dialog = SourcesDialog.ConfirmArchive(sourceId = "src-freelance", name = "Freelance"),
        )
        composeTestRule.setContent { SourcesFrame(darkTheme = true) { Screen(state) } }

        composeTestRule.onRoot().captureRoboImage()
    }
}
