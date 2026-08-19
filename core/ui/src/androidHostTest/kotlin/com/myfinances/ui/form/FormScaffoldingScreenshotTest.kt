package com.myfinances.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.ui.ScreenshotFrame
import com.myfinances.ui.card.GroupedCard
import com.myfinances.ui.detail.DetailRow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The pieces ASSEMBLED, not one per capture. Each of these is a fragment on
 * its own — a label, a banner, a card of rows — and what can actually go wrong
 * is how they sit together: a section label crowding the card under it, a
 * banner whose ground fights the card's, a grouped card whose last row paints
 * over its own rounded corner. A golden per component would show none of that.
 */
@Composable
private fun FormSection(caution: Boolean) {
    Column(
        modifier = Modifier.padding(BiyuyoTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.sm),
    ) {
        FormBanner(
            icon = BiyuyoSemanticIcons.destructive,
            text = "Categoría del sistema — el nombre y la categoría padre no se pueden modificar. Puedes cambiar su ícono y color.",
            tone = if (caution) BannerTone.Caution else BannerTone.Informative,
        )
        FormSectionLabel(text = "Saldo y fechas")
        GroupedCard {
            DetailRow(label = "Saldo inicial", value = "Bs. 12,480.00")
            DetailRow(label = "Fecha de apertura", value = "3 ene 2024")
            DetailRow(label = "Balance mínimo deseado", value = "Sin definir", showDivider = false)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class FormScaffoldingScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a form section renders its banner label and grouped rows in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) { FormSection(caution = false) }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a form section renders its banner label and grouped rows in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { FormSection(caution = true) }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the save bar renders its enabled and disabled states distinctly`() {
        // Both in one frame: the disabled state is only meaningful next to the
        // enabled one, and two separate goldens could each drift toward the
        // other without either looking wrong alone.
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                Column(verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.lg)) {
                    PinnedSaveBar(label = "Guardar", onSave = {}, enabled = true)
                    PinnedSaveBar(label = "Guardar", onSave = {}, enabled = false)
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
