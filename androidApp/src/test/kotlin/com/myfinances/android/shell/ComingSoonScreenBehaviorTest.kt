package com.myfinances.android.shell

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Tag
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

/**
 * [ComingSoonScreen] is a pure function of its arguments — no ViewModel, no
 * navigation dependency — so this proves rendering and the back affordance
 * directly, the same shape [com.myfinances.feature.ledger.DashboardScreenBehaviorTest]
 * uses for its own dumb screen.
 */
@RunWith(RobolectricTestRunner::class)
// A plain Application, not the manifest's `MyFinancesApplication` — see
// `BiyuyoShellBehaviorTest`'s own note: that one calls `startKoin` in
// `onCreate`, which this dumb screen has no dependency on.
@Config(sdk = [34], application = Application::class)
class ComingSoonScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders the caller-supplied title`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                ComingSoonScreen(title = "Categorías", icon = PhosphorIcons.Regular.Tag, onBack = {})
            }
        }

        composeTestRule.onNodeWithText("Categorías").assertIsDisplayed()
    }

    @Test
    fun `renders the coming-soon message`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                ComingSoonScreen(title = "Categorías", icon = PhosphorIcons.Regular.Tag, onBack = {})
            }
        }

        composeTestRule.onNodeWithText(ComingSoonLabels.MESSAGE).assertIsDisplayed()
    }

    @Test
    fun `tapping the back affordance invokes onBack`() {
        var backCalled = false
        composeTestRule.setContent {
            BiyuyoTheme {
                ComingSoonScreen(
                    title = "Categorías",
                    icon = PhosphorIcons.Regular.Tag,
                    onBack = { backCalled = true },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription(ComingSoonLabels.BACK_CONTENT_DESCRIPTION).performClick()

        assertTrue(backCalled, "onBack was not invoked")
    }
}
