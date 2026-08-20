package com.myfinances.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowElbowDownRight
import com.adamglin.phosphoricons.regular.BowlFood
import com.adamglin.phosphoricons.regular.ShoppingBag
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.ForkKnife
import com.adamglin.phosphoricons.regular.ShoppingCart
import com.adamglin.phosphoricons.regular.TreeStructure
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.entitySwatchFor
import com.myfinances.ui.card.CollapseCaret
import com.myfinances.ui.card.CollapsibleGroupCard
import com.myfinances.ui.modal.SheetOptionRow
import com.myfinances.ui.tile.EntitySwatchTile
import com.myfinances.ui.tile.EntityTiles
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

/**
 * A narrow phone's content width. The frame is sized to a viewport rather than
 * to its own content so a row that overflows shows as overflow instead of
 * quietly widening the capture until it fits.
 */
private val viewportWidth = 320.dp

/**
 * The three new pieces TOGETHER, in the arrangement the category tree puts them
 * in: an open group above a closed one, and the sheet row that creates them.
 *
 * Both card states in one frame on purpose — the open and closed carets are the
 * only thing distinguishing the two, and a golden per state would show each
 * caret in isolation, where a stuck rotation looks exactly like a correct one.
 */
@Composable
private fun CategoryKitSample() {
    val food = entitySwatchFor("orange")!!
    val shopping = entitySwatchFor("purple")!!

    Column(
        modifier = Modifier.width(viewportWidth),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.md),
    ) {
        CollapsibleGroupCard(expanded = true, header = { RootRow("Alimentación", PhosphorIcons.Regular.ForkKnife, food, true) }) {
            ChildRow("Supermercado", PhosphorIcons.Regular.ShoppingCart, food)
            ChildRow("Restaurantes", PhosphorIcons.Regular.BowlFood, food)
        }
        CollapsibleGroupCard(expanded = false, header = { RootRow("Compras", PhosphorIcons.Regular.ShoppingBag, shopping, false) })
        SheetOptionRow(
            icon = PhosphorIcons.Regular.TreeStructure,
            title = "Categoría raíz",
            description = "Una categoría de primer nivel",
            trailingIcon = PhosphorIcons.Regular.CaretRight,
            onClick = {},
        )
        SheetOptionRow(
            icon = PhosphorIcons.Regular.ArrowElbowDownRight,
            title = "Subcategoría",
            description = "Dentro de una categoría existente",
            trailingIcon = PhosphorIcons.Regular.CaretRight,
            onClick = {},
        )
    }
}

@Composable
private fun RootRow(
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    swatch: com.myfinances.designsystem.color.EntitySwatch,
    expanded: Boolean,
) {
    Row(
        modifier = Modifier.padding(BiyuyoTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.sm),
    ) {
        CollapseCaret(icon = PhosphorIcons.Regular.CaretRight, expanded = expanded)
        EntitySwatchTile(icon = icon, swatch = swatch)
        BasicText(
            text = name,
            style = BiyuyoTheme.typography.body.copy(
                color = BiyuyoTheme.colors.onSurface,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun ChildRow(
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    swatch: com.myfinances.designsystem.color.EntitySwatch,
) {
    Row(
        modifier = Modifier.padding(
            start = BiyuyoTheme.spacing.xxl,
            end = BiyuyoTheme.spacing.md,
            top = BiyuyoTheme.spacing.sm,
            bottom = BiyuyoTheme.spacing.sm,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.sm),
    ) {
        EntitySwatchTile(
            icon = icon,
            swatch = swatch,
            metrics = EntityTiles.nestedRow,
        )
        BasicText(
            text = name,
            style = BiyuyoTheme.typography.label.copy(color = BiyuyoTheme.colors.onSurface),
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CategoryKitScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the collapsible card the swatch tiles and the sheet options in light theme`() {
        composeTestRule.setContent { ScreenshotFrame(darkTheme = false) { CategoryKitSample() } }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the collapsible card the swatch tiles and the sheet options in dark theme`() {
        composeTestRule.setContent { ScreenshotFrame(darkTheme = true) { CategoryKitSample() } }

        composeTestRule.onRoot().captureRoboImage()
    }
}
