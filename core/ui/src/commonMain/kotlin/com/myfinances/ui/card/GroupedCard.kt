package com.myfinances.ui.card

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle

/**
 * A surface that holds a run of rows as one visual group.
 *
 * The container half of the pattern [com.myfinances.ui.detail.DetailRow]
 * already covers the row half of: a fill, a shape, and a clip, with the rows'
 * own dividers doing the separating. `TransactionDetailScreen` hand-rolled it
 * twice in one file before this existed, and every edit screen in the design
 * needs it two or three times more — which is the design rules' own "second
 * call site" clause, applied to a layout instead of a number.
 *
 * The CLIP is the part worth having in one place. Without it a row's fill or
 * divider paints past the rounded corners, which is invisible on a solid tier
 * and obvious on glass, so it is exactly the kind of thing that gets fixed on
 * one screen and stays broken on the other four.
 *
 * Takes [SurfaceRole.Card] rather than exposing the role: a group of rows is a
 * card, and a caller free to pass `Modal` here would get a fill tuned for
 * something floating over a scrim.
 *
 * [contentPadding] defaults to what `TransactionDetailScreen` already applies,
 * because [com.myfinances.ui.detail.DetailRow] pads itself only VERTICALLY and
 * would otherwise run its text into the rounded corners.
 *
 * A known deviation from the reference forms, recorded here rather than
 * quietly absorbed: they pad each ROW instead of the card, so their dividers
 * run edge to edge while ours inset with the content. Matching them means
 * moving the horizontal padding into `DetailRow`, which changes the shipped
 * detail screen — worth doing when the edit screens land and the two can be
 * compared side by side, not as a blind change now.
 */
@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    shape: Shape = BiyuyoTheme.shapes.card,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    contentPadding: PaddingValues = PaddingValues(BiyuyoTheme.spacing.md),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(shape, SurfaceRole.Card))
            .clip(shape)
            .padding(contentPadding),
        content = content,
    )
}
