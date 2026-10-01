package com.myfinances.feature.ledger

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.CalendarBlank
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.PencilSimple
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.SealPercent
import com.adamglin.phosphoricons.regular.Storefront
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.WarningCircle
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.entitySwatchOrFallback
import com.myfinances.designsystem.dimension.infoRowIconSize
import com.myfinances.designsystem.dimension.infoRowIconTileSize
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.icon.entityIconFor
import com.myfinances.reporting.domain.EntryCategoryOption
import com.myfinances.ui.amount.AmountEntryField
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.card.GroupedCard
import com.myfinances.ui.detail.DetailRow
import com.myfinances.ui.form.BannerTone
import com.myfinances.ui.form.FormBanner
import com.myfinances.ui.form.FormTopBar
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.keypad.KeypadKey
import com.myfinances.ui.keypad.NumericKeypad
import com.myfinances.ui.tile.EntitySwatchTile
import com.myfinances.ui.tile.EntityTileMetrics
import com.myfinances.ui.toggle.SegmentedOption
import com.myfinances.ui.toggle.SegmentedToggle
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The size of the hint a field row can carry on its right ("contexto aparte"), measured from the
 * reference's field row (10px, bold, painted in capitals). It sits one step under
 * `typography.caption` (11sp), which would let a hint compete with the value it annotates.
 */
private val fieldHintSize = 10.sp

/**
 * The add-entry form, for an income or an expense. Dumb: a pure function of [state] and its
 * callbacks, with no view model or Koin lookup inside it, the same split the other screens use
 * ([AddEntryRoute] is the container half).
 *
 * Laid out as the reference draws it: the top bar and the keypad stay put while the middle (type
 * toggle, amount, fields) scrolls, because a phone-height window cannot hold all of it at once.
 * The keypad drives only the amount; the other fields open a picker sheet over the form.
 *
 * Colour carries the type (green for an income, coral for an expense) and always travels with an
 * icon and a word, never alone. The change between types animates through the motion scale.
 *
 * [timeZone] is the zone the date row is worded in, and [showCaret] turns off the amount's
 * blinking caret for callers that need a still frame.
 */
@Composable
fun AddEntryScreen(
    state: AddEntryUiState,
    onClose: () -> Unit,
    onTypeSelect: (EntryKind) -> Unit,
    onKey: (KeypadKey) -> Unit,
    onAccountSelect: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onSourceSelect: (String?) -> Unit,
    onPayeeChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDateSelect: (Instant) -> Unit,
    onSave: () -> Unit,
    onSaveAndAddAnother: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    showCaret: Boolean = true,
) {
    val editing = state as? AddEntryUiState.Editing
    val kind = editing?.type ?: EntryKind.EXPENSE
    val tint = animatedTint(kind)
    val canSave = editing != null && editing.validation.isValid && !editing.isSaving
    var openSheet by rememberSaveable { mutableStateOf<AddEntrySheet?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            FormTopBar(
                title = AddEntryLabels.title(kind),
                onClose = onClose,
                closeContentDescription = AddEntryLabels.CLOSE_CONTENT_DESCRIPTION,
                onSave = if (editing != null) onSave else null,
                saveEnabled = canSave,
                saveContentDescription = AddEntryLabels.SAVE_CONTENT_DESCRIPTION,
                saveTint = tint,
            )
            when (state) {
                // Saved is replaced by the route closing the form within a frame, so it needs no
                // body of its own, the same call the other forms make for their terminal state.
                AddEntryUiState.Saved -> Box(modifier = Modifier.weight(1f).fillMaxWidth())
                AddEntryUiState.Failed -> FailedBody(onRetry = onRetry, modifier = Modifier.weight(1f))
                is AddEntryUiState.Editing -> EditingBody(
                    state = state,
                    tint = tint,
                    canSave = canSave,
                    timeZone = timeZone,
                    showCaret = showCaret,
                    onOpenSheet = { openSheet = it },
                    onTypeSelect = onTypeSelect,
                    onKey = onKey,
                    onDateSelect = onDateSelect,
                    onSave = onSave,
                    onSaveAndAddAnother = onSaveAndAddAnother,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Last in the root, so the sheets float above the whole form, top bar included, and the
        // scrim dims all of it.
        if (editing != null) {
            EntrySheets(
                state = editing,
                openSheet = openSheet,
                onClose = { openSheet = null },
                onAccountSelect = onAccountSelect,
                onCategorySelect = onCategorySelect,
                onSourceSelect = onSourceSelect,
                onPayeeChange = onPayeeChange,
                onNoteChange = onNoteChange,
            )
        }
    }
}

/** The colour of [kind], eased toward the new one when the type changes. */
@Composable
private fun animatedTint(kind: EntryKind): Color {
    val motion = BiyuyoTheme.motion
    val target = when (kind) {
        EntryKind.INCOME -> BiyuyoTheme.semanticColors.income.fg
        EntryKind.EXPENSE -> BiyuyoTheme.semanticColors.expense.fg
    }
    val tint by animateColorAsState(target, tween(motion.quick, easing = motion.enter), label = "AddEntryTint")
    return tint
}

@Composable
private fun FailedBody(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = BiyuyoTheme.spacing
    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = AddEntryLabels.LOAD_FAILED_TITLE,
            style = BiyuyoTheme.typography.title.copy(color = BiyuyoTheme.colors.onSurface, textAlign = TextAlign.Center),
        )
        BasicText(
            text = AddEntryLabels.LOAD_FAILED_MESSAGE,
            style = BiyuyoTheme.typography.body.copy(color = BiyuyoTheme.colors.onSurfaceVariant, textAlign = TextAlign.Center),
        )
        FilledButton(label = AddEntryLabels.RETRY, onClick = onRetry)
    }
}

@Composable
private fun EditingBody(
    state: AddEntryUiState.Editing,
    tint: Color,
    canSave: Boolean,
    timeZone: TimeZone,
    showCaret: Boolean,
    onOpenSheet: (AddEntrySheet) -> Unit,
    onTypeSelect: (EntryKind) -> Unit,
    onKey: (KeypadKey) -> Unit,
    onDateSelect: (Instant) -> Unit,
    onSave: () -> Unit,
    onSaveAndAddAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val draft = state.draft
    val account = state.options.accounts.firstOrNull { it.id == draft.accountId }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            SegmentedToggle(
                options = ENTRY_KINDS.map { SegmentedOption(label = AddEntryLabels.segment(it), icon = it.icon()) },
                selectedIndex = ENTRY_KINDS.indexOf(state.type),
                onSelect = { onTypeSelect(ENTRY_KINDS[it]) },
                tint = tint,
            )
            AmountEntryField(
                label = AddEntryLabels.amountPrompt(state.type),
                currencyLabel = AddEntryLabels.currencyLabel(account?.currency),
                amountText = KeypadInput.grouped(draft.amountText),
                placeholder = AddEntryLabels.amountPlaceholder(account?.currency),
                tint = tint,
                showCaret = showCaret,
                modifier = Modifier.fillMaxWidth(),
            )
            ReasonBanner(reason = reasonFor(state))
            FieldsCard(
                state = state,
                timeZone = timeZone,
                onOpen = onOpenSheet,
                onDateSelect = onDateSelect,
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = spacing.lg).padding(top = spacing.sm, bottom = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            NumericKeypad(onKey = onKey, backspaceContentDescription = AddEntryLabels.BACKSPACE_CONTENT_DESCRIPTION)
            FilledButton(
                label = AddEntryLabels.SAVE_BUTTON,
                onClick = onSave,
                enabled = canSave,
                tint = tint,
                leadingIcon = PhosphorIcons.Regular.Check,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                label = AddEntryLabels.SAVE_AND_ADD_ANOTHER,
                onClick = onSaveAndAddAnother,
                enabled = canSave,
                tint = tint,
                leadingIcon = PhosphorIcons.Regular.Plus,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The pickers of the form, drawn over all of it. Each is visible only while it is the open one. */
@Composable
private fun EntrySheets(
    state: AddEntryUiState.Editing,
    openSheet: AddEntrySheet?,
    onClose: () -> Unit,
    onAccountSelect: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onSourceSelect: (String?) -> Unit,
    onPayeeChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
) {
    val draft = state.draft
    val options = state.options
    AccountPickerSheet(
        visible = openSheet == AddEntrySheet.Account,
        accounts = options.accounts,
        selectedId = draft.accountId,
        onSelect = { onAccountSelect(it); onClose() },
        onDismiss = onClose,
    )
    CategoryPickerSheet(
        visible = openSheet == AddEntrySheet.Category,
        categories = options.categories.filter { it.kind == state.type.categoryKind() || it.kind == CategoryKind.BOTH },
        selectedId = draft.categoryId,
        onSelect = { onCategorySelect(it); onClose() },
        onDismiss = onClose,
    )
    SourcePickerSheet(
        visible = openSheet == AddEntrySheet.Source,
        sources = options.sources,
        selectedId = draft.sourceId,
        onSelect = { onSourceSelect(it); onClose() },
        onDismiss = onClose,
    )
    TextEntrySheet(
        visible = openSheet == AddEntrySheet.Payee,
        title = AddEntryLabels.PAYEE_LABEL,
        value = draft.payee,
        onConfirm = { onPayeeChange(it); onClose() },
        onDismiss = onClose,
    )
    TextEntrySheet(
        visible = openSheet == AddEntrySheet.Note,
        title = AddEntryLabels.NOTE_LABEL,
        value = draft.note,
        onConfirm = { onNoteChange(it); onClose() },
        onDismiss = onClose,
    )
}

private val ENTRY_KINDS = listOf(EntryKind.INCOME, EntryKind.EXPENSE)

private fun EntryKind.icon(): ImageVector = when (this) {
    EntryKind.INCOME -> BiyuyoSemanticIcons.income
    EntryKind.EXPENSE -> BiyuyoSemanticIcons.expense
}

/**
 * The one thing most worth telling the user right now, or `null`. A failed save comes first, since
 * it is about what they just did, then the amount, then the date. An empty amount is not a reason:
 * the form just opened.
 */
private fun reasonFor(state: AddEntryUiState.Editing): String? =
    when {
        state.saveError != null -> AddEntryLabels.SAVE_FAILED
        else -> state.validation.amountProblem?.let(AddEntryLabels::amountProblemMessage)
            ?: state.validation.dateProblem?.let(AddEntryLabels::dateProblemMessage)
    }

/**
 * The reason fades in and out where it stands, and the form below it makes room for it over the
 * same quick duration instead of jumping. A reason appears because of what the user just typed, so
 * it is worth the motion.
 */
@Composable
private fun ReasonBanner(reason: String?) {
    val motion = BiyuyoTheme.motion
    AnimatedContent(
        targetState = reason,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = {
            ContentTransform(
                targetContentEnter = fadeIn(tween(motion.quick, easing = motion.enter)),
                initialContentExit = fadeOut(tween(motion.quick, easing = motion.exit)),
                sizeTransform = SizeTransform(clip = false) { _, _ -> tween(motion.quick, easing = motion.enter) },
            )
        },
        label = "AddEntryReason",
    ) { text ->
        if (text != null) {
            FormBanner(icon = PhosphorIcons.Regular.WarningCircle, text = text, tone = BannerTone.Caution)
        }
    }
}

@Composable
private fun FieldsCard(
    state: AddEntryUiState.Editing,
    timeZone: TimeZone,
    onOpen: (AddEntrySheet) -> Unit,
    onDateSelect: (Instant) -> Unit,
) {
    val draft = state.draft
    val options = state.options
    val category = options.categories.firstOrNull { it.id == draft.categoryId }
    val source = options.sources.firstOrNull { it.id == draft.sourceId }
    val openDatePicker = rememberDatePickerLauncher(
        onDateSelect = onDateSelect,
        initialDate = draft.occurredAt.toLocalDateTime(timeZone).date,
        maxDate = state.today,
    )

    GroupedCard(shape = BiyuyoTheme.shapes.formCard) {
        FieldRow(
            icon = PhosphorIcons.Regular.Bank,
            label = AddEntryLabels.ACCOUNT_LABEL,
            value = AddEntryLabels.accountValue(options.accounts.firstOrNull { it.id == draft.accountId }),
            onClick = { onOpen(AddEntrySheet.Account) },
        )
        FieldRow(
            icon = PhosphorIcons.Regular.Tag,
            label = AddEntryLabels.CATEGORY_LABEL,
            value = AddEntryLabels.categoryValue(category),
            onClick = { onOpen(AddEntrySheet.Category) },
            leading = category?.let { { CategoryTile(it) } },
        )
        FieldRow(
            icon = PhosphorIcons.Regular.SealPercent,
            label = AddEntryLabels.SOURCE_LABEL,
            value = AddEntryLabels.sourceValue(source),
            onClick = { onOpen(AddEntrySheet.Source) },
            hint = AddEntryLabels.sourceHint(source),
        )
        FieldRow(
            icon = PhosphorIcons.Regular.Storefront,
            label = AddEntryLabels.PAYEE_LABEL,
            value = draft.payee.asOptionalText() ?: AddEntryLabels.EMPTY_TEXT_VALUE,
            onClick = { onOpen(AddEntrySheet.Payee) },
        )
        FieldRow(
            icon = PhosphorIcons.Regular.PencilSimple,
            label = AddEntryLabels.NOTE_LABEL,
            value = draft.note.asOptionalText() ?: AddEntryLabels.EMPTY_TEXT_VALUE,
            onClick = { onOpen(AddEntrySheet.Note) },
        )
        FieldRow(
            icon = PhosphorIcons.Regular.CalendarBlank,
            label = AddEntryLabels.DATE_LABEL,
            value = AddEntryLabels.dateValue(draft.occurredAt, state.today, timeZone),
            onClick = openDatePicker,
            showDivider = false,
        )
    }
}

/**
 * One tappable row of the fields card. [leading] replaces the neutral icon tile when the row has an
 * identity of its own to show, as a category does with its colour and glyph.
 */
@Composable
private fun FieldRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    hint: String? = null,
    showDivider: Boolean = true,
) {
    DetailRow(
        label = label,
        value = value,
        leading = leading ?: { NeutralTile(icon) },
        trailing = hint?.let { { FieldHint(it) } },
        showDivider = showDivider,
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * The icon tile of a row that has no colour of its own to show. Private because this form is its
 * only caller today; the entity tile in the kit takes a user-chosen swatch, which these rows do
 * not have.
 */
@Composable
private fun NeutralTile(icon: ImageVector) {
    val colors = BiyuyoTheme.colors
    Box(
        modifier = Modifier
            .size(infoRowIconTileSize)
            .background(colors.surfaceVariant, BiyuyoTheme.shapes.iconTile),
        contentAlignment = Alignment.Center,
    ) {
        BiyuyoIcon(icon = icon, contentDescription = null, tint = colors.onSurfaceVariant, size = infoRowIconSize)
    }
}

@Composable
private fun CategoryTile(category: EntryCategoryOption) {
    EntitySwatchTile(
        icon = entityIconFor(category.icon),
        swatch = entitySwatchOrFallback(category.color),
        metrics = EntityTileMetrics(size = infoRowIconTileSize, radius = BiyuyoTheme.radii.iconTile, glyph = infoRowIconSize),
    )
}

/**
 * The reference paints the hint in capitals. Only the paint is capitalised: the semantics keep the
 * caller's own text, so a screen reader says it as written and a test finds it by the same copy.
 */
@Composable
private fun FieldHint(hint: String) {
    Box(modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(hint) }) {
        BasicText(
            text = hint.uppercase(),
            style = BiyuyoTheme.typography.caption.copy(
                fontSize = fieldHintSize,
                fontWeight = FontWeight.Bold,
                color = BiyuyoTheme.colors.onSurface3,
            ),
        )
    }
}
