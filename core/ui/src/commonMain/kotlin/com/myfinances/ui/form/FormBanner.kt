package com.myfinances.ui.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.smallGlyphIconSize
import com.myfinances.ui.icon.BiyuyoIcon

/**
 * The banner's own padding, measured from the reference rather than forced
 * onto the spacing scale: `13px 14px`, which sits between `md` and `lg`.
 */
private val bannerVerticalPadding: Dp = 13.dp
private val bannerHorizontalPadding: Dp = 14.dp

/**
 * What a banner is saying, which decides its ground and its ink.
 *
 * Kept to two because the reference only ever does two things with this shape:
 * explain a restriction, or warn about a consequence. A third tone would be a
 * new requirement, not a new colour.
 */
enum class BannerTone {
    /**
     * A fact about the state of things — "this category belongs to the system",
     * "this template is cancelled". Neutral ground: it is not a problem, it is
     * an explanation, and painting it amber would make every locked field feel
     * like a failure.
     */
    Informative,

    /** A consequence the user should weigh before acting. Takes the palette's amber. */
    Caution,
}

/**
 * An inline explanation attached to a form or a screen section — an icon
 * beside a sentence, on a tinted ground.
 *
 * Distinct from [com.myfinances.ui.modal.BiyuyoAlertDialog]: a banner does not
 * interrupt and has nothing to acknowledge. It is for the rules a screen has
 * to state while the user works, which is why four reference screens carry one
 * permanently rather than showing it once.
 *
 * The icon is REQUIRED, not optional. Colour alone does not carry the tone —
 * the same rule the entry rows follow for income and expense — and a banner
 * whose only signal is a tinted background says nothing to a user who cannot
 * separate the two grounds.
 */
@Composable
fun FormBanner(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.Informative,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val semanticColors = BiyuyoTheme.semanticColors

    val ground = when (tone) {
        BannerTone.Informative -> colors.surfaceVariant
        BannerTone.Caution -> semanticColors.adjustment.bg ?: colors.surfaceVariant
    }
    val ink = when (tone) {
        BannerTone.Informative -> colors.onSurfaceVariant
        BannerTone.Caution -> semanticColors.adjustment.fg
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ground, BiyuyoTheme.shapes.card)
            .padding(horizontal = bannerHorizontalPadding, vertical = bannerVerticalPadding),
        // Top, not centre: the copy routinely runs to three lines, and a
        // centred icon then floats in the middle of the paragraph instead of
        // marking where it starts.
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        BiyuyoIcon(
            icon = icon,
            contentDescription = null,
            tint = ink,
            size = smallGlyphIconSize,
        )
        BasicText(
            text = text,
            style = BiyuyoTheme.typography.caption.copy(color = ink),
        )
    }
}
