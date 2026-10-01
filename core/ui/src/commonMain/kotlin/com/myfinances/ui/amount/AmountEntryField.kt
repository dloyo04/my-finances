package com.myfinances.ui.amount

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myfinances.designsystem.BiyuyoTheme
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.badge.StatusBadge`: this file
// stays on the JetBrains `Preview` alias rather than the deprecated warning's
// androidx-namespaced suggestion, which does not yet resolve on this
// project's iOS klib targets.

/**
 * The currency label beside the figure, measured from `AddEntry.dc.html` (18px
 * mono 600). `AmountDisplay`'s default would derive it as half the figure, which
 * is 23sp, so the field sets it explicitly to match the screen.
 */
private val amountEntryCurrencySize = 18.sp

/**
 * The prompt's size, measured from the same reference (12px 600). `typography.caption`
 * is 11sp Medium, one step quieter than this prompt is drawn, and the prompt is
 * the only text on the form that asks the user something, so the screen's own
 * value is kept instead of rounding it down.
 */
private val amountEntryLabelSize = 12.sp

/** The caret bar's width, measured from the same reference (2px). */
private val amountEntryCaretWidth = 2.dp

/** The caret bar's height, measured from the same reference (40px), a touch shorter than the 46sp figure it stands beside. */
private val amountEntryCaretHeight = 40.dp

/**
 * How opaque the caret is at the top of a blink, from the same reference
 * (opacity .6). A caret at full strength next to a 46sp figure competes with
 * the figure; this keeps it a cue rather than a glyph.
 */
internal const val AMOUNT_ENTRY_CARET_PEAK_ALPHA = 0.6f

/**
 * Testing-only hook for the blinking caret. The caret is decorative and carries
 * no text or description, so it has no semantics of its own to find it by.
 */
internal const val amountEntryCaretTestTag = "AmountEntryCaret"

/**
 * The amount being typed on an entry form: a prompt above, then the currency
 * label, the figure and a blinking caret on one baseline, centred.
 *
 * A dumb display, not an input. The amount is driven by a keypad elsewhere on
 * the screen, so this holds no state and no focus and never opens the system
 * keyboard. The caller formats everything into plain strings, the same split
 * [AmountDisplay] makes: [currencyLabel] is whatever the app shows for the
 * account's currency and [placeholder] is zero in that currency's precision
 * ("0.00"), so the field never renders blank before the first key.
 *
 * [tint] paints the figure and the caret together, because on the entry form
 * both carry the type's colour (income, expense or transfer). An empty field
 * paints its [placeholder] in the quiet tertiary text colour instead, so a
 * placeholder cannot be mistaken for an entered zero.
 *
 * The prompt is painted in capitals, as the reference draws it, but its
 * semantics keep the caller's own text. Capitalising is a style of the screen,
 * not a different string, and this way a screen reader says the question the
 * way it was written and a test finds it by the copy the caller passed.
 *
 * [showCaret] turns the blink off for callers that need a still frame, such as
 * a golden. The space the caret would take is kept either way so the figure
 * does not shift when it is toggled.
 */
@Composable
fun AmountEntryField(
    label: String,
    currencyLabel: String,
    amountText: String,
    placeholder: String,
    tint: Color,
    showCaret: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val motion = BiyuyoTheme.motion
    val isEmpty = amountText.isEmpty()

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        // The prompt changes when the user switches the entry type, so it fades between the two
        // wordings. The figure beside it is not part of this and stays where it is. Centred
        // inside the transition box, because while both wordings are on screen the box is as wide
        // as the longer one, and a prompt pinned to its edge would jump once the box shrinks.
        AnimatedContent(
            targetState = label,
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                ContentTransform(
                    targetContentEnter = fadeIn(tween(motion.quick, easing = motion.enter)),
                    initialContentExit = fadeOut(tween(motion.quick, easing = motion.exit)),
                    sizeTransform = null,
                )
            },
            label = "AmountEntryFieldPrompt",
        ) { shownLabel ->
            Box(modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(shownLabel) }) {
                BasicText(
                    text = shownLabel.uppercase(),
                    style = typography.caption.copy(
                        fontSize = amountEntryLabelSize,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface3,
                    ),
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AmountDisplay(
                symbol = currencyLabel,
                amount = if (isEmpty) placeholder else amountText,
                amountStyle = typography.amountInput.copy(
                    color = if (isEmpty) colors.onSurface3 else tint,
                ),
                currencyStyle = typography.display.copy(
                    fontSize = amountEntryCurrencySize,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface3,
                ),
            )
            Spacer(modifier = Modifier.width(spacing.xs))
            if (showCaret) {
                BlinkingCaret(tint = tint)
            } else {
                Spacer(modifier = Modifier.size(amountEntryCaretWidth, amountEntryCaretHeight))
            }
        }
    }
}

/**
 * The strength the caret is painted with right now: [AMOUNT_ENTRY_CARET_PEAK_ALPHA]
 * at the top of a blink, fading to nothing and back on [BiyuyoTheme]'s
 * `caretBlink`. Its own function, and `internal`, so the blink can be observed
 * without pixels: a window with an endless animation in it never goes idle, which
 * is what a capture waits for.
 */
@Composable
internal fun rememberCaretAlpha(): State<Float> {
    val transition = rememberInfiniteTransition(label = "amountEntryCaret")
    return transition.animateFloat(
        initialValue = AMOUNT_ENTRY_CARET_PEAK_ALPHA,
        targetValue = 0f,
        animationSpec = BiyuyoTheme.motion.caretBlink,
        label = "amountEntryCaretAlpha",
    )
}

/**
 * The caret bar. Its alpha is read in the draw phase, so the blink redraws the
 * bar alone instead of recomposing the field on every frame.
 */
@Composable
private fun BlinkingCaret(tint: Color) {
    val blinkAlpha by rememberCaretAlpha()

    Box(
        modifier = Modifier
            .testTag(amountEntryCaretTestTag)
            .size(amountEntryCaretWidth, amountEntryCaretHeight)
            .graphicsLayer { alpha = blinkAlpha }
            .background(tint, BiyuyoTheme.shapes.pill),
    )
}

@Preview
@Composable
private fun AmountEntryFieldEmptyLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        AmountEntryField(
            label = "¿Cuánto salió?",
            currencyLabel = "$",
            amountText = "",
            placeholder = "0.00",
            tint = BiyuyoTheme.semanticColors.expense.fg,
            showCaret = false,
        )
    }
}

@Preview
@Composable
private fun AmountEntryFieldTypedDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        AmountEntryField(
            label = "¿Cuánto entró?",
            currencyLabel = "$",
            amountText = "640.00",
            placeholder = "0.00",
            tint = BiyuyoTheme.semanticColors.income.fg,
            showCaret = false,
        )
    }
}
