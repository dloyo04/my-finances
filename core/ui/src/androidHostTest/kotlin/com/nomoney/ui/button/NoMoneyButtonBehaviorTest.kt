package com.nomoney.ui.button

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.color.lightNoMoneyColors
import com.nomoney.designsystem.dimension.minimumTouchTargetSize
import com.nomoney.designsystem.surface.SolidSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.designsystem.surface.SurfaceStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Content/behavior only — no pixels. The visual distinctness between the
 * four variants is proven by [ButtonsScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoMoneyButtonBehaviorTest {

    private class RecordingSurfaceStyle : SurfaceStyle {
        var role: SurfaceRole? = null
        var tint: Color? = null

        @Composable
        override fun surfaceModifier(shape: Shape, role: SurfaceRole, tint: Color?): Modifier {
            this.role = role
            this.tint = tint
            return Modifier
        }
    }

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `disabled button does not invoke onClick when tapped`() {
        var tapped = false
        composeTestRule.setContent {
            NoMoneyTheme {
                FilledButton(label = "Save", onClick = { tapped = true }, enabled = false)
            }
        }

        composeTestRule.onNodeWithText("Save").performClick()

        assertFalse(tapped)
    }

    @Test
    fun `enabled button invokes onClick when tapped`() {
        var tapped = false
        composeTestRule.setContent {
            NoMoneyTheme {
                FilledButton(label = "Save", onClick = { tapped = true })
            }
        }

        composeTestRule.onNodeWithText("Save").performClick()

        assertTrue(tapped)
    }

    @Test
    fun `primary CTA keeps shared opaque paint and minimum touch area`() {
        val style = RecordingSurfaceStyle()
        var minimumTouchTargetPx = 0f
        composeTestRule.setContent {
            minimumTouchTargetPx = with(LocalDensity.current) { minimumTouchTargetSize.toPx() }
            NoMoneyTheme(darkTheme = false, surfaceStyle = style) {
                PrimaryCtaButton(label = "Continue", onClick = {})
            }
        }
        composeTestRule.waitForIdle()

        val buttonNode = composeTestRule.onNodeWithText("Continue").fetchSemanticsNode()
        assertEquals(null, style.role)
        assertEquals(null, style.tint)
        assertEquals(Role.Button, buttonNode.config[SemanticsProperties.Role])
        assertTrue(buttonNode.touchBoundsInRoot.width >= minimumTouchTargetPx)
        assertTrue(buttonNode.touchBoundsInRoot.height >= minimumTouchTargetPx)
    }

    @Test
    fun `ordinary filled button uses the same paint independent of surface style`() {
        val style = RecordingSurfaceStyle()
        composeTestRule.setContent {
            NoMoneyTheme(darkTheme = false, surfaceStyle = style) {
                FilledButton(label = "Save", onClick = {})
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(null, style.role)
        assertEquals(null, style.tint)
    }

    @Test
    fun `compact visual buttons retain a full target and click semantics`() {
        var tapped = false
        var minimumTouchTargetPx = 0f
        composeTestRule.setContent {
            minimumTouchTargetPx = with(LocalDensity.current) { minimumTouchTargetSize.toPx() }
            NoMoneyTheme {
                HeaderCreatePill(label = "Crear", onClick = { tapped = true })
            }
        }
        val button = composeTestRule.onNodeWithText("CREAR")
        assertTrue(button.fetchSemanticsNode().touchBoundsInRoot.height >= minimumTouchTargetPx)
        button.performClick()
        assertTrue(tapped)
    }

    @Test
    fun `existing compact action and named tone preserve callbacks and disabled semantics`() {
        var calls = 0
        composeTestRule.setContent {
            NoMoneyTheme {
                Column {
                    CompactActionButton(label = "Transferir", onClick = { calls++ })
                    CompactActionButton(label = "Pausar", onClick = { calls++ }, enabled = false)
                    CompactActionButton(label = "Aportar", onClick = { calls++ }, role = CompactActionRole.Primary)
                    TonalButton(label = "Cancelar", onClick = { calls++ }, leadingIcon = null)
                }
            }
        }
        composeTestRule.onNodeWithText("Transferir").performClick()
        composeTestRule.onNodeWithText("Pausar").performClick()
        composeTestRule.onNodeWithText("Aportar").performClick()
        composeTestRule.onNodeWithText("Cancelar").performClick()
        assertEquals(3, calls)
    }

    @Test
    fun `four variants each render the shared label`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                Column {
                    FilledButton(label = "Continue", onClick = {})
                    TonalButton(label = "Continue", onClick = {})
                    OutlinedButton(label = "Continue", onClick = {})
                    TextButton(label = "Continue", onClick = {})
                }
            }
        }

        composeTestRule.onAllNodesWithText("Continue").assertCountEquals(4)
    }

    /**
     * `style` is an optional switch, not a required migration: every call
     * site written before this parameter existed keeps compiling and keeps
     * responding to clicks with its default fill. The visual difference a
     * non-default `style` produces is covered by [ButtonsScreenshotTest]
     * instead of here.
     */
    @Test
    fun `filled button with an explicit style still invokes onClick when tapped`() {
        var tapped = false
        composeTestRule.setContent {
            NoMoneyTheme {
                FilledButton(label = "Save", onClick = { tapped = true }, style = SolidSurfaceStyle)
            }
        }

        composeTestRule.onNodeWithText("Save").performClick()

        assertTrue(tapped)
    }
}
