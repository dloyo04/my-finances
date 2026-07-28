package com.myfinances.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.myfinances.android.catalog.ComponentCatalog
import com.myfinances.android.shell.BiyuyoShell
import com.myfinances.android.catalog.BackgroundStyle
import com.myfinances.android.catalog.catalogPalettes
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalBiyuyoColors
import com.myfinances.designsystem.LocalBiyuyoSemanticColors
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.uiglass.rememberBiyuyoBackdrop
import com.myfinances.uiglass.rememberGlassSurfaceStyle

/**
 * Main entry Activity. Currently hosts the dev component catalog
 * ([ComponentCatalog]) — a temporary on-device gallery of the `:core:ui` kit
 * with live Solid⇄Glass, Claro⇄Oscuro, and palette switches. The real
 * navigation graph replaces this in the shell slice (slice 3).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var glassOn by remember { mutableStateOf(true) }
            // Light first, matching the theme default — the catalog switch is
            // what exercises dark, not the device setting.
            var darkTheme by remember { mutableStateOf(false) }
            var paletteIndex by remember { mutableIntStateOf(0) }
            var backgroundStyle by remember { mutableStateOf(BackgroundStyle.Mesh) }

            val palette = catalogPalettes[paletteIndex]
            val paletteColors = palette.colors(darkTheme)

            // One backdrop shared by every glass surface on screen; the glass
            // style resolves its tier from device GPU capabilities, degrading
            // to the solid default when unsupported. The theme background is
            // drawn opaquely INTO the captured layer (glass guide Rule 5) so
            // the glass never samples transparent pixels.
            val backdrop = rememberBiyuyoBackdrop(backgroundColor = paletteColors.background)
            val glassStyle = rememberGlassSurfaceStyle(backdrop)
            val surfaceStyle = if (glassOn) glassStyle else SolidSurfaceStyle

            BiyuyoTheme(darkTheme = darkTheme, surfaceStyle = surfaceStyle) {
                // The candidate palette overrides the theme's own color locals.
                // Exploration wiring only — the chosen palette gets written
                // into `:core:designsystem` instead of injected here.
                CompositionLocalProvider(
                    LocalBiyuyoColors provides paletteColors,
                    LocalBiyuyoSemanticColors provides palette.semantic(darkTheme),
                ) {
                    // The placeholders live HERE, in the composition root, not
                    // inside the shell. The shell takes its tabs as slots
                    // precisely so that the temporary screens are visible in the
                    // file that is itself temporary — when `feature.ledger`
                    // arrives it replaces a lambda here, and there is no
                    // stub inside the shell to hunt down.
                    BiyuyoShell(
                        dashboard = { ShellPlaceholder("Dashboard — slice 5") },
                        movements = { ShellPlaceholder("Movimientos — slice 5") },
                        // The component catalog keeps its home under the last
                        // tab: it is the palette/tier workbench, and it stays
                        // reachable until the shell has real screens to compare
                        // against.
                        settings = {
                            ComponentCatalog(
                                backdrop = backdrop,
                                glassOn = glassOn,
                                onToggleGlass = { glassOn = it },
                                darkTheme = darkTheme,
                                onToggleTheme = { darkTheme = it },
                                meshColors = palette.meshFor(darkTheme),
                                accent = palette.accent(darkTheme),
                                paletteIndex = paletteIndex,
                                onSelectPalette = { paletteIndex = it },
                                backgroundStyle = backgroundStyle,
                                onSelectBackground = { backgroundStyle = it },
                            )
                        },
                    )
                }
            }
        }
    }
}

/**
 * A named empty tab, so an unfinished destination reads as unfinished instead of
 * as a rendering bug. Deleted one at a time as the feature modules land.
 */
@Composable
private fun ShellPlaceholder(label: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        BasicText(
            text = label,
            style = BiyuyoTheme.typography.title.copy(color = BiyuyoTheme.colors.onSurfaceVariant),
        )
    }
}
