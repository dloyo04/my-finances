package com.myfinances.feature.categories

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
import androidx.compose.ui.unit.dp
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
 * A duplicate of `CategoriesFrame` rather than a reuse — test source sets are
 * not published, so a module cannot import another's test code. `BiyuyoTheme`
 * paints no background of its own, so the explicit fill is what keeps a dark
 * capture from rendering light-on-light. Sized to the VIEWPORT, not to the
 * screen's own content, which is what lets the system-edit variant below —
 * with no rendered precedent in the design reference — still prove anything
 * at all: a frame sized to content would silently crop to whatever rendered,
 * hiding the exact defect this golden exists to catch.
 */
@Composable
private fun CategoryEditFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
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
private fun Screen(state: CategoryEditUiState) {
    CategoryEditScreen(
        state = state,
        onNameChange = {},
        onIconSelect = {},
        onColorSelect = {},
        onParentRowClick = {},
        onParentSelect = {},
        onDismissParentPicker = {},
        onClose = {},
        onSave = {},
    )
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CategoryEditScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val createState = CategoryEditUiState(
        mode = CategoryEditMode.Create,
        iconKey = "paw-print",
        colorKey = "teal",
    )

    private val userEditState = CategoryEditUiState(
        mode = CategoryEditMode.Edit,
        categoryId = "cat-pets",
        name = "Mascotas",
        iconKey = "paw-print",
        colorKey = "teal",
        isSystem = false,
        parentName = null,
    )

    /**
     * Built from the reference SOURCE, not from any rendered preview — the
     * `mode === 'pencil-simple'` bug means this branch never actually rendered
     * in `CategoriaEdit.dc.html`. The banner copy, the locked name, the locked
     * parent and its helper line all come from that source, not from a
     * screenshot. Review this golden as an image with that in mind: there is
     * nothing to diff it against, only the behaviour it should satisfy.
     */
    private val systemEditState = CategoryEditUiState(
        mode = CategoryEditMode.Edit,
        categoryId = "cat-food",
        name = "Alimentación",
        iconKey = "fork-knife",
        colorKey = "green",
        isSystem = true,
        parentName = null,
    )

    @Test
    fun `create mode renders in light theme`() {
        composeTestRule.setContent { CategoryEditFrame(darkTheme = false) { Screen(createState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `create mode renders in dark theme`() {
        composeTestRule.setContent { CategoryEditFrame(darkTheme = true) { Screen(createState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `user edit mode renders in light theme`() {
        composeTestRule.setContent { CategoryEditFrame(darkTheme = false) { Screen(userEditState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `user edit mode renders in dark theme`() {
        composeTestRule.setContent { CategoryEditFrame(darkTheme = true) { Screen(userEditState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `system edit mode renders in light theme`() {
        composeTestRule.setContent { CategoryEditFrame(darkTheme = false) { Screen(systemEditState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `system edit mode renders in dark theme`() {
        composeTestRule.setContent { CategoryEditFrame(darkTheme = true) { Screen(systemEditState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * The two captures above stop at the icon grid, because on the smallest
     * phone the form is taller than the screen. That leaves the locked parent
     * row and its helper line out of frame — and for a system category those
     * are half of what makes this variant different. A golden that cannot show
     * them cannot show them going wrong either, so this one scrolls to them.
     */
    @Test
    fun `system edit mode shows the locked parent once scrolled to it`() {
        composeTestRule.setContent { CategoryEditFrame(darkTheme = false) { Screen(systemEditState) } }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText(CategoryEditLabels.PARENT_LOCKED_HELPER))

        composeTestRule.onRoot().captureRoboImage()
    }
}
