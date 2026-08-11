package com.myfinances.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.ui.icon.BiyuyoIcon
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.entry.EntryRow`: this file
// stays on the JetBrains `Preview` alias rather than the deprecated warning's
// androidx-namespaced suggestion, which does not yet resolve on this
// project's iOS klib targets.

/**
 * [DetailRow]'s label/value/hint sizes, transcribed from `AddEntry.dc.html`'s
 * field-row (11.5sp/14.5sp/10sp) rather than rounded to
 * [BiyuyoTheme.typography]'s six-step scale (closest neighbors: `caption`
 * 11sp, `body` 15sp) — AGENTS.md Design Tokens clause 5: "the screen wins",
 * so a surface's own measured values are recorded as calibrated constants,
 * same precedent as `BiyuyoRadii.card` (26, not the token sheet's 20-26
 * range).
 */
private val detailRowLabelSize = 11.5.sp
private val detailRowValueSize = 14.5.sp

/** The leading icon tile's side, measured from `AddEntry.dc.html`'s field-row — deliberately distinct from `EntryRow`'s 34dp tile, a different row shape on a different screen. */
private val detailRowLeadingTileSize = 36.dp

/** `outline-soft` divider thickness under a non-last row in a `DetailRow` group. */
private val detailRowDividerThickness = 1.dp

/**
 * A read-only label/value row for a detail screen's fields card (D6, Slice 5
 * design): an optional 36x36dp [leading] tile, a label/value column, and an
 * optional [trailing] hint — divided from the next row in its group by an
 * `outline-soft` bottom border unless [showDivider] is `false` (the group's
 * last row).
 *
 * A dumb component, same precedent as `EntryRow`/`AmountDisplay`: [value] is
 * a plain, already-formatted string — the caller resolves `Money`/date/tag
 * formatting before calling this, never this component. [leading] and
 * [trailing] are opaque slots this component only sizes and positions; their
 * internal styling (icon tint, hint typography/uppercase) is the caller's
 * job, because those choices depend on row semantics (category tint,
 * transfer tint, split-percentage hint) this component has no knowledge of.
 *
 * Never a navigation target — this renders a fact, not an affordance, so it
 * takes no `onClick`.
 */
@Composable
fun DetailRow(
    label: String,
    value: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val labelStyle = typography.caption.copy(fontSize = detailRowLabelSize, fontWeight = FontWeight.SemiBold, color = colors.onSurface3)
    val valueStyle = typography.body.copy(fontSize = detailRowValueSize, fontWeight = FontWeight.SemiBold)

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.padding(vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            if (leading != null) {
                Box(
                    modifier = Modifier.size(detailRowLeadingTileSize),
                    contentAlignment = Alignment.Center,
                ) {
                    leading()
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = label, style = labelStyle)
                BasicText(text = value, style = valueStyle)
            }

            if (trailing != null) {
                trailing()
            }
        }

        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(detailRowDividerThickness)
                    .background(colors.outlineSoft),
            )
        }
    }
}

@Preview
@Composable
private fun DetailRowSingleLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        DetailRow(label = "Cuenta", value = "Banco Principal")
    }
}

@Preview
@Composable
private fun DetailRowSingleDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        DetailRow(label = "Cuenta", value = "Banco Principal")
    }
}

@Preview
@Composable
private fun DetailRowWithLeadingAndTrailingLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        DetailRow(
            label = "Categoría",
            value = "Comida",
            leading = {
                BiyuyoIcon(
                    icon = BiyuyoSemanticIcons.expense,
                    contentDescription = null,
                    tint = BiyuyoTheme.semanticColors.expense.fg,
                )
            },
            trailing = { BasicText(text = "50%", style = BiyuyoTheme.typography.caption) },
            showDivider = false,
        )
    }
}

@Preview
@Composable
private fun DetailRowWithLeadingAndTrailingDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        DetailRow(
            label = "Categoría",
            value = "Comida",
            leading = {
                BiyuyoIcon(
                    icon = BiyuyoSemanticIcons.expense,
                    contentDescription = null,
                    tint = BiyuyoTheme.semanticColors.expense.fg,
                )
            },
            trailing = { BasicText(text = "50%", style = BiyuyoTheme.typography.caption) },
            showDivider = false,
        )
    }
}
