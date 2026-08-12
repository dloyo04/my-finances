package com.myfinances.feature.ledger

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CheckCircle
import com.adamglin.phosphoricons.regular.X
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.ledger.domain.EntryType
import com.myfinances.reporting.domain.AccountOption
import com.myfinances.reporting.domain.CategoryOption
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.detail.DetailRow
import com.myfinances.ui.field.BiyuyoTextField
import com.myfinances.ui.icon.BiyuyoIcon
import kotlin.time.Instant

/**
 * The picker panel's divider thickness — same calibrated value as `DetailRow`'s own
 * `detailRowDividerThickness` (`core/ui`'s private constant for the identical `outline-soft`
 * hairline), transcribed here because that constant is `internal` to a different module.
 */
private val pickerDividerThickness = 1.dp

/**
 * The Edit Transaction form. Dumb — a pure function of [state] and its callbacks, with no
 * ViewModel or Koin lookup inside it (the container half is [EditTransactionRoute]), same
 * container/presentational split [TransactionDetailScreen] already uses.
 *
 * [onCloseAttempt] is invoked on every tap of the top bar's close icon regardless of dirty state
 * (design D6) — this screen never decides whether to navigate away or show the discard dialog on
 * its own; [EditTransactionRoute] owns that branch since only it can see [EditTransactionUiState
 * .Editing.isDirty] against the live ViewModel. [state]'s own `showDiscardConfirm` is what actually
 * renders [DiscardConfirmDialog].
 *
 * Split-allocation editing (design WU6b) is deliberately not built here: an entry already split
 * across categories renders a non-clickable placeholder row instead of a picker, so this PR never
 * silently discards or corrupts allocations it cannot yet edit (see [CategoryPickerRow]).
 */
@Composable
fun EditTransactionScreen(
    state: EditTransactionUiState,
    onAmountChange: (String) -> Unit,
    onAccountSelect: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onPayeeChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDateSelect: (Instant) -> Unit,
    onSave: () -> Unit,
    onCloseAttempt: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        EditTransactionTopBar(
            onClose = onCloseAttempt,
            onSave = onSave,
            showSaveAffordance = (state as? EditTransactionUiState.Editing)?.validation?.isValid == true,
        )
        when (state) {
            // Momentary states, same "not a spinner" reasoning `TransactionDetailScreen.Loading`
            // documents: Loading is one database read, and Saved is immediately replaced by
            // EditTransactionRoute popping the back stack (design D11) — neither is on screen
            // long enough to need its own body.
            EditTransactionUiState.Loading, EditTransactionUiState.Saved ->
                Box(modifier = Modifier.weight(1f).fillMaxWidth())
            is EditTransactionUiState.Editing -> EditTransactionForm(
                state = state,
                onAmountChange = onAmountChange,
                onAccountSelect = onAccountSelect,
                onCategorySelect = onCategorySelect,
                onPayeeChange = onPayeeChange,
                onNoteChange = onNoteChange,
                onDateSelect = onDateSelect,
                onSave = onSave,
                modifier = Modifier.weight(1f),
            )
            EditTransactionUiState.Failed -> EditTransactionFailedState(onRetry = onRetry, modifier = Modifier.weight(1f))
        }
    }

    if (state is EditTransactionUiState.Editing && state.showDiscardConfirm) {
        DiscardConfirmDialog(onConfirm = onConfirmDiscard, onDismiss = onDismissDiscard)
    }
}

/**
 * X close (never a back arrow — design D8's edit-route dock hide already signals this is a modal
 * form, not a pushed detail), title, and a conditional green check-circle save affordance —
 * mirrors `RecurrenteEdit.dc.html`'s own top bar (design "Design-reference gate" table). The
 * check-circle fades in/out via [BiyuyoTheme.motion] rather than snapping (Design Tokens §6 — a
 * user-triggered state change, since validity flips as the user types).
 */
@Composable
private fun EditTransactionTopBar(onClose: () -> Unit, onSave: () -> Unit, showSaveAffordance: Boolean, modifier: Modifier = Modifier) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val motionQuick = BiyuyoTheme.motion.quick
    val motionEnter = BiyuyoTheme.motion.enter
    val motionExit = BiyuyoTheme.motion.exit

    Row(
        modifier = modifier.fillMaxWidth().padding(spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.X,
            contentDescription = EditTransactionLabels.CLOSE_CONTENT_DESCRIPTION,
            tint = colors.onSurface,
            modifier = Modifier.clickable(onClick = onClose),
        )
        BasicText(
            text = EditTransactionLabels.TITLE,
            modifier = Modifier.weight(1f),
            style = typography.title.copy(color = colors.onSurface),
        )
        AnimatedVisibility(
            visible = showSaveAffordance,
            enter = fadeIn(tween(motionQuick, easing = motionEnter)),
            exit = fadeOut(tween(motionQuick, easing = motionExit)),
        ) {
            BiyuyoIcon(
                icon = PhosphorIcons.Regular.CheckCircle,
                contentDescription = EditTransactionLabels.SAVE_CONTENT_DESCRIPTION,
                tint = BiyuyoTheme.semanticColors.income.fg,
                modifier = Modifier.clickable(onClick = onSave),
            )
        }
    }
}

@Composable
private fun EditTransactionFailedState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = TransactionDetailLabels.FAILED_TITLE,
            style = typography.title.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        BasicText(
            text = TransactionDetailLabels.FAILED_MESSAGE,
            style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
        )
        FilledButton(label = DashboardLabels.RETRY, onClick = onRetry)
    }
}

/**
 * Scrollable: amount, fields card and payee/note fields routinely overflow a phone-height
 * viewport, same reasoning [TransactionDetailPopulatedState] already documents.
 */
@Composable
private fun EditTransactionForm(
    state: EditTransactionUiState.Editing,
    onAmountChange: (String) -> Unit,
    onAccountSelect: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onPayeeChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDateSelect: (Instant) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val form = state.form
    val openDatePicker = rememberDatePickerLauncher(onDateSelect)
    // The amount/allocations currency is the entry's own posting currency (design
    // TransactionEditValidation.of's own note) — resolved here from the selected account rather
    // than carried on the form state, since there is no currency picker to keep in sync with.
    val currency = state.accounts.firstOrNull { it.id == form.accountId }?.currency

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.lg)
            .padding(bottom = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        BiyuyoTextField(
            value = form.amountText,
            onValueChange = onAmountChange,
            label = currency?.let { EditTransactionLabels.amountLabel(it) } ?: EditTransactionLabels.AMOUNT_LABEL,
            keyboardType = KeyboardType.Decimal,
            isError = state.validation.amountProblem != null,
            supportingText = state.validation.amountProblem?.let { EditTransactionLabels.amountProblemMessage(it) },
        )

        EditTransactionFieldsCard(
            state = state,
            onAccountSelect = onAccountSelect,
            onCategorySelect = onCategorySelect,
            onOpenDatePicker = openDatePicker,
        )

        BiyuyoTextField(
            value = form.payee,
            onValueChange = onPayeeChange,
            label = TransactionDetailLabels.PAYEE_LABEL,
            placeholder = EditTransactionLabels.PAYEE_PLACEHOLDER,
        )

        BiyuyoTextField(
            value = form.note,
            onValueChange = onNoteChange,
            label = TransactionDetailLabels.NOTE_LABEL,
            placeholder = EditTransactionLabels.NOTE_PLACEHOLDER,
        )

        state.saveError?.let { error ->
            BasicText(
                text = EditTransactionLabels.saveErrorMessage(error),
                style = BiyuyoTheme.typography.caption.copy(color = BiyuyoTheme.semanticColors.destructive.fg),
            )
        }

        FilledButton(
            label = EditTransactionLabels.SAVE_BUTTON_LABEL,
            onClick = onSave,
            enabled = state.validation.isValid && !state.isSaving,
        )
    }
}

/**
 * Account, category (non-transfer only) and date rows — the same [DetailRow] shape
 * [TransactionDetailFieldsCard] uses for its read-only rows, now with [DetailRow.onClick] wired
 * per design D7/D12.
 */
@Composable
private fun EditTransactionFieldsCard(
    state: EditTransactionUiState.Editing,
    onAccountSelect: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onOpenDatePicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalSurfaceStyle.current
    val shape = BiyuyoTheme.shapes.card
    val spacing = BiyuyoTheme.spacing
    val form = state.form
    // A transfer's accounts are fixed by design D5 (EditTransferRequest carries no account ids at
    // all) — its account row states a fact rather than opening a picker, matching the Testing
    // Strategy's "transfer form shows account rows non-clickable" requirement.
    val isTransfer = state.entryType == EntryType.TRANSFER

    Column(
        modifier = modifier.fillMaxWidth().then(style.surfaceModifier(shape, SurfaceRole.Card)).padding(spacing.md),
    ) {
        AccountPickerRow(accounts = state.accounts, selectedId = form.accountId, clickable = !isTransfer, onSelect = onAccountSelect)

        // Transfers never carry a category (LedgerEntry.init forbids it) — no row at all, same
        // omission TransactionEditValidation.of already applies to allocation validation.
        if (!isTransfer) {
            CategoryPickerRow(
                categories = state.categories,
                selectedId = form.categoryId,
                allocationCount = form.allocations.size,
                onSelect = onCategorySelect,
            )
        }

        DetailRow(
            label = TransactionDetailLabels.DATE_LABEL,
            value = form.dateText,
            onClick = onOpenDatePicker,
            showDivider = false,
        )
    }
}

@Composable
private fun AccountPickerRow(
    accounts: List<AccountOption>,
    selectedId: String,
    clickable: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = accounts.firstOrNull { it.id == selectedId }

    Column(modifier = modifier) {
        DetailRow(
            label = TransactionDetailLabels.ACCOUNT_SINGLE_LABEL,
            value = selected?.let { TransactionDetailLabels.archivableValue(it.name, it.isArchived) } ?: EditTransactionLabels.UNKNOWN_ACCOUNT_VALUE,
            onClick = if (clickable) { { expanded = !expanded } } else null,
            showDivider = !expanded,
        )
        ExpandablePickerPanel(expanded = expanded) {
            PickerOptionsList(
                options = accounts.map { it.id to TransactionDetailLabels.archivableValue(it.name, it.isArchived) },
                selectedId = selectedId,
                onSelect = { id -> onSelect(id); expanded = false },
            )
        }
    }
}

/**
 * A category picker for the single-category path only. An entry with two or more
 * [AllocationDraft]s (a split already in progress) renders [EditTransactionLabels.splitPlaceholder]
 * as a non-clickable row instead — split editing is design WU6b's scope, not this one's.
 */
@Composable
private fun CategoryPickerRow(
    categories: List<CategoryOption>,
    selectedId: String?,
    allocationCount: Int,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (allocationCount > 0) {
        DetailRow(
            label = TransactionDetailLabels.CATEGORY_LABEL,
            value = EditTransactionLabels.splitPlaceholder(allocationCount),
            onClick = null,
            modifier = modifier,
        )
        return
    }

    var expanded by remember { mutableStateOf(false) }
    val selected = categories.firstOrNull { it.id == selectedId }

    Column(modifier = modifier) {
        DetailRow(
            label = TransactionDetailLabels.CATEGORY_LABEL,
            value = selected?.let { TransactionDetailLabels.archivableValue(it.name, it.isArchived) } ?: EditTransactionLabels.UNCATEGORIZED_VALUE,
            onClick = { expanded = !expanded },
            showDivider = !expanded,
        )
        ExpandablePickerPanel(expanded = expanded) {
            val options = buildList {
                add(null to EditTransactionLabels.UNCATEGORIZED_OPTION_LABEL)
                categories.forEach { add(it.id to TransactionDetailLabels.archivableValue(it.name, it.isArchived)) }
            }
            PickerOptionsList(options = options, selectedId = selectedId, onSelect = { id -> onSelect(id); expanded = false })
        }
    }
}

/**
 * Fades and grows/shrinks a picker's option panel via [BiyuyoTheme.motion] rather than the row
 * snapping content in and out (Design Tokens §6) — the same `AnimatedVisibility` shape
 * `feature/onboarding`'s own `AccountCurrencyField` expand/collapse row already establishes.
 */
@Composable
private fun ExpandablePickerPanel(expanded: Boolean, content: @Composable () -> Unit) {
    val motionQuick = BiyuyoTheme.motion.quick
    val motionEnter = BiyuyoTheme.motion.enter
    val motionExit = BiyuyoTheme.motion.exit

    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(tween(motionQuick, easing = motionEnter)) +
            expandVertically(animationSpec = tween(motionQuick, easing = motionEnter), expandFrom = Alignment.Top),
        exit = fadeOut(tween(motionQuick, easing = motionExit)) +
            shrinkVertically(animationSpec = tween(motionQuick, easing = motionExit), shrinkTowards = Alignment.Top),
    ) {
        content()
    }
}

/**
 * The picker's own option list — plain clickable text rows, not another [DetailRow]: a
 * selectable list item is a different shape (one value, no label) than a known field's
 * label/value pair, and no reusable list-item component exists in `core/ui` today to reuse
 * instead (Golden Rule 13 only requires reuse where an equivalent component already exists).
 */
@Composable
private fun <T> PickerOptionsList(options: List<Pair<T, String>>, selectedId: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography

    Column(modifier = modifier) {
        Column(modifier = Modifier.padding(start = spacing.md, bottom = spacing.sm)) {
            options.forEach { (id, label) ->
                BasicText(
                    text = label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(id) }
                        .padding(vertical = spacing.xs),
                    style = typography.body.copy(color = if (id == selectedId) colors.primary else colors.onSurface),
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(pickerDividerThickness).background(colors.outlineSoft))
    }
}

@Composable
private fun DiscardConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val style = LocalSurfaceStyle.current
    val shape = BiyuyoTheme.shapes.card

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(style.surfaceModifier(shape, SurfaceRole.Card))
                .padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            BasicText(text = EditTransactionLabels.DISCARD_TITLE, style = typography.title.copy(color = colors.onSurface))
            BasicText(text = EditTransactionLabels.DISCARD_MESSAGE, style = typography.body.copy(color = colors.onSurfaceVariant))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.End),
            ) {
                TextButton(label = EditTransactionLabels.DISCARD_CANCEL, onClick = onDismiss)
                FilledButton(label = EditTransactionLabels.DISCARD_CONFIRM, onClick = onConfirm)
            }
        }
    }
}
