package com.nomoney.android.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.color.NavigationAccent
import com.nomoney.designsystem.color.navigationAccentless
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.divider.NothingDottedVerticalDivider
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NoMoneyBottomSheet

/**
 * The tile's own footprint, transcribed from `MenuMas.dc.html`: a 46 square at
 * radius 14 holding a 23 glyph, inside a tile at radius 17. None of the three
 * lands on the token scale, and the reference wins over the token sheet when
 * they disagree, so they stay calibrations with this note rather than being
 * rounded into `radii.iconTile` (11) and `radii.accountCard` (18).
 */
private val tileIconBoxSize: Dp = 46.dp
private val tileIconBoxRadius: Dp = 14.dp
private val tileGlyphSize: Dp = 23.dp
private val tileRadius: Dp = 17.dp

/**
 * The tile's internal padding, measured from the reference rather than forced
 * onto the 6-step scale — `15px 6px 13px`, deliberately asymmetric top to
 * bottom so the label sits optically centered under the icon box.
 */
private val tileTopPadding: Dp = 15.dp
private val tileHorizontalPadding: Dp = 6.dp
private val tileBottomPadding: Dp = 13.dp



/** Transcribed: the sheet pads `14px 18px`, and its header sits 14 above the grid. */
private val sheetTopPadding: Dp = 14.dp
private val sheetHorizontalPadding: Dp = 18.dp
private val headerGap: Dp = 14.dp

/** The header's Configuración link glyph, at 17 — smaller than a tile's 23. */
private val headerLinkGlyphSize: Dp = 17.dp

/** Every human-facing string the "Más" menu renders. */
object MoreMenuLabels {
    const val TITLE = "Más"
    const val CATEGORIES = "Categorías"
    const val INCOME_SOURCES = "Fuentes"
    const val BUDGETS = "Presupuestos"
    const val DEBTS = "Deudas"
    const val SHOPPING_LIST = "Compras"
    const val GOALS = "Metas"
    const val RECURRING = "Recurrentes"
    const val EXCHANGE_RATES = "Tasas"
    const val REPORTS = "Reportes"
    const val BACKUP = "Backup"
    const val SETTINGS = "Configuración"
}

/**
 * One tile in the menu's grid, paired with what tapping it opens.
 *
 * [accent] is nullable rather than defaulted: three of the nine destinations
 * deliberately have no color of their own, and `null` says "this one is meant
 * to be neutral" where a default would say "nobody chose yet".
 */
data class MoreMenuEntry(
    val label: String,
    val destination: ShellDestinationKey,
    val accent: NavigationAccent?,
)

/**
 * The "Más" bottom sheet: the nine management destinations as a 3-column grid,
 * over the screen the user was already on.
 *
 * Dumb, like the dock it opens from. It renders [entries] and reports taps —
 * it resolves no routes. The shell decides that Configuración goes to the real
 * settings destination while the other eight land on a placeholder, and the
 * shell is what dismisses this sheet BEFORE navigating, so the user never
 * returns to a screen with a sheet still open over it.
 */
@Composable
fun MoreMenuSheet(
    visible: Boolean,
    entries: List<MoreMenuEntry>,
    onSelect: (ShellDestinationKey) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    NoMoneyBottomSheet(visible = visible, onDismiss = onDismiss, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = spacing.xl,
                    end = spacing.xl,
                    top = spacing.md,
                    bottom = spacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                    BasicText(
                        text = MoreMenuLabels.TITLE.uppercase(),
                        style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
                    )
                }
                Row(
                    modifier = Modifier.clickable(onClick = onOpenSettings),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    NoMoneyIcon(
                        icon = ShellIcons.settings,
                        contentDescription = null,
                        tint = colors.primary,
                        size = headerLinkGlyphSize,
                    )
                    BasicText(
                        text = MoreMenuLabels.SETTINGS.uppercase(),
                        style = typography.monoLabel.copy(color = colors.primary),
                    )
                }
            }

            NothingDottedHorizontalDivider()

            // Flat Nothing OS 3x3 dotted matrix grid (horizontal + vertical dotted dividers, zero icon boxes)
            Column(modifier = Modifier.fillMaxWidth()) {
                val rows = entries.chunked(MORE_MENU_COLUMNS)
                rows.forEachIndexed { rowIdx, row ->
                    if (rowIdx > 0) NothingDottedHorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (colIdx in 0 until MORE_MENU_COLUMNS) {
                            if (colIdx > 0) {
                                NothingDottedVerticalDivider(
                                    modifier = Modifier
                                        .padding(vertical = spacing.sm)
                                        .fillMaxHeight(),
                                )
                            }
                            val entry = row.getOrNull(colIdx)
                            if (entry != null) {
                                MoreMenuTile(
                                    entry = entry,
                                    onSelect = onSelect,
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Transcribed from the reference's `grid-template-columns: repeat(3, 1fr)`. */
const val MORE_MENU_COLUMNS = 3

@Composable
private fun MoreMenuTile(
    entry: MoreMenuEntry,
    onSelect: (ShellDestinationKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    Column(
        modifier = modifier
            .clickable { onSelect(entry.destination) }
            .padding(vertical = spacing.lg, horizontal = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        NoMoneyIcon(
            icon = ShellIcons.forDestination(entry.destination),
            contentDescription = null,
            tint = colors.onSurface,
            size = 22.dp,
        )
        BasicText(
            text = entry.label.uppercase(),
            style = typography.monoLabel.copy(
                fontSize = 9.5.sp,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}
