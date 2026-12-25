package com.nomoney.feature.ledger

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ledger.domain.EntryType
import com.nomoney.money.CurrencyCode
import com.nomoney.reporting.domain.AccountOption
import com.nomoney.reporting.domain.CategoryOption
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.detail.DetailRow
import com.nomoney.ui.field.NoMoneyTextField
import com.nomoney.ui.icon.NoMoneyIcon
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
 * The split-allocation editor (design WU6b) renders whenever [TransactionEditFormState.allocations]
 * is non-empty: [SplitAllocationEditor]. An entry with a single category never populates
 * [TransactionEditFormState.allocations] at all — [CategoryPickerRow] handles that case, and its
 * own "add a category" affordance is what turns a single-category entry into a split (there is no
 * separate mode toggle, since the two states are already distinguished by whether the list is
 * empty; see [EditTransactionFieldsCard]'s own KDoc for the full reasoning).
 */
@Composable
fun EditTransactionScreen(
    state: EditTransactionUiState,
    onAmountChange: (String) -> Unit,
    onAccountSelect: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onAllocationsChange: (List<AllocationDraft>) -> Unit,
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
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
                onAllocationsChange = onAllocationsChange,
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
 * check-circle fades in/out via [NoMoneyTheme.motion] rather than snapping (Design Tokens §6 — a
 * user-triggered state change, since validity flips as the user types).
 */
@Composable
private fun EditTransactionTopBar(onClose: () -> Unit, onSave: () -> Unit, showSaveAffordance: Boolean, modifier: Modifier = Modifier) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val motionQuick = NoMoneyTheme.motion.quick
    val motionEnter = NoMoneyTheme.motion.enter
    val motionExit = NoMoneyTheme.motion.exit

    Row(
        modifier = modifier.fillMaxWidth().padding(spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        NoMoneyIcon(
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
            NoMoneyIcon(
                icon = PhosphorIcons.Regular.CheckCircle,
                contentDescription = EditTransactionLabels.SAVE_CONTENT_DESCRIPTION,
                tint = NoMoneyTheme.semanticColors.income.fg,
                modifier = Modifier.clickable(onClick = onSave),
            )
        }
    }
}

@Composable
private fun EditTransactionFailedState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = NoMoneyTheme.typography
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing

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
    onAllocationsChange: (List<AllocationDraft>) -> Unit,
    onPayeeChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDateSelect: (Instant) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoMoneyTheme.spacing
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
        NoMoneyTextField(
            value = form.amountText,
            onValueChange = onAmountChange,
            label = currency?.let { EditTransactionLabels.amountLabel(it) } ?: EditTransactionLabels.AMOUNT_LABEL,
            keyboardType = KeyboardType.Decimal,
            isError = state.validation.amountProblem != null,
            supportingText = state.validation.amountProblem?.let { EditTransactionLabels.amountProblemMessage(it) },
        )

        EditTransactionFieldsCard(
            state = state,
            currency = currency,
            onAccountSelect = onAccountSelect,
            onCategorySelect = onCategorySelect,
            onAllocationsChange = onAllocationsChange,
            onOpenDatePicker = openDatePicker,
        )

        NoMoneyTextField(
            value = form.payee,
            onValueChange = onPayeeChange,
            label = TransactionDetailLabels.PAYEE_LABEL,
            placeholder = EditTransactionLabels.PAYEE_PLACEHOLDER,
        )

        NoMoneyTextField(
            value = form.note,
            onValueChange = onNoteChange,
            label = TransactionDetailLabels.NOTE_LABEL,
            placeholder = EditTransactionLabels.NOTE_PLACEHOLDER,
        )

        state.saveError?.let { error ->
            BasicText(
                text = EditTransactionLabels.saveErrorMessage(error),
                style = NoMoneyTheme.typography.caption.copy(color = NoMoneyTheme.semanticColors.destructive.fg),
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
 *
 * The category section has exactly two renderings, chosen by [TransactionEditFormState.allocations]
 * alone — no separate mode flag: [form.allocations] empty renders [CategoryPickerRow] (a single
 * category, or "Sin categorizar"); non-empty renders [SplitAllocationEditor] (one row per
 * allocation). This mirrors design's own collapse rule, which already only cares about
 * `allocations.size` (0 / 1 / 2+) at assembly time — carrying that same three-way read into the UI
 * needs no additional state, since a form that is mid-split has a non-empty list by construction.
 * [CategoryPickerRow.onStartSplit] is the only way to cross from empty to non-empty (seeding a
 * two-row split from the current single category); [SplitAllocationEditor]'s own remove affordance
 * is the only way back (emptying the list, which design's `isEmpty()` rule reads as uncategorized).
 */
@Composable
private fun EditTransactionFieldsCard(
    state: EditTransactionUiState.Editing,
    currency: CurrencyCode?,
    onAccountSelect: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onAllocationsChange: (List<AllocationDraft>) -> Unit,
    onOpenDatePicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalSurfaceStyle.current
    val shape = NoMoneyTheme.shapes.card
    val spacing = NoMoneyTheme.spacing
    val form = state.form
    // A transfer's accounts are fixed by design D5 (EditTransferRequest carries no account ids at
    // all) — its account row states a fact rather than opening a picker, matching the Testing
    // Strategy's "transfer form shows account rows non-clickable" requirement.
    val isTransfer = state.entryType == EntryType.TRANSFER

    Column(
        modifier = modifier.fillMaxWidth().then(style.surfaceModifier(shape, SurfaceRole.Card)).padding(spacing.md),
    ) {
        AccountPickerRow(accounts = state.accounts, selectedId = form.accountId, clickable = !isTransfer, onSelect = onAccountSelect)

        // Transfers never carry a category (LedgerEntry.init forbids it) — no row, and no split
        // editor either, same omission TransactionEditValidation.of already applies to allocation
        // validation.
        if (!isTransfer) {
            if (form.allocations.isEmpty()) {
                CategoryPickerRow(
                    categories = state.categories,
                    selectedId = form.categoryId,
                    onSelect = onCategorySelect,
                    onStartSplit = {
                        onAllocationsChange(
                            listOf(
                                AllocationDraft(categoryId = form.categoryId, amountText = form.amountText),
                                AllocationDraft(categoryId = null, amountText = ""),
                            ),
                        )
                    },
                )
            } else {
                SplitAllocationEditor(
                    allocations = form.allocations,
                    categories = state.categories,
                    amountText = form.amountText,
                    currency = currency,
                    allocationProblem = state.validation.allocationProblem,
                    onAllocationsChange = onAllocationsChange,
                )
            }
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
 * A category picker for the single-category path — [selectedId] is `null` for "Sin categorizar",
 * or one of [categories]. [onStartSplit] is the only entry point into the split editor
 * ([SplitAllocationEditor]): it seeds a two-row split from the current selection and full amount,
 * so starting a split never discards the category the user already chose.
 */
@Composable
private fun CategoryPickerRow(
    categories: List<CategoryOption>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onStartSplit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = categories.firstOrNull { it.id == selectedId }

    Column(modifier = modifier) {
        DetailRow(
            label = TransactionDetailLabels.CATEGORY_LABEL,
            value = selected?.let { TransactionDetailLabels.archivableValue(it.name, it.isArchived) } ?: EditTransactionLabels.UNCATEGORIZED_VALUE,
            onClick = { expanded = !expanded },
            showDivider = false,
        )
        ExpandablePickerPanel(expanded = expanded) {
            val options = buildList {
                add(null to EditTransactionLabels.UNCATEGORIZED_OPTION_LABEL)
                categories.forEach { add(it.id to TransactionDetailLabels.archivableValue(it.name, it.isArchived)) }
            }
            PickerOptionsList(options = options, selectedId = selectedId, onSelect = { id -> onSelect(id); expanded = false })
        }
        TextButton(label = EditTransactionLabels.ADD_ALLOCATION_LABEL, onClick = onStartSplit)
        Box(modifier = Modifier.fillMaxWidth().height(pickerDividerThickness).background(NoMoneyTheme.colors.outlineSoft))
    }
}

/**
 * The real split-allocation editor (design WU6b, "Split-allocation editing"): one [AllocationRow]
 * per [AllocationDraft] — a category picker (the same expand-in-place shape [CategoryPickerRow]
 * uses, minus the "uncategorized" option, since every allocation needs a real category per
 * [AllocationProblem.NoCategory]) plus a decimal amount field and a remove affordance — a
 * "+ Categoría" affordance to append another empty row, a live "Restante" line
 * ([TransactionEditValidation.remainingAllocation]) so the user sees `|amount| - Σ allocations`
 * update as they type rather than only finding out it does not balance on save, and the currently
 * active [allocationProblem] message, if any.
 *
 * List mutation (add/remove/edit-one-row) is plain, non-financial list bookkeeping done here in
 * the presentational layer — the same class of local orchestration [AccountPickerRow]/
 * [CategoryPickerRow] already do with their own `expanded` flag — and always funnelled through the
 * single [onAllocationsChange] callback, so [EditTransactionViewModel] never needs a per-row seam.
 */
@Composable
private fun SplitAllocationEditor(
    allocations: List<AllocationDraft>,
    categories: List<CategoryOption>,
    amountText: String,
    currency: CurrencyCode?,
    allocationProblem: AllocationProblem?,
    onAllocationsChange: (List<AllocationDraft>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography

    Column(modifier = modifier.fillMaxWidth()) {
        allocations.forEachIndexed { index, draft ->
            AllocationRow(
                draft = draft,
                index = index,
                categories = categories,
                onCategorySelect = { categoryId ->
                    onAllocationsChange(allocations.replacingAt(index, draft.copy(categoryId = categoryId)))
                },
                onAmountChange = { text ->
                    onAllocationsChange(allocations.replacingAt(index, draft.copy(amountText = text)))
                },
                onRemove = { onAllocationsChange(allocations.filterIndexed { i, _ -> i != index }) },
            )
        }

        TextButton(
            label = EditTransactionLabels.ADD_ALLOCATION_LABEL,
            onClick = { onAllocationsChange(allocations + AllocationDraft(categoryId = null, amountText = "")) },
            modifier = Modifier.padding(top = spacing.xs),
        )

        val remaining = currency?.let { TransactionEditValidation.remainingAllocation(amountText, allocations, it) }
        if (remaining != null) {
            BasicText(
                text = EditTransactionLabels.remainingLine(remaining),
                modifier = Modifier.padding(top = spacing.xs),
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
        }

        allocationProblem?.let { problem ->
            BasicText(
                text = EditTransactionLabels.allocationProblemMessage(problem),
                modifier = Modifier.padding(top = spacing.xs),
                style = typography.caption.copy(color = NoMoneyTheme.semanticColors.destructive.fg),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = spacing.sm)
                .height(pickerDividerThickness)
                .background(colors.outlineSoft),
        )
    }
}

/** Returns a copy of this list with the element at [index] replaced by [value] — local list
 * bookkeeping for [SplitAllocationEditor], not a general-purpose utility (hence `private`/`file`
 * scope rather than a shared extension). */
private fun List<AllocationDraft>.replacingAt(index: Int, value: AllocationDraft): List<AllocationDraft> =
    toMutableList().apply { this[index] = value }

/**
 * One [AllocationDraft]'s row: a category picker ([DetailRow] + expand-in-place list, no
 * "uncategorized" option) and a decimal amount field, both distinguished per [index] for
 * accessibility/testing ([EditTransactionLabels.allocationAmountLabel]/
 * [EditTransactionLabels.removeAllocationContentDescription]), plus a remove affordance.
 */
@Composable
private fun AllocationRow(
    draft: AllocationDraft,
    index: Int,
    categories: List<CategoryOption>,
    onCategorySelect: (String?) -> Unit,
    onAmountChange: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val spacing = NoMoneyTheme.spacing
    val selected = categories.firstOrNull { it.id == draft.categoryId }

    Column(modifier = modifier.fillMaxWidth().padding(bottom = spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            DetailRow(
                label = TransactionDetailLabels.CATEGORY_LABEL,
                value = selected?.let { TransactionDetailLabels.archivableValue(it.name, it.isArchived) }
                    ?: EditTransactionLabels.ALLOCATION_CATEGORY_PLACEHOLDER,
                onClick = { expanded = !expanded },
                showDivider = false,
                modifier = Modifier.weight(1f),
            )
            NoMoneyIcon(
                icon = NoMoneySemanticIcons.destructive,
                contentDescription = EditTransactionLabels.removeAllocationContentDescription(index),
                tint = NoMoneyTheme.semanticColors.destructive.fg,
                modifier = Modifier.clickable(onClick = onRemove),
            )
        }
        ExpandablePickerPanel(expanded = expanded) {
            PickerOptionsList(
                options = categories.map { it.id to TransactionDetailLabels.archivableValue(it.name, it.isArchived) },
                selectedId = draft.categoryId,
                onSelect = { id -> onCategorySelect(id); expanded = false },
            )
        }
        NoMoneyTextField(
            value = draft.amountText,
            onValueChange = onAmountChange,
            label = EditTransactionLabels.allocationAmountLabel(index),
            keyboardType = KeyboardType.Decimal,
        )
    }
}

/**
 * Fades and grows/shrinks a picker's option panel via [NoMoneyTheme.motion] rather than the row
 * snapping content in and out (Design Tokens §6) — the same `AnimatedVisibility` shape
 * `feature/onboarding`'s own `AccountCurrencyField` expand/collapse row already establishes.
 */
@Composable
private fun ExpandablePickerPanel(expanded: Boolean, content: @Composable () -> Unit) {
    val motionQuick = NoMoneyTheme.motion.quick
    val motionEnter = NoMoneyTheme.motion.enter
    val motionExit = NoMoneyTheme.motion.exit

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
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography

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
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current
    val shape = NoMoneyTheme.shapes.card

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
