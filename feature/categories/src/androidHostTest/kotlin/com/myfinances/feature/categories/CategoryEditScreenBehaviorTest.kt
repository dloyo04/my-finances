package com.myfinances.feature.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategoryEditScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun Screen(
        state: CategoryEditUiState,
        onNameChange: (String) -> Unit = {},
        onIconSelect: (com.myfinances.designsystem.icon.EntityIcon) -> Unit = {},
        onColorSelect: (com.myfinances.designsystem.color.EntitySwatch) -> Unit = {},
        onParentRowClick: () -> Unit = {},
        onParentSelect: (String?) -> Unit = {},
        onDismissParentPicker: () -> Unit = {},
        onClose: () -> Unit = {},
        onSave: () -> Unit = {},
    ) {
        BiyuyoTheme {
            CategoryEditScreen(
                state = state,
                onNameChange = onNameChange,
                onIconSelect = onIconSelect,
                onColorSelect = onColorSelect,
                onParentRowClick = onParentRowClick,
                onParentSelect = onParentSelect,
                onDismissParentPicker = onDismissParentPicker,
                onClose = onClose,
                onSave = onSave,
            )
        }
    }

    @Test
    fun `create mode shows the create title placeholder and preview subtitle`() {
        composeTestRule.setContent { Screen(state = CategoryEditUiState(mode = CategoryEditMode.Create)) }

        composeTestRule.onNodeWithText(CategoryEditLabels.TITLE_CREATE).assertIsDisplayed()
        composeTestRule.onNodeWithText(CategoryEditLabels.NAME_PLACEHOLDER).assertIsDisplayed()
        composeTestRule.onNodeWithText(CategoryEditLabels.PREVIEW_SUBTITLE).assertIsDisplayed()
    }

    /** Distinguishes edit mode from create mode — a hardcoded title fails one of the two. */
    @Test
    fun `edit mode shows the edit title`() {
        composeTestRule.setContent {
            Screen(state = CategoryEditUiState(mode = CategoryEditMode.Edit, categoryId = "cat-pets", name = "Mascotas"))
        }

        composeTestRule.onNodeWithText(CategoryEditLabels.TITLE_EDIT).assertIsDisplayed()
    }

    @Test
    fun `save stays disabled while the name field holds only whitespace`() {
        var saved = false
        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(mode = CategoryEditMode.Create, name = "   "),
                onSave = { saved = true },
            )
        }

        // The disabled state IS the outcome here, so it is asserted directly
        // rather than inferred from a click that lands and is ignored — a
        // click on a disabled node proves nothing either way.
        composeTestRule.onNodeWithText(CategoryEditLabels.SAVE_LABEL).assertIsNotEnabled()

        assertFalse(saved)
    }

    @Test
    fun `save becomes enabled once the name field holds a real character`() {
        var saved = false
        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(mode = CategoryEditMode.Create, name = "Mascotas"),
                onSave = { saved = true },
            )
        }

        composeTestRule.onNodeWithText(CategoryEditLabels.SAVE_LABEL).performClick()

        assertTrue(saved)
    }

    /** Every field of a user category responds to its own interaction. */
    @Test
    fun `every field of a user category is editable`() {
        var nameChanged: String? = null
        var iconChanged: com.myfinances.designsystem.icon.EntityIcon? = null
        var colorChanged: com.myfinances.designsystem.color.EntitySwatch? = null
        var parentRowClicked = false

        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(
                    mode = CategoryEditMode.Edit,
                    categoryId = "cat-pets",
                    name = "Mascotas",
                    iconKey = "paw-print",
                    colorKey = "green",
                    isSystem = false,
                ),
                onNameChange = { nameChanged = it },
                onIconSelect = { iconChanged = it },
                onColorSelect = { colorChanged = it },
                onParentRowClick = { parentRowClicked = true },
            )
        }

        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.NAME_SECTION)
            .performScrollTo()
            .performTextInput("!")
        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.iconName("house")).performScrollTo().performClick()
        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.colorName("blue")).performScrollTo().performClick()
        composeTestRule.onNodeWithText(CategoryEditLabels.PARENT_DEFAULT_LABEL).performScrollTo().performClick()

        assertEquals("!Mascotas", nameChanged)
        assertEquals("house", iconChanged?.key)
        assertEquals("blue", colorChanged?.key)
        assertTrue(parentRowClicked)
    }

    /**
     * The screen has no state of its own — every consumer reads [CategoryEditUiState.colorKey]
     * at render time, so a stateful wrapper that feeds `onColorSelect` back into the next
     * composition is what exercises the coupling: the icon stays selected under the SAME key
     * once the colour underneath it changes, both driven off one resolution of the state.
     * The callback firing with the new key is the swatch half of this assertion; the icon
     * staying selected is the half that would break if the grid resolved its tint at selection
     * time instead of at render time.
     */
    @Test
    fun `changing the colour reports the new key without disturbing the icon selection`() {
        var reportedColorKey: String? = null
        composeTestRule.setContent {
            var colorKey by remember { mutableStateOf("green") }
            BiyuyoTheme {
                CategoryEditScreen(
                    state = CategoryEditUiState(
                        mode = CategoryEditMode.Create,
                        name = "Mascotas",
                        iconKey = "paw-print",
                        colorKey = colorKey,
                    ),
                    onNameChange = {},
                    onIconSelect = {},
                    onColorSelect = {
                        colorKey = it.key
                        reportedColorKey = it.key
                    },
                    onParentRowClick = {},
                    onParentSelect = {},
                    onDismissParentPicker = {},
                    onClose = {},
                    onSave = {},
                )
            }
        }

        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.colorName("blue")).performScrollTo().performClick()

        assertEquals("blue", reportedColorKey)
        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.iconName("paw-print")).assertIsSelected()
    }

    @Test
    fun `the system banner is shown for a system category`() {
        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(
                    mode = CategoryEditMode.Edit,
                    categoryId = "cat-food",
                    name = "Alimentación",
                    isSystem = true,
                ),
            )
        }

        composeTestRule.onNodeWithText(CategoryEditLabels.SYSTEM_BANNER_BODY).assertIsDisplayed()
    }

    @Test
    fun `the system banner is absent for a user category`() {
        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(
                    mode = CategoryEditMode.Edit,
                    categoryId = "cat-pets",
                    name = "Mascotas",
                    isSystem = false,
                ),
            )
        }

        composeTestRule.onNodeWithText(CategoryEditLabels.SYSTEM_BANNER_BODY).assertDoesNotExist()
    }

    /**
     * Asserts the field offers no way to set text at all, rather than only
     * reading the lock glyph beside it. A test that never looks past the glyph
     * passes just as well against a field that accepts every keystroke and
     * throws the result away — which is the exact regression the lock exists
     * to prevent, and how this screen behaved before.
     */
    @Test
    fun `the name field refuses input for a system category`() {
        var reported: String? = null
        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(
                    mode = CategoryEditMode.Edit,
                    categoryId = "cat-food",
                    name = "Alimentación",
                    isSystem = true,
                ),
                onNameChange = { reported = it },
            )
        }

        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.NAME_LOCKED_DESCRIPTION).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.NAME_SECTION)
            .performScrollTo()
            .assert(hasSetTextAction().not())
            // Read off the FIELD's own node rather than by text: the preview
            // row above it shows the same name, so a lookup by text matches
            // two nodes and proves neither.
            .assertTextEquals("Alimentación")

        assertNull(reported)
    }

    /**
     * All three assertions live in ONE test on purpose — the falsifier
     * against locking the whole form on top of the name/parent lock.
     */
    @Test
    fun `a system category locks name and parent but leaves icon and colour editable`() {
        var parentClicked = false
        var iconChanged: com.myfinances.designsystem.icon.EntityIcon? = null
        var colorChanged: com.myfinances.designsystem.color.EntitySwatch? = null

        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(
                    mode = CategoryEditMode.Edit,
                    categoryId = "cat-food",
                    name = "Alimentación",
                    iconKey = "paw-print",
                    colorKey = "green",
                    isSystem = true,
                ),
                onParentRowClick = { parentClicked = true },
                onIconSelect = { iconChanged = it },
                onColorSelect = { colorChanged = it },
            )
        }

        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.PARENT_LOCKED_DESCRIPTION)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(CategoryEditLabels.PARENT_LOCKED_HELPER).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(CategoryEditLabels.PARENT_DEFAULT_LABEL)
            .performScrollTo()
            .assertIsNotEnabled()
        assertFalse(parentClicked)

        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.iconName("house")).performScrollTo().performClick()
        composeTestRule.onNodeWithContentDescription(CategoryEditLabels.colorName("blue")).performScrollTo().performClick()
        assertEquals("house", iconChanged?.key)
        assertEquals("blue", colorChanged?.key)
    }

    @Test
    fun `the edit screen offers no delete or archive affordance`() {
        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(
                    mode = CategoryEditMode.Edit,
                    categoryId = "cat-food",
                    name = "Alimentación",
                    isSystem = true,
                ),
            )
        }

        composeTestRule.onNodeWithText(CategoriesLabels.ARCHIVE_ACTION_DESCRIPTION).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(CategoriesLabels.ARCHIVE_ACTION_DESCRIPTION).assertDoesNotExist()
    }

    /** The visible half of a reparent refusal — the persisted-parent half lives in the ViewModel test. */
    @Test
    fun `a refusal message is displayed when the state carries one`() {
        composeTestRule.setContent {
            Screen(
                state = CategoryEditUiState(
                    mode = CategoryEditMode.Edit,
                    categoryId = "cat-pets",
                    name = "Mascotas",
                    refusalMessage = "No se puede mover una categoría dentro de sí misma.",
                ),
            )
        }

        composeTestRule
            .onNodeWithText("No se puede mover una categoría dentro de sí misma.")
            .assertIsDisplayed()
    }
}
