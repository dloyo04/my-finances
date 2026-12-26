package com.nomoney.ui.chip

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.NoMoneyOpacity
import com.nomoney.designsystem.dimension.minimumTouchTargetSize
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.icon.NoMoneyIcon

/** A single subtle surface lets the background matrix remain visible behind long lists. */
private const val selectionPanelOpacity = 0.40f
/** Bound long account lists to the same height as the inline picker. */
private val pixelSelectionListMaxHeight = 220.dp

@Composable
fun PixelIndicator(selected: Boolean, modifier: Modifier = Modifier, hideInactive: Boolean = false) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val motion = NoMoneyTheme.motion
    val progress by animateFloatAsState(
        if (selected) 1f else 0f,
        tween(motion.quick, easing = if (selected) motion.enter else motion.exit),
        label = "pixel selection",
    )
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(spacing.xs / 2)) {
        repeat(3) { index ->
            val strength = (progress * 1.5f - index * 0.25f).coerceIn(0f, 1f)
            val ink = lerp(colors.onSurface3, colors.primary, strength)
            Box(Modifier.size(spacing.xs).background(ink.copy(alpha = if (hideInactive) strength else 1f)))
        }
    }
}

/** Single surface around a collection of related choices, not a pill around each row. */
@Composable
fun PixelSelectionList(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(NoMoneyTheme.shapes.formCard)
            .background(NoMoneyTheme.colors.surfaceVariant.copy(alpha = selectionPanelOpacity))
            .heightIn(max = pixelSelectionListMaxHeight)
            .verticalScroll(rememberScrollState())
            .padding(NoMoneyTheme.spacing.xs),
        content = content,
    )
}

private fun Modifier.pixelSelection(selected: Boolean, enabled: Boolean, multiple: Boolean, onClick: () -> Unit): Modifier =
    if (multiple) toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onClick() })
    else selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)

@Composable
fun PixelSelectionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    multiple: Boolean = false,
    leadingPrefix: String? = null,
    trailingMeta: String? = null,
    indented: Boolean = false,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = minimumTouchTargetSize)
                .alpha(if (enabled) 1f else NoMoneyOpacity.disabled)
                .clip(NoMoneyTheme.shapes.input)
                .pixelSelection(selected, enabled, multiple, onClick)
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelIndicator(selected)
            Row(
                Modifier.weight(1f).padding(start = if (indented) spacing.sm else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingPrefix != null) BasicText(leadingPrefix, style = typography.caption.copy(color = colors.onSurfaceVariant))
                BasicText(title, style = typography.bodyStrong.copy(color = colors.onSurface),
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (trailingMeta != null) BasicText(trailingMeta, style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        }
        NothingDottedHorizontalDivider(modifier = Modifier.padding(horizontal = spacing.md),
            color = colors.onSurfaceVariant.copy(alpha = selectionPanelOpacity))
    }
}

/** Stacked dots keep narrow currency rows readable even for four-letter codes. */
@Composable
fun PixelCurrencyChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    Column(
        modifier.alpha(if (enabled) 1f else NoMoneyOpacity.disabled)
            .clip(NoMoneyTheme.shapes.pill)
            .pixelSelection(selected, enabled, multiple = false, onClick = onClick)
            .padding(vertical = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        BasicText(
            label,
            style = NoMoneyTheme.typography.monoLabel.copy(
                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        PixelIndicator(selected)
    }
}

@Composable
fun PixelChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    multiple: Boolean = false,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    Row(
        modifier.alpha(if (enabled) 1f else NoMoneyOpacity.disabled)
            .clip(NoMoneyTheme.shapes.pill)
            .pixelSelection(selected, enabled, multiple, onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelIndicator(selected)
        BasicText(label, style = NoMoneyTheme.typography.caption.copy(color = if (selected) colors.onSurface else colors.onSurfaceVariant),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Keeps the existing compact toolbar glyph size; action labels retain their own meaning. */
private val compactActionIconSize = 14.dp

@Composable
fun PixelActionChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    Column(
        modifier.alpha(if (enabled) 1f else NoMoneyOpacity.disabled)
            .clip(NoMoneyTheme.shapes.pill)
            .semantics { if (highlighted) stateDescription = "Configurado" }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs / 2),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) NoMoneyIcon(icon, contentDescription = null, tint = colors.onSurfaceVariant, size = compactActionIconSize)
            BasicText(label, style = NoMoneyTheme.typography.caption.copy(color = if (highlighted) colors.onSurface else colors.onSurfaceVariant), maxLines = 1)
        }
        PixelIndicator(highlighted, hideInactive = true)
    }
}
