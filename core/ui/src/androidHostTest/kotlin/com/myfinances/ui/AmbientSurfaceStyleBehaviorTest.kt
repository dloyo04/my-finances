package com.myfinances.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.test.junit4.createComposeRule
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.badge.StatusBadge
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.chip.Chip
import com.myfinances.ui.dock.BiyuyoDock
import com.myfinances.ui.dock.DockItem
import com.myfinances.ui.entry.AccountCard
import com.myfinances.ui.field.BiyuyoTextField
import com.myfinances.ui.progress.ProgressBar
import com.myfinances.ui.toggle.SegmentedToggle
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertTrue

/**
 * Records the roles it was asked to style, so a test can prove a component
 * routed its fill through the AMBIENT [SurfaceStyle] rather than a hardcoded
 * one. Deliberately not a real surface — it draws nothing and returns an empty
 * [Modifier], because what is under test is the wiring, not the pixels.
 *
 * Roles are appended, never counted: a recomposition may legitimately ask the
 * same question twice, so every assertion here checks membership, never a total.
 */
private class RecordingSurfaceStyle : SurfaceStyle {
    val roles = mutableListOf<SurfaceRole>()

    @Composable
    override fun surfaceModifier(shape: Shape, role: SurfaceRole, tint: Color?): Modifier {
        roles += role
        return Modifier
    }
}

/**
 * The whole kit resolves `style` from [com.myfinances.designsystem.LocalSurfaceStyle]
 * by default, so a screen declares its tier once through
 * `BiyuyoTheme(surfaceStyle = ...)` instead of every call site repeating it.
 *
 * Every other behavior test in this module passes `style` EXPLICITLY, which
 * means none of them can catch a component that silently stopped following the
 * ambient tier — it would keep rendering, keep its label, and pass. This file
 * exists to cover exactly that: the default path, and the override that must
 * still win over it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AmbientSurfaceStyleBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun record(content: @Composable () -> Unit): RecordingSurfaceStyle {
        val recorder = RecordingSurfaceStyle()
        composeTestRule.setContent {
            BiyuyoTheme(surfaceStyle = recorder) { content() }
        }
        composeTestRule.waitForIdle()
        return recorder
    }

    @Test
    fun `a filled button with no style argument draws through the ambient style`() {
        val recorder = record { FilledButton(label = "Guardar", onClick = {}) }

        assertTrue(recorder.roles.isNotEmpty())
    }

    @Test
    fun `a text button gains a surface on a glass tier despite having no fill of its own`() {
        // On the solid tier Text draws no surface at all. On glass it must, or a
        // fill-less label over a refracted backdrop becomes illegible — and
        // TextButton takes no `style` parameter, so the ambient tier is the ONLY
        // way it can know.
        val recorder = record { TextButton(label = "Cancelar", onClick = {}) }

        assertTrue(recorder.roles.isNotEmpty())
    }

    @Test
    fun `a badge with no style argument draws through the ambient style`() {
        val recorder = record {
            StatusBadge(text = "Activo", colors = BiyuyoTheme.semanticColors.income)
        }

        assertTrue(recorder.roles.isNotEmpty())
    }

    @Test
    fun `a progress bar with no style argument draws through the ambient style`() {
        val recorder = record {
            ProgressBar(progress = 0.5f, tint = BiyuyoTheme.colors.primary)
        }

        assertTrue(recorder.roles.isNotEmpty())
    }

    @Test
    fun `an account card with no style argument draws through the ambient style`() {
        val recorder = record {
            AccountCard(
                icon = { BasicText(text = "B", style = BiyuyoTheme.typography.body) },
                label = "Binance · USDT",
                balance = "1,240.50",
            )
        }

        assertTrue(recorder.roles.isNotEmpty())
    }

    @Test
    fun `the dock asks the ambient style for the Dock role`() {
        // The dock is the one surface that must NOT quietly fall back to solid:
        // it is the shell's persistent glass sheet, and the glass guide treats it
        // as the primary one on most screens.
        val recorder = record {
            BiyuyoDock(
                items = listOf(DockItem(label = "Inicio", icon = BiyuyoSemanticIcons.income)),
                selectedIndex = 0,
                onSelect = {},
            )
        }

        assertContains(recorder.roles, SurfaceRole.Dock)
    }

    @Test
    fun `a text field with no style argument draws through the ambient style`() {
        val recorder = record {
            BiyuyoTextField(value = "", onValueChange = {}, label = "Cuenta")
        }

        assertTrue(recorder.roles.isNotEmpty())
    }

    @Test
    fun `a selected chip asks the ambient style for the heavier Selection role`() {
        val recorder = record { Chip(label = "Comida", selected = true, onClick = {}) }

        assertContains(recorder.roles, SurfaceRole.Selection)
    }

    @Test
    fun `an unselected chip stays on the lighter Card role`() {
        val recorder = record { Chip(label = "Comida", selected = false, onClick = {}) }

        assertContains(recorder.roles, SurfaceRole.Card)
        assertTrue(SurfaceRole.Selection !in recorder.roles)
    }

    @Test
    fun `a segmented toggle asks for Selection for its active thumb and Card for its track`() {
        val recorder = record {
            SegmentedToggle(
                options = listOf("Ingreso", "Gasto"),
                selectedIndex = 0,
                onSelect = {},
            )
        }

        assertContains(recorder.roles, SurfaceRole.Card)
        assertContains(recorder.roles, SurfaceRole.Selection)
    }

    @Test
    fun `an explicit style overrides the ambient one`() {
        val recorder = record {
            FilledButton(label = "Guardar", onClick = {}, style = SolidSurfaceStyle)
        }

        assertTrue(recorder.roles.isEmpty())
    }
}
