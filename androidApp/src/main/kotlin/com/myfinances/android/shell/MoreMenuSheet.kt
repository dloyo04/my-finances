package com.myfinances.android.shell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.NavigationAccent
import com.myfinances.designsystem.color.navigationAccentless
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.modal.BiyuyoBottomSheet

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

/**
 * The sheet's own bottom padding. Large on purpose: the dock FLOATS over the
 * content rather than reserving layout space, so without this the last row of
 * tiles renders underneath it and cannot be tapped.
 */
private val sheetBottomPadding: Dp = 96.dp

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
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    BiyuyoBottomSheet(visible = visible, onDismiss = onDismiss, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = sheetHorizontalPadding,
                    end = sheetHorizontalPadding,
                    top = sheetTopPadding,
                    bottom = sheetBottomPadding,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = headerGap),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    text = MoreMenuLabels.TITLE,
                    style = typography.title.copy(color = colors.onSurface, fontWeight = FontWeight.ExtraBold),
                )
                // Configuración appears twice — here and as the ninth tile.
                // Deliberate in the reference: it is both the menu's own
                // settings affordance and a destination like any other.
                Row(
                    modifier = Modifier.clickable(onClick = onOpenSettings),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    BiyuyoIcon(
                        icon = ShellIcons.settings,
                        contentDescription = null,
                        tint = colors.primary,
                        size = headerLinkGlyphSize,
                    )
                    BasicText(
                        text = MoreMenuLabels.SETTINGS,
                        style = typography.caption.copy(color = colors.primary, fontWeight = FontWeight.Bold),
                    )
                }
            }

            // A plain Column of Rows rather than a LazyVerticalGrid: the nine
            // entries are fixed and all on screen, and a lazy grid nested in a
            // sheet brings its own scroll container that fights the sheet's
            // drag-to-dismiss.
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                entries.chunked(MORE_MENU_COLUMNS).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        row.forEach { entry ->
                            MoreMenuTile(
                                entry = entry,
                                onSelect = onSelect,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        // Keeps a short last row's tiles the same width as a
                        // full row's instead of stretching them across it.
                        repeat(MORE_MENU_COLUMNS - row.size) {
                            Box(modifier = Modifier.weight(1f))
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
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val accent = entry.accent
        ?: navigationAccentless(onSurfaceVariant = colors.onSurfaceVariant, surfaceVariant = colors.surfaceVariant)

    Column(
        modifier = modifier
            .background(colors.surfaceVariant, RoundedCornerShape(tileRadius))
            .clickable { onSelect(entry.destination) }
            .padding(
                start = tileHorizontalPadding,
                end = tileHorizontalPadding,
                top = tileTopPadding,
                bottom = tileBottomPadding,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(tileIconBoxSize)
                .background(accent.bg, RoundedCornerShape(tileIconBoxRadius)),
            contentAlignment = Alignment.Center,
        ) {
            BiyuyoIcon(
                icon = ShellIcons.forDestination(entry.destination),
                contentDescription = null,
                tint = accent.fg,
                size = tileGlyphSize,
            )
        }
        BasicText(
            text = entry.label,
            style = typography.caption.copy(
                color = colors.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
    }
}
