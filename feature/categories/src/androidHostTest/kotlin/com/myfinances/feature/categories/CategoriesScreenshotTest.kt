package com.myfinances.feature.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Same calibration every other feature's screenshot frame uses: the smallest phone targeted. */
private val phoneViewport = DpSize(width = 360.dp, height = 640.dp)

/**
 * A duplicate of the frames in `core/ui` and the other features rather than a
 * reuse: test source sets are not published, so a module cannot import
 * another's test code. `BiyuyoTheme` paints no background of its own, so the
 * explicit fill is what keeps a dark capture from rendering light-on-light.
 */
@Composable
private fun CategoriesFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    BiyuyoTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .size(phoneViewport)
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
    isSystem: Boolean = true,
    breadcrumb: String? = null,
) = CategoryRowUiState(
    id = id,
    name = name,
    iconKey = iconKey,
    colorKey = colorKey,
    isSystem = isSystem,
    breadcrumb = breadcrumb,
)

/**
 * One open group, one closed group, and one childless root, together.
 *
 * The three states share a frame on purpose: an open caret, a closed caret and
 * a reserved-but-empty leader column are what a reviewer has to be able to tell
 * apart, and a capture of any one of them in isolation looks correct whichever
 * of the three it actually is.
 */
private val activeState = CategoriesUiState(
    tab = CategoriesTab.Active,
    collapsedIds = setOf("cat-transportation"),
    groups = listOf(
        CategoryGroupUiState(
            root = row("cat-food", "Alimentación", "fork-knife", "green"),
            children = listOf(
                row("cat-food-groceries", "Supermercado", "shopping-cart", "green"),
                row("cat-food-restaurants", "Restaurantes", "bowl-food", "green"),
            ),
        ),
        CategoryGroupUiState(
            root = row("cat-transportation", "Transporte", "car", "blue"),
            children = listOf(row("cat-transportation-fuel", "Gasolina", "gas-pump", "blue")),
        ),
        CategoryGroupUiState(
            root = row("cat-pets", "Mascotas", "paw-print", "teal", isSystem = false),
        ),
    ),
)

private val archivedState = CategoriesUiState(
    tab = CategoriesTab.Archived,
    groups = listOf(
        CategoryGroupUiState(
            root = row(
                id = "cat-streaming",
                name = "Streaming",
                iconKey = "television-simple",
                colorKey = "purple",
                isSystem = false,
                breadcrumb = "Entretenimiento${CategoriesLabels.BREADCRUMB_CHILD_SUFFIX}",
            ),
        ),
        CategoryGroupUiState(
            root = row(
                id = "cat-subscriptions",
                name = "Suscripciones",
                iconKey = "receipt",
                colorKey = "orange",
                isSystem = false,
                breadcrumb = CategoriesLabels.BREADCRUMB_ROOT,
            ),
        ),
    ),
)

@Composable
private fun Screen(state: CategoriesUiState) {
    CategoriesScreen(
        state = state,
        onTabSelect = {},
        onToggleGroup = {},
        onRowClick = {},
        onArchiveClick = {},
        onAddClick = {},
        onDismissDialog = {},
        onConfirmArchive = {},
        onAddRoot = {},
        onAddChild = {},
    )
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CategoriesScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the active tree renders in light theme`() {
        composeTestRule.setContent { CategoriesFrame(darkTheme = false) { Screen(activeState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the active tree renders in dark theme`() {
        composeTestRule.setContent { CategoriesFrame(darkTheme = true) { Screen(activeState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the archived tab renders as a flat list with breadcrumbs`() {
        composeTestRule.setContent { CategoriesFrame(darkTheme = false) { Screen(archivedState) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * The three overlays get one golden each, and each one is captured OVER the
     * tree rather than alone. A dialog rendered on an empty ground proves it
     * draws; a dialog rendered over the list is the only way to see that the
     * scrim actually separates it from what it interrupts.
     */
    @Test
    fun `the archive question renders over the list`() {
        val state = activeState.copy(
            dialog = CategoriesDialog.ConfirmArchive(
                categoryId = "cat-pets",
                name = "Mascotas",
            ),
        )
        composeTestRule.setContent { CategoriesFrame(darkTheme = false) { Screen(state) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the system refusal renders over the list`() {
        val state = activeState.copy(
            dialog = CategoriesDialog.SystemBlocked(name = "Alimentación"),
        )
        composeTestRule.setContent { CategoriesFrame(darkTheme = true) { Screen(state) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the add sheet renders over the list`() {
        val state = activeState.copy(dialog = CategoriesDialog.AddChoice)
        composeTestRule.setContent { CategoriesFrame(darkTheme = false) { Screen(state) } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty archive renders its own copy`() {
        val empty = CategoriesUiState(
            tab = CategoriesTab.Archived,
            emptyReason = CategoriesEmptyReason.NothingArchived,
        )
        composeTestRule.setContent { CategoriesFrame(darkTheme = false) { Screen(empty) } }

        composeTestRule.onRoot().captureRoboImage()
    }
}
