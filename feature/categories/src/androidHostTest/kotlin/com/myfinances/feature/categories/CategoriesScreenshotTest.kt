package com.myfinances.feature.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.ChartBar
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.SquaresFour
import com.myfinances.ui.dock.BiyuyoDock
import com.myfinances.ui.dock.DockItem
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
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
    isSystem: Boolean = true,
    breadcrumb: String? = null,
    depth: Int = 0,
) = CategoryRowUiState(
    id = id,
    name = name,
    iconKey = iconKey,
    colorKey = colorKey,
    isSystem = isSystem,
    breadcrumb = breadcrumb,
    depth = depth,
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
            descendants = listOf(
                row("cat-food-groceries", "Supermercado", "shopping-cart", "green", depth = 1),
                // The third level, in the same frame as the second: the whole
                // point of the indent is the STEP between them, and a capture
                // holding one depth alone looks correct at any indent at all.
                row("cat-food-fruit", "Frutas", "bowl-food", "green", depth = 2),
                row("cat-food-restaurants", "Restaurantes", "bowl-food", "green", depth = 1),
            ),
        ),
        CategoryGroupUiState(
            root = row("cat-transportation", "Transporte", "car", "blue"),
            descendants = listOf(row("cat-transportation-fuel", "Gasolina", "gas-pump", "blue", depth = 1)),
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
        onAddRootChosen = {},
        onRootKindChosen = {},
        onBackToAddChoice = {},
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

    /**
     * The list captured UNDER the dock that floats over it.
     *
     * This is the frame the first pass did not have, and the defect it exists to
     * catch shipped because of that: the dock reserves no layout space, so a
     * golden without it shows a list whose last row is perfectly readable and a
     * device that renders the same row underneath the navigation. A screenshot of
     * a scrolling surface without the chrome floating over it proves nothing
     * about the bottom of the list.
     *
     * Scrolled to the end on purpose — the bug is invisible from the top.
     */
    @Test
    fun `the last row of the list clears the dock`() {
        val many = activeState.copy(
            collapsedIds = emptySet(),
            groups = activeState.groups + (1..6).map { index ->
                CategoryGroupUiState(
                    root = row("cat-extra-$index", "Categoría $index", "tag", "purple", isSystem = false),
                )
            },
        )
        composeTestRule.setContent {
            CategoriesFrame(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Screen(many)
                    BiyuyoDock(
                        items = listOf(
                            DockItem("Inicio", PhosphorIcons.Regular.House),
                            DockItem("Cuentas", PhosphorIcons.Regular.Bank),
                            DockItem("Reportes", PhosphorIcons.Regular.ChartBar),
                            DockItem("Más", PhosphorIcons.Regular.SquaresFour),
                        ),
                        selectedIndex = 3,
                        onSelect = {},
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(BiyuyoTheme.spacing.md),
                    )
                }
            }
        }
        // A LazyColumn never composed the last row, so it cannot be found and then
        // scrolled to — the scroll has to be what brings it into existence.
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Categoría 6"))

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
