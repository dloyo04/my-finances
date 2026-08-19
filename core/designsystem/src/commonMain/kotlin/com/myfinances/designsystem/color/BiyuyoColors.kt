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

    /**
     * A HEAVIER outline than [outline], for the one shape that has to read as
     * an outline and nothing else: a dashed affordance on a filled surface —
     * the "+ Etiqueta" chip on the entry form, the "Limpiar filtros" chip on
     * the transactions list, the file-picker target on the backup screen.
     * [outline] disappears against those fills; this is the step up that does
     * not become a border.
     *
     * Defaults to [outline] rather than to a literal, for the same reason
     * [scrim] carries a default: the dev catalog's palette options construct
     * many [BiyuyoColors] that predate this field. Degrading to a NEIGHBOURING
     * ROLE keeps that default theme-correct in both modes, which a fixed hex
     * could only be in one.
     */
    val outlineStrong: Color = outline,

    val primary: Color,

    /**
     * A wash of [primary] to sit UNDER content, never to draw content with.
     * The reassurance panels on the backup screen and the in-range days of the
     * report date picker both need "primary, but as a ground" — and tinting
     * [primary] at the call site is exactly the theme-incorrect shortcut the
     * design rules forbid, because the right value differs per theme rather
     * than being one alpha.
     *
     * Defaults to [surfaceVariant] on the same reasoning as [outlineStrong]:
     * the nearest existing ground, so an un-updated palette renders a duller
     * version of the right thing rather than a wrong-theme one.
     */
    val primarySoft: Color = surfaceVariant,

    /**
     * The movable part of a switch — the knob that travels between the ends.
     *
     * The SAME value in both themes, which is why it needs a name of its own
     * rather than borrowing a surface role. It has to read against two very
     * different grounds at once: the primary fill when the switch is on, and
     * the muted [surface3] track when it is off. A knob that inverted with the
     * theme would disappear into the off-state track in dark, and every
     * existing role either follows the theme or is content-on-a-fill, which
     * this is not.
     */
    val switchKnob: Color = Color(0xFFFFFFFF),

    /**
     * The full-screen dimming layer behind a [com.myfinances.designsystem.surface.SurfaceRole.Modal]
     * overlay (a bottom sheet or a confirm dialog).
     *
     * Transcribed from `MenuMas.dc.html`, whose scrim rule is
     * `rgba(8,10,9,.5)` — a near-black tinted very slightly green rather than
     * pure black, at half alpha. The same value serves both themes because a
     * scrim dims the BACKDROP behind it, not a themed surface.
     *
     * Defaulted rather than required: the dev component-catalog palette
     * options (`androidApp/.../catalog/PaletteOptions.kt`) construct many
     * [BiyuyoColors] instances that predate this field and have no scrim of
     * their own to name — every production theme in this file passes its own
     * explicit value below.
     */
    val scrim: Color = Color(0x80080A09),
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
    outlineStrong = Color(0xFFC3D2C5),
    primary = Color(0xFF2E4540),
    primarySoft = Color(0xFFDCEEE4),
    scrim = Color(0x80080A09),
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
    outlineStrong = Color(0xFF3A3450),
    // The light pine at H167 S24, lightness doubled (L18 -> L39). Three
    // constraints meet here and only this point satisfies all of them: the
    // reference #223834 scores 1.57:1 against this background so the button's
    // SHAPE vanishes; anything lighter crosses `onColorFor`'s 0.179 luminance
    // threshold and forces a near-black label; and raising saturation instead
    // collides with `income`. Measured: shape 4.14:1, white label 4.80:1.
    primary = Color(0xFF4C7B71),
    primarySoft = Color(0xFF173A2D),
    scrim = Color(0x80080A09),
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
