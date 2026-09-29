package com.myfinances.feature.categories

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategoriesDialogBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun Screen(
        dialog: CategoriesDialog?,
        onDismissDialog: () -> Unit = {},
        onConfirmArchive: (String) -> Unit = {},
        onAddRootChosen: () -> Unit = {},
        onRootKindChosen: (CategoryKind) -> Unit = {},
        onBackToAddChoice: () -> Unit = {},
        onAddChild: () -> Unit = {},
    ) {
        BiyuyoTheme {
            CategoriesScreen(
                state = CategoriesUiState(
                    emptyReason = CategoriesEmptyReason.NoCategoriesYet,
                    dialog = dialog,
                ),
                onTabSelect = {},
                onToggleGroup = {},
                onRowClick = {},
                onArchiveClick = {},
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
     * Confirming acts on the id the dialog was opened with, not on the name it
     * displays. Names are not identities — two categories under different
     * parents may share one — so a confirmation routed by name would archive
     * whichever of them the lookup happened to find first.
     */
    @Test
    fun `confirming an archive reports the category by id`() {
        var archived: String? = null
        composeTestRule.setContent {
            Screen(
                dialog = CategoriesDialog.ConfirmArchive(
                    categoryId = "cat-pets",
                    name = "Mascotas",
                ),
                onConfirmArchive = { archived = it },
            )
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ARCHIVE_DIALOG_CONFIRM).performClick()

        assertEquals("cat-pets", archived)
    }

    /**
     * The archive dialog names the category it is about. Asserted on the whole
     * composed title rather than on the name appearing somewhere: the name is
     * also the row behind the scrim, so "is Mascotas on screen" is true before
     * the dialog ever opens.
     */
    @Test
    fun `the archive dialog names the category it is about`() {
        composeTestRule.setContent {
            Screen(
                dialog = CategoriesDialog.ConfirmArchive(
                    categoryId = "cat-pets",
                    name = "Mascotas",
                ),
            )
        }

        composeTestRule
            .onNodeWithText(CategoriesLabels.archiveDialogTitle("Mascotas"))
            .assertIsDisplayed()
    }

    /**
     * A question offers a way out. Paired with the refusal test below, because
     * the presence of a cancel is the ONLY thing separating the two shapes, and
     * either test alone would pass on a dialog that always drew one.
     */
    @Test
    fun `the archive question offers a way out`() {
        composeTestRule.setContent {
            Screen(
                dialog = CategoriesDialog.ConfirmArchive(
                    categoryId = "cat-pets",
                    name = "Mascotas",
                ),
            )
        }

        composeTestRule.onNodeWithText(CategoriesLabels.CANCEL).assertIsDisplayed()
    }

    /**
     * The refusal is an acknowledgement, not a question: there is nothing for
     * the user to decide, and a cancel button would invent a decision — as if
     * declining might leave the category archivable after all.
     */
    @Test
    fun `the refusal offers nothing to cancel`() {
        composeTestRule.setContent {
            Screen(dialog = CategoriesDialog.SystemBlocked(name = "Alimentación"))
        }

        composeTestRule
            .onNodeWithText(CategoriesLabels.BLOCKED_DIALOG_CONFIRM)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(CategoriesLabels.CANCEL).assertDoesNotExist()
    }

    /**
     * The refusal has to end somewhere the user can go. Asserted on the body
     * because the title only states the restriction; what makes this a refusal
     * rather than a dead end is the sentence offering icon and colour instead.
     */
    @Test
    fun `the refusal says what the user can still do`() {
        composeTestRule.setContent {
            Screen(dialog = CategoriesDialog.SystemBlocked(name = "Alimentación"))
        }

        composeTestRule.onNodeWithText(CategoriesLabels.BLOCKED_DIALOG_BODY).assertIsDisplayed()
    }

    /**
     * The screen's own half: the row reports the choice. Where the sheet goes
     * next is the ViewModel's, and its own test walks the whole chain rather
     * than trusting a callback here to line up with a pre-built state there.
     */
    @Test
    fun `the root row reports its choice`() {
        var rootChosen = false
        composeTestRule.setContent {
            Screen(dialog = CategoriesDialog.AddChoice, onAddRootChosen = { rootChosen = true })
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_ROOT_TITLE).performClick()

        assertEquals(true, rootChosen)
    }

    /**
     * The kind step replaces the first step ON the same sheet: its own title
     * takes the place of the first one rather than stacking under it, which is
     * what the second assertion is for.
     */
    @Test
    fun `the kind step renders while the sheet is still up`() {
        composeTestRule.setContent {
            Screen(dialog = CategoriesDialog.AddRootKind)
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_KIND_STEP_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(CategoriesLabels.ADD_SHEET_TITLE).assertDoesNotExist()
    }

    /**
     * The falsifier for a kind step that renders but reports nothing usable: an
     * implementation that shows two rows wired to one handler passes the income
     * half of this pair and fails the expense half below.
     */
    @Test
    fun `choosing income reports the root kind`() {
        var chosen: CategoryKind? = null
        composeTestRule.setContent {
            Screen(dialog = CategoriesDialog.AddRootKind, onRootKindChosen = { chosen = it })
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_KIND_INCOME_TITLE).performClick()

        assertEquals(CategoryKind.INCOME, chosen)
    }

    @Test
    fun `choosing expense reports the root kind`() {
        var chosen: CategoryKind? = null
        composeTestRule.setContent {
            Screen(dialog = CategoriesDialog.AddRootKind, onRootKindChosen = { chosen = it })
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_KIND_EXPENSE_TITLE).performClick()

        assertEquals(CategoryKind.EXPENSE, chosen)
    }

    /**
     * The counterpart of the root branch, and the one that catches a
     * copy-paste: two options wired to one handler pass the root test and fail
     * here. Nested never sees a kind step at all.
     */
    @Test
    fun `choosing a subcategory reports that choice with no kind step`() {
        var childChosen = false
        composeTestRule.setContent {
            Screen(dialog = CategoriesDialog.AddChoice, onAddChild = { childChosen = true })
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_CHILD_TITLE).performClick()

        assertEquals(true, childChosen)
        composeTestRule.onNodeWithText(CategoriesLabels.ADD_KIND_STEP_TITLE).assertDoesNotExist()
    }

    /** The screen's own half again: the back row reports. The state it lands in is the ViewModel's. */
    @Test
    fun `the back row reports going back`() {
        var wentBack = false
        composeTestRule.setContent {
            Screen(dialog = CategoriesDialog.AddRootKind, onBackToAddChoice = { wentBack = true })
        }

        composeTestRule.onNodeWithText(CategoriesLabels.BACK).performClick()

        assertEquals(true, wentBack)
    }

    /** The first step draws only itself — the kind step is never sitting in the tree behind it. */
    @Test
    fun `the first choice step has no kind step left in it`() {
        composeTestRule.setContent { Screen(dialog = CategoriesDialog.AddChoice) }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_KIND_STEP_TITLE).assertDoesNotExist()
    }

    /** With no dialog in the state, neither sheet step is drawn — not even underneath. */
    @Test
    fun `no step of the add sheet is drawn without a dialog`() {
        composeTestRule.setContent { Screen(dialog = null) }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_KIND_STEP_TITLE).assertDoesNotExist()
        composeTestRule.onNodeWithText(CategoriesLabels.ADD_SHEET_TITLE).assertDoesNotExist()
    }

    /**
     * Nothing overlays the list until the state says so. Without this, every
     * assertion above would still hold on a screen that drew all three at once.
     */
    @Test
    fun `no dialog is drawn when the state carries none`() {
        composeTestRule.setContent { Screen(dialog = null) }

        composeTestRule.onNodeWithText(CategoriesLabels.ARCHIVE_DIALOG_CONFIRM).assertDoesNotExist()
        composeTestRule.onNodeWithText(CategoriesLabels.BLOCKED_DIALOG_CONFIRM).assertDoesNotExist()
        composeTestRule.onNodeWithText(CategoriesLabels.ADD_SHEET_TITLE).assertDoesNotExist()
    }
}
