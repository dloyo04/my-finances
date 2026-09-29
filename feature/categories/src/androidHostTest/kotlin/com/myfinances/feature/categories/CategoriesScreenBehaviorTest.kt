package com.myfinances.feature.categories

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategoriesScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val food = CategoryRowUiState(
        id = "cat-food",
        name = "Alimentación",
        iconKey = "fork-knife",
        colorKey = "green",
        isSystem = true,
    )
    private val groceries = CategoryRowUiState(
        id = "cat-food-groceries",
        name = "Supermercado",
        iconKey = "shopping-cart",
        colorKey = "green",
        isSystem = true,
    )
    private val pets = CategoryRowUiState(
        id = "cat-pets",
        name = "Mascotas",
        iconKey = "paw-print",
        colorKey = "teal",
        isSystem = false,
    )

    private val activeState = CategoriesUiState(
        tab = CategoriesTab.Active,
        groups = listOf(
            CategoryGroupUiState(root = food, descendants = listOf(groceries)),
            CategoryGroupUiState(root = pets),
        ),
    )

    @Composable
    private fun Screen(
        state: CategoriesUiState,
        onTabSelect: (CategoriesTab) -> Unit = {},
        onToggleGroup: (String) -> Unit = {},
        onRowClick: (String) -> Unit = {},
        onArchiveClick: (String) -> Unit = {},
        onDismissDialog: () -> Unit = {},
        onConfirmArchive: (String) -> Unit = {},
        onAddRootChosen: () -> Unit = {},
        onRootKindChosen: (com.myfinances.categorization.domain.CategoryKind) -> Unit = {},
        onBackToAddChoice: () -> Unit = {},
        onAddChild: () -> Unit = {},
    ) {
        BiyuyoTheme {
            CategoriesScreen(
                state = state,
                onTabSelect = onTabSelect,
                onToggleGroup = onToggleGroup,
                onRowClick = onRowClick,
                onArchiveClick = onArchiveClick,
                onAddClick = {},
                onDismissDialog = onDismissDialog,
                onConfirmArchive = onConfirmArchive,
                onAddRootChosen = onAddRootChosen,
                onRootKindChosen = onRootKindChosen,
                onBackToAddChoice = onBackToAddChoice,
                onAddChild = onAddChild,
            )
        }
    }

    /**
     * The caret and the name are two different destinations on one row. Both
     * halves are asserted because either alone passes for the wrong reason: a
     * caret with no handler of its own falls through to the header and still
     * reports *something*, and only the count of the OTHER callback says which.
     */
    @Test
    fun `tapping the caret opens the group rather than the category`() {
        var toggled: String? = null
        var opened: String? = null
        composeTestRule.setContent {
            Screen(
                state = activeState,
                onToggleGroup = { toggled = it },
                onRowClick = { opened = it },
            )
        }

        composeTestRule
            .onNodeWithContentDescription(CategoriesLabels.COLLAPSE_DESCRIPTION)
            .performClick()

        assertEquals("cat-food", toggled)
        assertEquals(null, opened)
    }

    /**
     * A system row must still report the tap. Refusing it in the screen would
     * hide the explanation the user needs — the whole reason the blocked dialog
     * exists — and would put a rule the domain already owns in a second place.
     */
    @Test
    fun `a system category still reports a request to archive it`() {
        var requested: String? = null
        composeTestRule.setContent {
            Screen(state = activeState, onArchiveClick = { requested = it })
        }

        composeTestRule
            .onNodeWithContentDescription(
                "${CategoriesLabels.SYSTEM_LOCKED_DESCRIPTION} ${food.name}",
            )
            .performClick()

        assertEquals("cat-food", requested)
    }

    /**
     * The counterpart: a user category offers to archive rather than to explain.
     * Both exist because the glyph is the only thing telling a user which of the
     * two a row will do before they touch it.
     */
    @Test
    fun `a user category offers to archive`() {
        var requested: String? = null
        composeTestRule.setContent {
            Screen(state = activeState, onArchiveClick = { requested = it })
        }

        composeTestRule
            .onNodeWithContentDescription(
                "${CategoriesLabels.ARCHIVE_ACTION_DESCRIPTION} ${pets.name}",
            )
            .performClick()

        assertEquals("cat-pets", requested)
    }

    /**
     * The archived tab is a flat list, so a row has to say where it came from.
     * Asserted on the breadcrumb rather than on the row being present: the row
     * renders either way, and the breadcrumb is the only thing distinguishing a
     * nested category from a root that happens to sit beside it.
     */
    @Test
    fun `an archived row spells out where it sits in the tree`() {
        val archived = CategoriesUiState(
            tab = CategoriesTab.Archived,
            groups = listOf(
                CategoryGroupUiState(
                    root = pets.copy(
                        name = "Streaming",
                        breadcrumb = "Entretenimiento${CategoriesLabels.BREADCRUMB_CHILD_SUFFIX}",
                    ),
                ),
            ),
        )
        composeTestRule.setContent { Screen(state = archived) }

        composeTestRule
            .onNodeWithText("Entretenimiento${CategoriesLabels.BREADCRUMB_CHILD_SUFFIX}")
            .assertIsDisplayed()
    }

    /**
     * Two blank lists that mean different things must not read the same. An app
     * with no categories at all is a seeding failure; an archived tab with
     * nothing in it is the ordinary case and says so.
     */
    @Test
    fun `an app with no categories and an empty archive say different things`() {
        composeTestRule.setContent {
            Screen(
                state = CategoriesUiState(
                    tab = CategoriesTab.Active,
                    emptyReason = CategoriesEmptyReason.NoCategoriesYet,
                ),
            )
        }

        composeTestRule.onNodeWithText(CategoriesLabels.EMPTY_NONE_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(CategoriesLabels.EMPTY_NONE_BODY).assertIsDisplayed()
    }

    @Test
    fun `an archive with nothing in it says so`() {
        composeTestRule.setContent {
            Screen(
                state = CategoriesUiState(
                    tab = CategoriesTab.Archived,
                    emptyReason = CategoriesEmptyReason.NothingArchived,
                ),
            )
        }

        composeTestRule.onNodeWithText(CategoriesLabels.EMPTY_ARCHIVED_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(CategoriesLabels.EMPTY_ARCHIVED_BODY).assertIsDisplayed()
    }

    /**
     * The toggle reports a tab, not the index it was drawn at. Asserted on the
     * SECOND option: selecting the first would pass on any mapping that happens
     * to start at zero, including one that ignores the index entirely.
     */
    @Test
    fun `selecting the second tab reports the archived tab`() {
        var selected: CategoriesTab? = null
        composeTestRule.setContent {
            Screen(state = activeState, onTabSelect = { selected = it })
        }

        composeTestRule.onNodeWithText(CategoriesLabels.TAB_ARCHIVED).performClick()

        assertEquals(CategoriesTab.Archived, selected)
    }
}
