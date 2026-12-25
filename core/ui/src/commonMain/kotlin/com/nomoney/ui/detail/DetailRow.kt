package com.nomoney.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretRight
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.ui.icon.NoMoneyIcon
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.nomoney.ui.entry.EntryRow`: this file
// stays on the JetBrains `Preview` alias rather than the deprecated warning's
// androidx-namespaced suggestion, which does not yet resolve on this
// project's iOS klib targets.

/**
 * [DetailRow]'s label/value/hint sizes, transcribed from `AddEntry.dc.html`'s
 * field-row (11.5sp/14.5sp/10sp) rather than rounded to
 * [NoMoneyTheme.typography]'s six-step scale (closest neighbors: `caption`
 * 11sp, `body` 15sp) — AGENTS.md Design Tokens clause 5: "the screen wins",
 * so a surface's own measured values are recorded as calibrated constants,
 * same precedent as `NoMoneyRadii.card` (26, not the token sheet's 20-26
 * range).
 */
private val detailRowLabelSize = 11.5.sp
private val detailRowValueSize = 14.5.sp

/** The leading icon tile's side, measured from `AddEntry.dc.html`'s field-row — deliberately distinct from `EntryRow`'s 34dp tile, a different row shape on a different screen. */
private val detailRowLeadingTileSize = 36.dp

/** `outline-soft` divider thickness under a non-last row in a `DetailRow` group. */
private val detailRowDividerThickness = 1.dp

/**
 * Testing-only hook for [DetailRow]'s trailing caret — never read by
 * accessibility services, since the caret itself is decorative (see the
 * `contentDescription = null` note at its call site below) and carries no
 * user-facing string, so it needs no localization entry either.
 */
internal const val detailRowCaretTestTag = "DetailRowCaret"

/**
 * A label/value row for a detail screen's fields card (D6, Slice 5 design):
 * an optional 36x36dp [leading] tile, a label/value column, and an optional
 * [trailing] hint — divided from the next row in its group by an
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
 * [onClick] `null` (the default) renders a read-only row that states a fact,
 * matching every caller that shipped before this parameter existed —
 * byte-identical output, same precedent as `EntryRow`/`AccountCard`'s own
 * defaulted `onClick`. Non-null makes the whole row tappable (press feedback
 * via the platform's default clickable indication, mirroring
 * `EntryRow`/`AccountCard`) and appends a trailing caret glyph after
 * [trailing], signalling "opens a picker" the way this app's own edit-mode
 * reference screen shows account/category/date rows.
 */
@Composable
fun DetailRow(
    label: String,
    value: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val labelStyle = typography.caption.copy(fontSize = detailRowLabelSize, fontWeight = FontWeight.SemiBold, color = colors.onSurface3)
    val valueStyle = typography.body.copy(fontSize = detailRowValueSize, fontWeight = FontWeight.SemiBold)

    var rowModifier: Modifier = Modifier
    if (onClick != null) {
        rowModifier = rowModifier.clickable(onClick = onClick)
    }
    rowModifier = rowModifier.padding(vertical = spacing.sm)

    Column(modifier = modifier) {
        Row(
            modifier = rowModifier,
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

            if (onClick != null) {
                // Decorative: the row's own clickable semantics already
                // announce "tappable" to a screen reader, so a description
                // here would repeat that fact rather than add one — same
                // rule NoMoneyIcon documents for EntryRow's icon slot. Not a
                // NoMoneySemanticIcons entry: that object names FINANCIAL
                // meaning (income/expense/transfer/...), and a "this row
                // opens a picker" glyph is a structural affordance, not a
                // domain one.
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.CaretRight,
                    contentDescription = null,
                    tint = colors.onSurface3,
                    modifier = Modifier.testTag(detailRowCaretTestTag),
                )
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
    NoMoneyTheme(darkTheme = false) {
        DetailRow(label = "Cuenta", value = "Banco Principal")
    }
}

@Preview
@Composable
private fun DetailRowSingleDarkPreview() {
    NoMoneyTheme(darkTheme = true) {
        DetailRow(label = "Cuenta", value = "Banco Principal")
    }
}

@Preview
@Composable
private fun DetailRowWithLeadingAndTrailingLightPreview() {
    NoMoneyTheme(darkTheme = false) {
        DetailRow(
            label = "Categoría",
            value = "Comida",
            leading = {
                NoMoneyIcon(
                    icon = NoMoneySemanticIcons.expense,
                    contentDescription = null,
                    tint = NoMoneyTheme.semanticColors.expense.fg,
                )
            },
            trailing = { BasicText(text = "50%", style = NoMoneyTheme.typography.caption) },
            showDivider = false,
        )
    }
}

@Preview
@Composable
private fun DetailRowWithLeadingAndTrailingDarkPreview() {
    NoMoneyTheme(darkTheme = true) {
        DetailRow(
            label = "Categoría",
            value = "Comida",
            leading = {
                NoMoneyIcon(
                    icon = NoMoneySemanticIcons.expense,
                    contentDescription = null,
                    tint = NoMoneyTheme.semanticColors.expense.fg,
                )
            },
            trailing = { BasicText(text = "50%", style = NoMoneyTheme.typography.caption) },
            showDivider = false,
        )
    }
}

@Preview
@Composable
private fun DetailRowClickableLightPreview() {
    NoMoneyTheme(darkTheme = false) {
        DetailRow(
            label = "Cuenta",
            value = "Banco Principal",
            leading = {
                NoMoneyIcon(
                    icon = NoMoneySemanticIcons.transfer,
                    contentDescription = null,
                    tint = NoMoneyTheme.semanticColors.transfer.fg,
                )
            },
            showDivider = false,
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun DetailRowClickableDarkPreview() {
    NoMoneyTheme(darkTheme = true) {
        DetailRow(
            label = "Cuenta",
            value = "Banco Principal",
            leading = {
                NoMoneyIcon(
                    icon = NoMoneySemanticIcons.transfer,
                    contentDescription = null,
                    tint = NoMoneyTheme.semanticColors.transfer.fg,
                )
            },
            showDivider = false,
            onClick = {},
        )
    }
}
