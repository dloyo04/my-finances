package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * The eleven surface roles every screen composes its layout from. Values are
 * transcribed verbatim from the design token sheet, never derived.
 */
data class BiyuyoColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surface3: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val onSurface3: Color,
    val outline: Color,
    val outlineSoft: Color,
    val primary: Color,

    /**
     * The full-screen dimming layer behind a [com.myfinances.designsystem.surface.SurfaceRole.Modal]
     * overlay (a bottom sheet or a confirm dialog).
     *
     * `[READ-BEFORE-BUILD]`: this batch had no DesignSync access to
     * `MenuMas.dc.html`'s own scrim rule, so this value is NOT transcribed from
     * the reference — it is a conventional translucent-black scrim, same alpha
     * in both themes because a scrim dims the BACKDROP behind it, not a themed
     * surface. Verify against the reference screen before this ships past this
     * batch; replace with the transcribed value if it disagrees (PRD D6, the
     * screen wins over the token sheet).
     *
     * Defaulted rather than required: the dev component-catalog palette
     * options (`androidApp/.../catalog/PaletteOptions.kt`) construct many
     * [BiyuyoColors] instances that predate this field and have no scrim of
     * their own to name — every production theme in this file passes its own
     * explicit value below.
     */
    val scrim: Color = Color(0x8A000000),
)

// "Bosque": pine green brand over warm-black neutrals. Chosen on device after
// comparing eleven candidates; every value below was solved to a measured WCAG
// AA 4.5:1, not eyeballed.
//
// The neutrals are warm (a red-leaning near-black), NOT the blue-grey the
// previous palette used. That earlier mix put navy ink (#0B1F3B) on green-tinted
// surfaces — two undertones fighting, which is what made the old palette read
// as muddy.
val lightBiyuyoColors = BiyuyoColors(
    background = Color(0xFFF4F1F2),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEAE6E8),
    surface3 = Color(0xFFDBD6D9),
    onSurface = Color(0xFF0B0909),
    onSurfaceVariant = Color(0xFF4E494C),
    onSurface3 = Color(0xFF837D80),
    outline = Color(0xFFE4DFE1),
    outlineSoft = Color(0xFFF0EBEE),
    primary = Color(0xFF2E4540),
    scrim = Color(0x8A000000),
)

val darkBiyuyoColors = BiyuyoColors(
    background = Color(0xFF0B0909),
    surface = Color(0xFF141112),
    surfaceVariant = Color(0xFF1E1A1C),
    surface3 = Color(0xFF302A2E),
    onSurface = Color(0xFFF2EFF0),
    onSurfaceVariant = Color(0xFFB6B0B3),
    onSurface3 = Color(0xFF908A8C),
    outline = Color(0xFF302A2E),
    outlineSoft = Color(0xFF1E1A1C),
    // The light pine at H167 S24, lightness doubled (L18 -> L39). Three
    // constraints meet here and only this point satisfies all of them: the
    // reference #223834 scores 1.57:1 against this background so the button's
    // SHAPE vanishes; anything lighter crosses `onColorFor`'s 0.179 luminance
    // threshold and forces a near-black label; and raising saturation instead
    // collides with `income`. Measured: shape 4.14:1, white label 4.80:1.
    primary = Color(0xFF4C7B71),
    scrim = Color(0x8A000000),
)

/**
 * The mesh-gradient backdrop blue. It only appears behind the background
 * color, so it is neither a surface role nor a semantic role and must not be
 * enumerable alongside either set.
 */
val backdropBlue = Color(0xFF2F6FB0)

/**
 * The two colors `onColorFor` (`core/ui`) picks between for content painted on
 * an arbitrary fill it does not resolve from this file's roles — the same
 * "not a surface or semantic role" shape as [backdropBlue]. Neither is a
 * theme-directional pair: the choice between them is decided by the FILL's
 * own measured luminance, not by light/dark mode, so there is one light value
 * and one dark value rather than two of each.
 */
val onColorDark = Color(0xFF111111)

/** See [onColorDark]. Pure white needs no softening the way [onColorDark] softens black. */
val onColorLight = Color(0xFFFFFFFF)
