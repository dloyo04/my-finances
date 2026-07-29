package com.myfinances.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.myfinances.designsystem.BiyuyoTheme

/**
 * The frame every screenshot golden is captured in.
 *
 * It exists because of a defect that made an entire class of golden worthless.
 * `BiyuyoTheme` provides the color locals, but it paints nothing — so a test
 * that wrapped its content in `BiyuyoTheme(darkTheme = true)` and captured the
 * root was rendering dark-theme components onto the host window's LIGHT default
 * background. Dark-theme text is a light color. On a light window it is
 * invisible.
 *
 * That was not hypothetical. Every one of this module's eight dark-theme goldens
 * was recorded that way, and one of them shows the `$` symbol alone, with the
 * amount beside it rendered in a color indistinguishable from the page. The
 * golden was blessed, committed, and re-verified as correct for two slices.
 *
 * Painting [BiyuyoTheme.colors.background] is therefore not cosmetic framing —
 * it is what makes the captured frame mean the thing the test name claims. The
 * padding keeps a component's shadow and border inside the captured bounds
 * rather than clipped at the edge.
 */
@Composable
fun ScreenshotFrame(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    BiyuyoTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .background(BiyuyoTheme.colors.background)
                .padding(BiyuyoTheme.spacing.md),
        ) {
            content()
        }
    }
}
