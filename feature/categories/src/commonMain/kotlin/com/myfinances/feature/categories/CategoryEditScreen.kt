package com.myfinances.feature.categories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.LockSimple
import com.adamglin.phosphoricons.regular.TreeStructure
import com.adamglin.phosphoricons.regular.WarningCircle
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.color.entitySwatchFor
import com.myfinances.designsystem.color.entitySwatches
import com.myfinances.designsystem.icon.EntityIcon
import com.myfinances.designsystem.icon.categoryPickerIcons
import com.myfinances.designsystem.icon.entityIconFor
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.ui.form.BannerTone
import com.myfinances.ui.form.EntityPreviewRow
import com.myfinances.ui.form.FormBanner
import com.myfinances.ui.form.FormSectionLabel
import com.myfinances.ui.form.FormTopBar
import com.myfinances.ui.form.IconPickerGrid
import com.myfinances.ui.form.PinnedSaveBar
import com.myfinances.ui.form.SwatchPickerRow
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.modal.BiyuyoBottomSheet
import com.myfinances.ui.field.BiyuyoTextField

/**
 * The parent field reads a step heavier than the body text around it: it is a
 * VALUE the user chose, sitting in a box among labels that only describe. No
 * token carries this — `typography.label` is the right weight at the wrong
 * size (13 against body's 15), and taking the size from one token and the
 * weight from another is what a calibration is.
 */
private val parentValueWeight: FontWeight = FontWeight.SemiBold

/**
 * The parent sheet's own heading, one step heavier again so it separates from
 * the options under it without taking `typography.title`'s 20sp, which in a
 * sheet this short reads as a second screen title.
 */
private val sheetTitleWeight: FontWeight = FontWeight.Bold

/**
 * The parent row's own leading and trailing glyphs — one step down from the
 * icon grid's cells beside them, so the field reads as a field rather than as
 * another picker. Two tokens already carry 19, and neither is this: one is
 * measured against a 36 tile and the other against an 18 leader column, while
 * this one is measured against the row's own 15sp text. Sharing either would
 * move this glyph the next time an unrelated surface moved.
 */
private val parentRowGlyphSize: Dp = 19.dp

/**
 * The category create/edit form — dumb, a pure function of [state] plus
 * callbacks, exactly like every other screen in this module.
 *
 * The swatch is resolved ONCE, here, and handed to every consumer that needs
 * it (the preview, the icon grid's selected-cell tint, the colour row's own
 * selection) — never re-resolved per consumer, which is what keeps the icon
 * grid's tint reading the CURRENTLY selected colour rather than whatever
 * colour was active when its own icon was picked.
 */
@Composable
fun CategoryEditScreen(
    state: CategoryEditUiState,
    onNameChange: (String) -> Unit,
    onIconSelect: (EntityIcon) -> Unit,
    onColorSelect: (EntitySwatch) -> Unit,
    onParentRowClick: () -> Unit,
    onParentSelect: (String?) -> Unit,
    onDismissParentPicker: () -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val motion = BiyuyoTheme.motion
    val swatch = entitySwatchFor(state.colorKey) ?: entitySwatches.first()
    val title = when (state.mode) {
        CategoryEditMode.Create -> CategoryEditLabels.TITLE_CREATE
        CategoryEditMode.Edit -> CategoryEditLabels.TITLE_EDIT
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            FormTopBar(
                title = title,
                onClose = onClose,
                closeContentDescription = CategoryEditLabels.CLOSE_DESCRIPTION,
                onSave = onSave,
                saveEnabled = state.canSave,
                saveContentDescription = CategoryEditLabels.SAVE_DESCRIPTION,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.lg)
                    .padding(top = spacing.xs, bottom = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                // The banner comes before the preview, as the reference has it:
                // it explains why two of the fields below refuse to move, so a
                // reader who meets it after the preview has already tried one.
                AnimatedVisibility(
                    visible = state.isSystem,
                    enter = fadeIn(tween(motion.standard, easing = motion.enter)),
                    exit = fadeOut(tween(motion.quick, easing = motion.exit)),
                ) {
                    FormBanner(icon = PhosphorIcons.Regular.LockSimple, text = CategoryEditLabels.SYSTEM_BANNER_BODY)
                }

                EntityPreviewRow(
                    icon = entityIconFor(state.iconKey),
                    swatch = swatch,
                    name = state.name,
                    caption = CategoryEditLabels.PREVIEW_SUBTITLE,
                    placeholder = CategoryEditLabels.PREVIEW_PLACEHOLDER,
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
                    FormSectionLabel(CategoryEditLabels.NAME_SECTION)
                    Box {
                        BiyuyoTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            label = CategoryEditLabels.NAME_SECTION,
                            placeholder = CategoryEditLabels.NAME_PLACEHOLDER,
                            showLabel = false,
                            // Refuses the keystroke rather than discarding it
                            // afterwards: a field that takes focus, shows a
                            // caret and then throws the typing away reads as
                            // the app being broken, not as the field being
                            // locked.
                            readOnly = state.isSystem,
                        )
                        if (state.isSystem) {
                            BiyuyoIcon(
                                icon = PhosphorIcons.Regular.LockSimple,
                                contentDescription = CategoryEditLabels.NAME_LOCKED_DESCRIPTION,
                                tint = BiyuyoTheme.colors.onSurface3,
                                size = parentRowGlyphSize,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = spacing.md),
                            )
                        }
                    }
                }

                // Where the reference puts it: with the name, above both
                // pickers. The two locked fields of a system category then sit
                // together under the banner that explains them, instead of one
                // being stranded past two screens of swatches.
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    FormSectionLabel(CategoryEditLabels.PARENT_SECTION)
                    ParentSelectorRow(
                        label = state.parentName ?: CategoryEditLabels.PARENT_DEFAULT_LABEL,
                        isSystem = state.isSystem,
                        onClick = onParentRowClick,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    FormSectionLabel(CategoryEditLabels.ICON_SECTION)
                    IconPickerGrid(
                        icons = categoryPickerIcons,
                        selectedKey = state.iconKey,
                        onSelect = onIconSelect,
                        selectedTint = swatch,
                        nameFor = { CategoryEditLabels.iconName(it.key) },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    FormSectionLabel(CategoryEditLabels.COLOR_SECTION)
                    SwatchPickerRow(
                        swatches = entitySwatches,
                        selectedKey = state.colorKey,
                        onSelect = onColorSelect,
                        nameFor = { CategoryEditLabels.colorName(it.key) },
                    )
                }
            }

            PinnedSaveBar(
                label = CategoryEditLabels.SAVE_LABEL,
                onSave = onSave,
                enabled = state.canSave,
            )
        }

        ParentPickerSheet(
            visible = state.isParentPickerVisible,
            options = state.parentOptions,
            onSelect = onParentSelect,
            onDismiss = onDismissParentPicker,
        )
    }
}

/**
 * The parent field: a `tree-structure` glyph, the current value, and either a
 * caret (editable) or a lock (system) trailing it — with a helper line under
 * the box only in the locked case, per the reference.
 */
@Composable
private fun ParentSelectorRow(
    label: String,
    isSystem: Boolean,
    onClick: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // The ambient tier draws it, the same way `BiyuyoTextField`
                // beside it does — hand-painting a surface here would keep this
                // one row solid while every field around it went to glass.
                .then(LocalSurfaceStyle.current.surfaceModifier(BiyuyoTheme.shapes.input, SurfaceRole.Card))
                .clickable(enabled = !isSystem, onClick = onClick)
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            BiyuyoIcon(
                icon = PhosphorIcons.Regular.TreeStructure,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                size = parentRowGlyphSize,
            )
            BasicText(
                text = label,
                modifier = Modifier.weight(1f),
                style = typography.body.copy(color = colors.onSurface, fontWeight = parentValueWeight),
            )
            BiyuyoIcon(
                icon = if (isSystem) PhosphorIcons.Regular.LockSimple else PhosphorIcons.Regular.CaretRight,
                contentDescription = if (isSystem) {
                    CategoryEditLabels.PARENT_LOCKED_DESCRIPTION
                } else {
                    CategoryEditLabels.PARENT_EDITABLE_DESCRIPTION
                },
                tint = colors.onSurface3,
                size = parentRowGlyphSize,
            )
        }
        if (isSystem) {
            BasicText(
                text = CategoryEditLabels.PARENT_LOCKED_HELPER,
                style = typography.caption.copy(color = colors.onSurface3),
            )
        }
    }
}

/**
 * The parent picker, a private overlay rather than a navigation destination —
 * the same shape [CategoriesDialog]'s own sheets already take, and what keeps
 * a refused reparent reachable through the composed tree in a test.
 */
@Composable
private fun ParentPickerSheet(
    visible: Boolean,
    options: List<CategoryParentOptionUiState>,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    BiyuyoBottomSheet(visible = visible, onDismiss = onDismiss) {
        BasicText(
            text = CategoryEditLabels.PARENT_PICKER_TITLE,
            modifier = Modifier.padding(bottom = spacing.xs),
            style = typography.body.copy(color = colors.onSurface, fontWeight = sheetTitleWeight),
        )
        ParentOptionRow(name = CategoryEditLabels.PARENT_DEFAULT_LABEL, onClick = { onSelect(null) })
        options.forEach { option ->
            ParentOptionRow(name = option.name, onClick = { onSelect(option.id) })
        }
    }
}

@Composable
private fun ParentOptionRow(name: String, onClick: () -> Unit) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    BasicText(
        text = name,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = spacing.sm),
        style = typography.body.copy(color = colors.onSurface),
    )
}
