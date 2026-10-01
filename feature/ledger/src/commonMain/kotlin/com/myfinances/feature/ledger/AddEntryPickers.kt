package com.myfinances.feature.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Minus
import com.adamglin.phosphoricons.regular.SealPercent
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.entityIconFor
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryCategoryOption
import com.myfinances.reporting.domain.EntrySourceOption
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.field.BiyuyoTextField
import com.myfinances.ui.modal.BiyuyoBottomSheet
import com.myfinances.ui.modal.SheetOptionRow

/**
 * Which picker is open on the form, if any. Local to the screen: it is a view of the form, not part
 * of what the user is entering, so it does not belong on the view model.
 */
internal enum class AddEntrySheet {
    Account,
    Category,
    Source,
    Payee,
    Note,
}

/**
 * The pickers below stay private to this feature on purpose: this form is their only caller, so
 * promoting them to the kit now would freeze a shape nobody else has asked for yet. They are
 * built from the kit's own sheet and option row, and flatten every fill inside the sheet to the
 * solid tier because the sheet itself already is the glass surface.
 */
@Composable
private fun PickerSheet(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = BiyuyoTheme.spacing
    BiyuyoBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            BasicText(
                text = title,
                modifier = Modifier.padding(bottom = spacing.xs),
                style = BiyuyoTheme.typography.title.copy(color = BiyuyoTheme.colors.onSurface),
            )
            content()
        }
    }
}

/** The mark that tells the picked option from the rest: a check for it, a caret for the others. */
private fun trailingIcon(selected: Boolean): ImageVector = if (selected) PhosphorIcons.Regular.Check else PhosphorIcons.Regular.CaretRight

@Composable
internal fun AccountPickerSheet(
    visible: Boolean,
    accounts: List<EntryAccountOption>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    PickerSheet(visible = visible, title = AddEntryLabels.ACCOUNT_LABEL, onDismiss = onDismiss) {
        accounts.filterNot { it.isArchived }.forEach { account ->
            SheetOptionRow(
                icon = PhosphorIcons.Regular.Bank,
                title = account.name,
                description = AddEntryLabels.balance(account),
                trailingIcon = trailingIcon(account.id == selectedId),
                onClick = { onSelect(account.id) },
            )
        }
    }
}

/** [categories] is already narrowed to the ones that fit the entry type; archived ones are dropped here. */
@Composable
internal fun CategoryPickerSheet(
    visible: Boolean,
    categories: List<EntryCategoryOption>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    PickerSheet(visible = visible, title = AddEntryLabels.CATEGORY_LABEL, onDismiss = onDismiss) {
        SheetOptionRow(
            icon = PhosphorIcons.Regular.Minus,
            title = AddEntryLabels.NO_CATEGORY_VALUE,
            description = AddEntryLabels.CLEAR_OPTION_DESCRIPTION,
            trailingIcon = trailingIcon(selectedId == null),
            onClick = { onSelect(null) },
        )
        categories.filterNot { it.isArchived }.forEach { category ->
            SheetOptionRow(
                icon = entityIconFor(category.icon),
                title = AddEntryLabels.categoryPath(category),
                description = AddEntryLabels.categoryKindLabel(category.kind),
                trailingIcon = trailingIcon(category.id == selectedId),
                onClick = { onSelect(category.id) },
            )
        }
    }
}

@Composable
internal fun SourcePickerSheet(
    visible: Boolean,
    sources: List<EntrySourceOption>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    PickerSheet(visible = visible, title = AddEntryLabels.SOURCE_LABEL, onDismiss = onDismiss) {
        SheetOptionRow(
            icon = PhosphorIcons.Regular.Minus,
            title = AddEntryLabels.NO_SOURCE_OPTION,
            description = AddEntryLabels.CLEAR_OPTION_DESCRIPTION,
            trailingIcon = trailingIcon(selectedId == null),
            onClick = { onSelect(null) },
        )
        sources.filterNot { it.isArchived }.forEach { source ->
            SheetOptionRow(
                icon = PhosphorIcons.Regular.SealPercent,
                title = source.name,
                description = AddEntryLabels.sourceHint(source) ?: AddEntryLabels.MAIN_CONTEXT_DESCRIPTION,
                trailingIcon = trailingIcon(source.id == selectedId),
                onClick = { onSelect(source.id) },
            )
        }
    }
}

/**
 * Free text for the payee and the note. What is typed stays inside the sheet until [onConfirm]
 * hands it over, so dismissing the sheet leaves the form exactly as it was.
 */
@Composable
internal fun TextEntrySheet(
    visible: Boolean,
    title: String,
    value: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    PickerSheet(visible = visible, title = title, onDismiss = onDismiss) {
        // Inside the sheet's content on purpose: it is composed only while the sheet is shown, so
        // every opening starts from the committed value instead of from an abandoned draft.
        var text by remember(value) { mutableStateOf(value) }
        BiyuyoTextField(
            value = text,
            onValueChange = { text = it },
            label = title,
            showLabel = false,
            style = SolidSurfaceStyle,
        )
        FilledButton(
            label = AddEntryLabels.TEXT_SHEET_CONFIRM,
            onClick = { onConfirm(text) },
            style = SolidSurfaceStyle,
            modifier = Modifier.fillMaxWidth().padding(top = BiyuyoTheme.spacing.sm),
        )
    }
}
