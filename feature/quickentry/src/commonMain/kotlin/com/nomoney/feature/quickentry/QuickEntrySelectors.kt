package com.nomoney.feature.quickentry

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.MagnifyingGlass
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.icon.NoMoneyIcon

@Composable
internal fun QuickEntrySelectorToggle(
    label: String,
    value: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    val style = LocalSurfaceStyle.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(
            durationMillis = motion.quick,
            easing = if (expanded) motion.enter else motion.exit,
        ),
        label = "selectorChevron",
    )

    Row(
        modifier = modifier
            .clip(NoMoneyTheme.shapes.formCard)
            .then(
                style.surfaceModifier(
                    NoMoneyTheme.shapes.formCard,
                    if (expanded) SurfaceRole.Selection else SurfaceRole.Card,
                ),
            )
            .clickable(role = Role.DropdownList, onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (expanded) {
                    Box(modifier = Modifier.size(spacing.xs).background(colors.primary, CircleShape))
                }
                BasicText(
                    text = label,
                    style = typography.monoLabel.copy(
                        color = if (expanded) colors.primary else colors.onSurfaceVariant,
                    ),
                    maxLines = 1,
                )
            }
            BasicText(
                text = value,
                style = typography.bodyStrong.copy(color = colors.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NoMoneyIcon(
            icon = PhosphorIcons.Regular.CaretDown,
            contentDescription = null,
            tint = if (expanded) colors.primary else colors.onSurfaceVariant,
            size = spacing.lg,
            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

/** Max height for inline QuickEntry dropdown panels so the keypad stays reachable. */
private val quickEntryDropdownMaxHeight: Dp = 220.dp

@Composable
internal fun QuickEntryDropdownPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    searchContentDescription: String,
    emptyText: String,
    isEmpty: Boolean,
    trailingHeaderActionLabel: String? = null,
    onTrailingHeaderAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoMoneyTheme.shapes.formCard)
            .then(style.surfaceModifier(NoMoneyTheme.shapes.formCard, SurfaceRole.Card))
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .background(colors.surfaceVariant, NoMoneyTheme.shapes.pill)
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.MagnifyingGlass,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    size = spacing.lg,
                )
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(colors.primary),
                    textStyle = typography.body.copy(color = colors.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = searchContentDescription },
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            BasicText(
                                text = searchPlaceholder,
                                style = typography.body.copy(color = colors.onSurface3),
                            )
                        }
                        inner()
                    },
                )
            }
            if (trailingHeaderActionLabel != null && onTrailingHeaderAction != null) {
                BasicText(
                    text = trailingHeaderActionLabel,
                    modifier = Modifier
                        .clickable(onClick = onTrailingHeaderAction)
                        .padding(horizontal = spacing.xs, vertical = spacing.xs),
                    style = typography.monoLabel.copy(color = colors.primary),
                )
            }
        }

        NothingDottedHorizontalDivider()

        if (isEmpty) {
            BasicText(
                text = emptyText,
                modifier = Modifier.padding(vertical = spacing.sm),
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = quickEntryDropdownMaxHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun QuickEntryDropdownOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingPrefix: String? = null,
    trailingMeta: String? = null,
    indented: Boolean = false,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) spacing.md else 0.dp)
            .clip(NoMoneyTheme.shapes.pill)
            .background(if (selected) colors.surface3 else colors.surface, NoMoneyTheme.shapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingPrefix != null) {
                BasicText(
                    text = leadingPrefix,
                    style = typography.caption.copy(color = colors.onSurfaceVariant),
                )
            }
            BasicText(
                text = title,
                style = typography.bodyStrong.copy(
                    color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (trailingMeta != null) {
                BasicText(
                    text = trailingMeta,
                    style = typography.monoLabel.copy(color = colors.onSurface3),
                )
            }
            if (selected) {
                Box(modifier = Modifier.size(spacing.sm).background(colors.primary, CircleShape))
            }
        }
    }
}
