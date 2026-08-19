package com.myfinances.ui.modal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Content and dismissal behavior only — no pixels. The glass/solid fill
 * difference is proven by [BiyuyoBottomSheetScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BiyuyoBottomSheetBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders its content when visible`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoBottomSheet(visible = true, onDismiss = {}) {
                    BasicText(text = "Sheet content")
                }
            }
        }

        composeTestRule.onNodeWithText("Sheet content").assertIsDisplayed()
    }

    @Test
    fun `renders no content when not visible`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoBottomSheet(visible = false, onDismiss = {}) {
                    BasicText(text = "Sheet content")
                }
            }
        }

        composeTestRule.onNodeWithText("Sheet content", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `tapping the scrim dismisses the sheet`() {
        var dismissed = false
        composeTestRule.setContent {
            BiyuyoTheme {
                Box {
                    BiyuyoBottomSheet(visible = true, onDismiss = { dismissed = true }) {
                        BasicText(text = "Sheet content")
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag(ModalScrimTestTag).performClick()

        assertEquals(true, dismissed)
    }

    @Test
    fun `dragging the handle down past the threshold dismisses the sheet`() {
        var dismissed = false
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoBottomSheet(visible = true, onDismiss = { dismissed = true }) {
                    Box(modifier = Modifier.height(200.dp)) {
                        BasicText(text = "Sheet content")
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag(BiyuyoBottomSheetTestTag).performTouchInput { swipeDown() }

        assertEquals(true, dismissed)
    }

    @Test
    fun `not visible reports no dismissal on its own`() {
        // Guards against a defect where the sheet fires onDismiss just from
        // recomposing into its own hidden state.
        var dismissed = false
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoBottomSheet(visible = false, onDismiss = { dismissed = true }) {
                    BasicText(text = "Sheet content")
                }
            }
        }

        assertFalse(dismissed)
    }
}
