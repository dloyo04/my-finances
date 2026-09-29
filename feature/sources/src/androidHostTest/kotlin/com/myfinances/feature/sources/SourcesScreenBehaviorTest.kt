package com.myfinances.feature.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
class SourcesScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val freelance = SourceRowUiState(
        id = "src-freelance",
        name = "Freelance",
        iconKey = "briefcase",
        colorKey = "teal",
        isSeparateContext = false,
    )
    private val salary = SourceRowUiState(
        id = "src-salary",
        name = "Sueldo",
        iconKey = "bank",
        colorKey = "green",
        isSeparateContext = true,
    )

    @Composable
    private fun Screen(
        state: SourcesUiState,
        onTabSelect: (SourcesTab) -> Unit = {},
        onRowClick: (String) -> Unit = {},
        onArchiveClick: (String) -> Unit = {},
        onAddClick: () -> Unit = {},
        onDismissDialog: () -> Unit = {},
        onConfirmArchive: (String) -> Unit = {},
    ) {
        BiyuyoTheme {
            SourcesScreen(
                state = state,
                onTabSelect = onTabSelect,
                onRowClick = onRowClick,
                onArchiveClick = onArchiveClick,
                onAddClick = onAddClick,
                onDismissDialog = onDismissDialog,
                onConfirmArchive = onConfirmArchive,
            )
        }
    }

    /**
     * The direct falsifier of reusing `CollapsibleGroupCard`: three active
     * rows all render simultaneously, at once, with nothing hidden behind a
     * collapse/expand affordance — a grouped tree would show only its roots
     * until a header was tapped.
     */
    @Test
    fun `three active sources render as siblings all at once`() {
        val state = SourcesUiState(
            tab = SourcesTab.Active,
            rows = listOf(freelance, salary, freelance.copy(id = "src-third", name = "Otro")),
        )
        composeTestRule.setContent { Screen(state = state) }

        composeTestRule.onNodeWithText("Freelance").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sueldo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Otro").assertIsDisplayed()
    }

    /**
     * Both halves in one test — a template rendering the chip always or never
     * fails one of them. The count alone cannot say WHICH row the chip is on;
     * the next test covers that.
     */
    @Test
    fun `the separate-context chip renders only for the source that has it`() {
        val state = SourcesUiState(tab = SourcesTab.Active, rows = listOf(freelance, salary))
        composeTestRule.setContent { Screen(state = state) }

        composeTestRule.onAllNodesWithText(SourcesLabels.SEPARATE_CONTEXT_CHIP)
            .assertCountEquals(1)
    }

    /**
     * Which ROW the single chip belongs to, which the count above cannot say:
     * one chip drawn on the wrong row satisfies it exactly as well. The list
     * holds one source at a time so there is only ever one row for the chip to
     * be on, and the two arms differ in nothing but the flag.
     */
    @Test
    fun `the chip belongs to the row whose source carries the flag`() {
        var rows by mutableStateOf(listOf(freelance))
        composeTestRule.setContent {
            Screen(state = SourcesUiState(tab = SourcesTab.Active, rows = rows))
        }

        composeTestRule.onNodeWithText(freelance.name).assertIsDisplayed()
        composeTestRule.onNodeWithText(SourcesLabels.SEPARATE_CONTEXT_CHIP).assertDoesNotExist()

        rows = listOf(salary)

        composeTestRule.onNodeWithText(salary.name).assertIsDisplayed()
        composeTestRule.onNodeWithText(SourcesLabels.SEPARATE_CONTEXT_CHIP).assertIsDisplayed()
    }

    /**
     * The screen's own half: the row's action reports WHICH source it belongs
     * to. That the report opens a question rather than archiving on the spot is
     * the state holder's, and its own test walks that transition — asserting a
     * callback here and a pre-built dialog there would leave the seam between
     * them covered by neither. Tapped on the SECOND row, so an action that
     * reported a captured id from the wrong iteration cannot pass.
     */
    @Test
    fun `the archive action reports the source it belongs to`() {
        var archived: String? = null
        val state = SourcesUiState(
            tab = SourcesTab.Active,
            rows = listOf(freelance, salary),
            dialog = null,
        )
        composeTestRule.setContent {
            Screen(
                state = state,
                onArchiveClick = { archived = it },
            )
        }

        composeTestRule
            .onNodeWithContentDescription("${SourcesLabels.ARCHIVE_ACTION_DESCRIPTION} ${salary.name}")
            .performClick()

        assertEquals(salary.id, archived)
    }

    @Test
    fun `the confirmation dialog reads the exact archive question`() {
        val state = SourcesUiState(
            tab = SourcesTab.Active,
            rows = listOf(freelance),
            dialog = SourcesDialog.ConfirmArchive(sourceId = "src-freelance", name = "Freelance"),
        )
        composeTestRule.setContent { Screen(state = state) }

        composeTestRule.onNodeWithText(SourcesLabels.archiveDialogTitle("Freelance")).assertIsDisplayed()
    }

    /**
     * The falsifier for a symmetric implementation: the archived tab's action
     * is a RESTORE, named differently and reporting the row it sits on. That
     * restoring asks nothing while archiving asks first is the state holder's
     * half, asserted there.
     */
    @Test
    fun `the restore action reports the source it belongs to`() {
        var restored: String? = null
        val state = SourcesUiState(
            tab = SourcesTab.Archived,
            rows = listOf(freelance),
        )
        composeTestRule.setContent {
            Screen(state = state, onArchiveClick = { restored = it })
        }

        composeTestRule
            .onNodeWithContentDescription("${SourcesLabels.UNARCHIVE_ACTION_DESCRIPTION} ${freelance.name}")
            .performClick()

        assertEquals("src-freelance", restored)
    }

    /**
     * Paired with the archived test below: each asserts its own copy is shown
     * AND the other one is not, so an implementation that shared one generic
     * copy, or drew both, fails at least one of the two.
     */
    @Test
    fun `the empty active list reads its own exact copy`() {
        composeTestRule.setContent {
            Screen(
                state = SourcesUiState(tab = SourcesTab.Active, emptyReason = SourcesEmptyReason.NoSourcesYet),
            )
        }
        composeTestRule.onNodeWithText(SourcesLabels.EMPTY_NONE_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(SourcesLabels.EMPTY_NONE_BODY).assertIsDisplayed()
        composeTestRule.onNodeWithText(SourcesLabels.EMPTY_ARCHIVED_TITLE).assertDoesNotExist()
    }

    @Test
    fun `the archived empty state reads its own exact copy`() {
        composeTestRule.setContent {
            Screen(
                state = SourcesUiState(tab = SourcesTab.Archived, emptyReason = SourcesEmptyReason.NothingArchived),
            )
        }
        composeTestRule.onNodeWithText(SourcesLabels.EMPTY_ARCHIVED_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(SourcesLabels.EMPTY_ARCHIVED_BODY).assertIsDisplayed()
        composeTestRule.onNodeWithText(SourcesLabels.EMPTY_NONE_TITLE).assertDoesNotExist()
    }

    @Test
    fun `selecting the second tab reports the archived tab`() {
        var selected: SourcesTab? = null
        composeTestRule.setContent {
            Screen(
                state = SourcesUiState(tab = SourcesTab.Active, rows = listOf(freelance)),
                onTabSelect = { selected = it },
            )
        }

        composeTestRule.onNodeWithText(SourcesLabels.TAB_ARCHIVED).performClick()

        assertEquals(SourcesTab.Archived, selected)
    }

    /**
     * Without this the edit form is unreachable: its route is registered and
     * its screen is built, but nothing on the list opens it. Asserted on the id
     * of the SECOND row rather than the first, so a row template that reported
     * a captured id from the wrong iteration cannot pass.
     */
    @Test
    fun `tapping a row reports that row's own id`() {
        var edited: String? = null
        composeTestRule.setContent {
            Screen(
                state = SourcesUiState(tab = SourcesTab.Active, rows = listOf(freelance, salary)),
                onRowClick = { edited = it },
            )
        }

        composeTestRule.onNodeWithText(salary.name).performClick()

        assertEquals("src-salary", edited)
    }
}
