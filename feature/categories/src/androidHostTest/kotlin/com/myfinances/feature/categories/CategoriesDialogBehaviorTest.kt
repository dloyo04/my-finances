package com.myfinances.feature.categories

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
class CategoriesDialogBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun Screen(
        dialog: CategoriesDialog?,
        onDismissDialog: () -> Unit = {},
        onConfirmArchive: (String) -> Unit = {},
        onAddRoot: () -> Unit = {},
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
                onAddRoot = onAddRoot,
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

    @Test
    fun `choosing a root category reports that choice`() {
        var chose: String? = null
        composeTestRule.setContent {
            Screen(
                dialog = CategoriesDialog.AddChoice,
                onAddRoot = { chose = "root" },
                onAddChild = { chose = "child" },
            )
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_ROOT_TITLE).performClick()

        assertEquals("root", chose)
    }

    /**
     * The counterpart, and the one that catches a copy-paste: two options wired
     * to one handler pass the root test and fail here.
     */
    @Test
    fun `choosing a subcategory reports that choice`() {
        var chose: String? = null
        composeTestRule.setContent {
            Screen(
                dialog = CategoriesDialog.AddChoice,
                onAddRoot = { chose = "root" },
                onAddChild = { chose = "child" },
            )
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ADD_CHILD_TITLE).performClick()

        assertEquals("child", chose)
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
