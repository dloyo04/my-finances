package com.myfinances.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.myfinances.android.catalog.ComponentCatalog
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
                }
            }
        }
    }
}
