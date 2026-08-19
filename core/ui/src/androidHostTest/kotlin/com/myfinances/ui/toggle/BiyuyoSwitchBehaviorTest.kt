package com.myfinances.ui.toggle

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

private const val switchTag = "TestSwitch"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BiyuyoSwitchBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setSwitch(
        checked: Boolean = false,
        enabled: Boolean = true,
        onCheckedChange: (Boolean) -> Unit = {},
    ) {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    enabled = enabled,
                    modifier = Modifier.testTag(switchTag),
                )
            }
        }
    }

    @Test
    fun `tapping an off switch reports on rather than merely reporting a tap`() {
        // The value matters, not the event: a control that reported `true`
        // whatever its current state would still pass a "was it clicked" test
        // and would break the first time a caller toggled it back.
        var reported: Boolean? = null
        setSwitch(checked = false, onCheckedChange = { reported = it })

        composeTestRule.onNodeWithTag(switchTag).performClick()

        assertEquals(true, reported)
    }

    @Test
    fun `tapping an on switch reports off`() {
        var reported: Boolean? = null
        setSwitch(checked = true, onCheckedChange = { reported = it })

        composeTestRule.onNodeWithTag(switchTag).performClick()

        assertEquals(false, reported)
    }

    @Test
    fun `the switch publishes its on-off state to accessibility`() {
        // Deleting `toggleable`'s state — using a plain `clickable` instead —
        // still renders a control that looks and taps identically, and this is
        // the only assertion that can tell the difference. A screen reader
        // would announce a button with no state.
        setSwitch(checked = true)

        composeTestRule.onNodeWithTag(switchTag).assertIsOn()
    }

    @Test
    fun `an off switch reads as off rather than as stateless`() {
        setSwitch(checked = false)

        composeTestRule.onNodeWithTag(switchTag).assertIsOff()
    }

    @Test
    fun `the switch announces itself as a switch and not as a button`() {
        setSwitch(checked = false)

        composeTestRule.onNodeWithTag(switchTag).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch),
        )
    }

    @Test
    fun `a disabled switch reports nothing when tapped`() {
        var reported: Boolean? = null
        setSwitch(checked = false, enabled = false, onCheckedChange = { reported = it })

        composeTestRule.onNodeWithTag(switchTag).performClick()

        assertEquals(null, reported)
    }

    @Test
    fun `a disabled switch still publishes its state`() {
        // Disabled is not invisible: the alert-threshold row renders one that
        // the user cannot change yet but must still be able to read.
        setSwitch(checked = true, enabled = false)

        composeTestRule.onNodeWithTag(switchTag).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On),
        )
    }
}
