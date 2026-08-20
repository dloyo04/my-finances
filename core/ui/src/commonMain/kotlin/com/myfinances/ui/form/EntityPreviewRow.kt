package com.myfinances.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.ui.tile.EntitySwatchTile
import com.myfinances.ui.tile.EntityTiles

/**
 * A live preview of the entity being edited: its icon and colour as chosen so
 * far, beside the name as typed so far.
 *
 * The most interesting element on the edit screens and the reason the pickers
 * below it are worth having. Both pickers feed THIS, so the user sees the
 * result before committing rather than after — which is what makes an icon
 * grid a choice instead of a guess.
 *
 * [name] is whatever the field currently holds, and [placeholder] is what
 * stands in while it is empty. Passing the empty string and letting the row
 * render nothing would leave the tile floating beside blank space and the
 * preview would read as broken rather than as unfinished.
 */
@Composable
fun EntityPreviewRow(
    icon: ImageVector,
    swatch: EntitySwatch,
    name: String,
    caption: String,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        EntitySwatchTile(
            icon = icon,
            swatch = swatch,
            metrics = EntityTiles.subject,
        )
        Column {
            BasicText(
                text = name.ifBlank { placeholder },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = typography.body.copy(
                    color = if (name.isBlank()) colors.onSurface3 else colors.onSurface,
                    fontWeight = FontWeight.Bold,
                ),
            )
            BasicText(
                text = caption,
                style = typography.caption.copy(color = colors.onSurface3),
            )
        }
    }
}
