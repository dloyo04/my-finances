package com.nomoney.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * The eleven surface roles every screen composes its layout from. Values are
 * transcribed verbatim from the design token sheet, never derived.
 */
data class NoMoneyColors(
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
     * many [NoMoneyColors] that predate this field. Degrading to a NEIGHBOURING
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
    val switchKnob: Color = Color(0xFFE8E8E6),

    /**
     * The full-screen dimming layer behind a [com.nomoney.designsystem.surface.SurfaceRole.Modal]
     * overlay (a bottom sheet or a confirm dialog).
     *
     * Transcribed from `MenuMas.dc.html`, whose scrim rule is
     * `rgba(8,10,9,.5)` — a near-black tinted very slightly green rather than
     * pure black, at half alpha. The same value serves both themes because a
     * scrim dims the BACKDROP behind it, not a themed surface.
     *
     * Defaulted rather than required: the dev component-catalog palette
     * options (`androidApp/.../catalog/PaletteOptions.kt`) construct many
     * [NoMoneyColors] instances that predate this field and have no scrim of
     * their own to name — every production theme in this file passes its own
     * explicit value below.
     */
    val scrim: Color = Color(0x99000000),
)

// Nothing OS monochrome gray palette + Signal Red accent.
// Every ink value stays strictly gray (never pure #FFFFFF) so OLED dark and
// crisp light both read with controlled, glare-free contrast.
val lightNoMoneyColors = NoMoneyColors(
    background = Color(0xFFECECE9),
    surface = Color(0xFFF7F7F5),
    surfaceVariant = Color(0xFFE4E4E0),
    surface3 = Color(0xFFD6D6D1),
    onSurface = Color(0xFF2B2D32),
    onSurfaceVariant = Color(0xFF555860),
    onSurface3 = Color(0xFF6E717A),
    outline = Color(0xFFD6D6D1),
    outlineSoft = Color(0xFFE4E4E0),
    outlineStrong = Color(0xFFB3B5BC),
    primary = Color(0xFFC8151D),
    primarySoft = Color(0xFFF3DCDF),
    switchKnob = Color(0xFFECECEA),
    scrim = Color(0x80000000),
)

val darkNoMoneyColors = NoMoneyColors(
    background = Color(0xFF000000),
    surface = Color(0xFF18191B),
    surfaceVariant = Color(0xFF232528),
    surface3 = Color(0xFF2F3136),
    onSurface = Color(0xFFD2D4DA),
    onSurfaceVariant = Color(0xFF9A9DA6),
    onSurface3 = Color(0xFF7B7E87),
    outline = Color(0xFF2F3136),
    outlineSoft = Color(0xFF232528),
    outlineStrong = Color(0xFF474A52),
    primary = Color(0xFFC8151D),
    primarySoft = Color(0xFF2E1416),
    switchKnob = Color(0xFFE8E8E6),
    scrim = Color(0x99000000),
)

/**
 * The two neutral ink colors `onColorFor` (`core/ui`) picks between for
 * content painted on an arbitrary fill. Neither is pure black or pure white,
 * preserving the Nothing monochrome gray typography contract.
 */
val onColorDark = Color(0xFF1C1E22)

/** Soft off-white gray (`--on-red` in the Nothing mockup) — never pure `#FFFFFF`. */
val onColorLight = Color(0xFFE8E8E6)
