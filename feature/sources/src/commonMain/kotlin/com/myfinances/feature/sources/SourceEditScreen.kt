package com.myfinances.feature.sources

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowsSplit
import com.adamglin.phosphoricons.regular.WarningCircle
import com.myfinances.designsystem.dimension.infoRowIconSize
import com.myfinances.designsystem.dimension.infoRowIconTileSize
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.color.entitySwatchFor
import com.myfinances.designsystem.color.entitySwatches
import com.myfinances.designsystem.icon.EntityIcon
import com.myfinances.designsystem.icon.entityIconFor
import com.myfinances.designsystem.icon.incomeSourcePickerIcons
import com.myfinances.designsystem.shape.continuousRoundedShape
import com.myfinances.ui.card.GroupedCard
import com.myfinances.ui.field.BiyuyoTextField
import com.myfinances.ui.form.BannerTone
import com.myfinances.ui.form.EntityPreviewRow
import com.myfinances.ui.form.FormBanner
import com.myfinances.ui.form.FormSectionLabel
import com.myfinances.ui.form.FormTopBar
import com.myfinances.ui.form.IconPickerGrid
import com.myfinances.ui.form.PinnedSaveBar
import com.myfinances.ui.form.SwatchPickerRow
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.toggle.BiyuyoSwitch

/** Identifies the toggle for a test to find without relying on user-facing text. */
internal const val separateContextSwitchTestTag = "SourceEditSeparateContextSwitch"

/**
 * The toggle card's corner radius, measured from the reference at 20. Not a
 * token: this card is its only call site, and no radius token is 20, so it
 * stays a private calibrated value until a second surface wants it, the same
 * precedent `BiyuyoRadii.card` set by keeping the reference's 26 rather than
 * rounding to the nearest step. It still curves like every token shape.
 */
private val separateContextCardRadius: Dp = 20.dp

/**
 * The income source create/edit form — the same skeleton `CategoryEditScreen` draws
 * (top bar, live preview, name, icon, colour) minus the system banner and parent row
 * neither concept applies here, plus the "Contexto separado" card the reference adds
 * at the END of the form.
 *
 * Section order is NOT this screen's to choose (AGENTS.md rule 12 — the screen wins):
 * live preview, name, icon picker, colour picker, then the toggle card, exactly as
 * `FuenteIngresoEdit.dc.html` lays it out.
 */
@Composable
fun SourceEditScreen(
    state: SourceEditUiState,
    onNameChange: (String) -> Unit,
    onIconSelect: (EntityIcon) -> Unit,
    onColorSelect: (EntitySwatch) -> Unit,
    onSeparateContextChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val motion = BiyuyoTheme.motion
    val swatch = entitySwatchFor(state.colorKey) ?: entitySwatches.first()
    val title = when (state.mode) {
        SourceEditMode.Create -> SourceEditLabels.TITLE_CREATE
        SourceEditMode.Edit -> SourceEditLabels.TITLE_EDIT
    }

    Column(modifier = modifier.fillMaxSize()) {
        FormTopBar(
            title = title,
            onClose = onClose,
            closeContentDescription = SourceEditLabels.CLOSE_DESCRIPTION,
            onSave = onSave,
            saveEnabled = state.canSave,
            saveContentDescription = SourceEditLabels.SAVE_DESCRIPTION,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(top = spacing.xs, bottom = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            EntityPreviewRow(
                icon = entityIconFor(state.iconKey),
                swatch = swatch,
                name = state.name,
                caption = SourceEditLabels.PREVIEW_SUBTITLE,
                placeholder = SourceEditLabels.PREVIEW_PLACEHOLDER,
            )

            // The refusal arrives because of something the user just did,
            // which is exactly the transition the motion rule is about. The
            // last message is held past the banner's exit so the text does
            // not vanish a frame before the box it sits in.
            val lastRefusal = remember { mutableStateOf(state.refusalMessage) }
            LaunchedEffect(state.refusalMessage) {
                if (state.refusalMessage != null) lastRefusal.value = state.refusalMessage
            }
            AnimatedVisibility(
                visible = state.refusalMessage != null,
                enter = fadeIn(tween(motion.standard, easing = motion.enter)),
                exit = fadeOut(tween(motion.quick, easing = motion.exit)),
            ) {
                FormBanner(
                    icon = PhosphorIcons.Regular.WarningCircle,
                    text = lastRefusal.value.orEmpty(),
                    tone = BannerTone.Caution,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                FormSectionLabel(SourceEditLabels.NAME_SECTION)
                BiyuyoTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = SourceEditLabels.NAME_SECTION,
                    placeholder = SourceEditLabels.NAME_PLACEHOLDER,
                    showLabel = false,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                FormSectionLabel(SourceEditLabels.ICON_SECTION)
                IconPickerGrid(
                    icons = incomeSourcePickerIcons,
                    selectedKey = state.iconKey,
                    onSelect = onIconSelect,
                    selectedTint = swatch,
                    nameFor = { it.key },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                FormSectionLabel(SourceEditLabels.COLOR_SECTION)
                SwatchPickerRow(
                    swatches = entitySwatches,
                    selectedKey = state.colorKey,
                    onSelect = onColorSelect,
                    nameFor = { it.key },
                )
            }

            SeparateContextCard(
                checked = state.isSeparateContext,
                description = SourceEditLabels.separateContextDescription(state),
                onCheckedChange = onSeparateContextChange,
            )
        }

        PinnedSaveBar(
            label = SourceEditLabels.SAVE_LABEL,
            onSave = onSave,
            enabled = state.canSave,
        )
    }
}

/**
 * The "Contexto separado" card: a header row (glyph, title, switch) and a description
 * line beneath it, whose copy [description] already carries the has-movements decision —
 * this composable only draws whatever it is given.
 */
@Composable
private fun SeparateContextCard(
    checked: Boolean,
    description: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val motion = BiyuyoTheme.motion

    GroupedCard(shape = continuousRoundedShape(separateContextCardRadius)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            // The reference seats this glyph in a 36 box, the same slot an info
            // row gives its icon, so the title lines up with other toggle rows.
            Box(modifier = Modifier.size(infoRowIconTileSize), contentAlignment = Alignment.Center) {
                BiyuyoIcon(
                    icon = PhosphorIcons.Regular.ArrowsSplit,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    size = infoRowIconSize,
                )
            }
            BasicText(
                text = SourceEditLabels.SEPARATE_CONTEXT_TITLE,
                modifier = Modifier.weight(1f),
                style = typography.bodyStrong.copy(color = colors.onSurface),
            )
            BiyuyoSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(separateContextSwitchTestTag),
            )
        }
        // The copy changes because the user just flipped the switch above it,
        // so the swap fades rather than snapping; keyed on the text itself,
        // so a recomposition that keeps the same copy replays nothing.
        AnimatedContent(
            targetState = description,
            modifier = Modifier.padding(top = spacing.xs),
            label = "separateContextDescription",
            transitionSpec = {
                fadeIn(tween(motion.standard, easing = motion.enter))
                    .togetherWith(fadeOut(tween(motion.standard, easing = motion.exit)))
            },
        ) { shownDescription ->
            BasicText(
                text = shownDescription,
                style = typography.caption.copy(color = colors.onSurface3),
            )
        }
    }
}
