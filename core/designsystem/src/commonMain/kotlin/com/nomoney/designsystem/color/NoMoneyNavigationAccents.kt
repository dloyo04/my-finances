package com.nomoney.designsystem.color

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Immutable

/**
 * One destination tile's glyph color plus the tint its icon holder sits on.
 *
 * A pair rather than two loose colors: the two are only ever correct together,
 * and the reference never uses one without the other.
 */
@Immutable
data class NavigationAccent(val fg: Color, val bg: Color)

/**
 * The per-destination accents the "Más" menu paints its tiles with.
 *
 * NOT a surface role and NOT a semantic role — the same "neither set" shape as
 * [backdropBlue]. A surface role describes a layer's depth and a semantic role
 * describes what a number MEANS; these describe neither. They are identity: a
 * color that belongs to one destination so the user learns to find it by hue,
 * and they carry no meaning at all outside that menu.
 *
 * Transcribed from `MenuMas.dc.html`. The last three destinations deliberately
 * have no accent of their own and fall back to the secondary text color — see
 * [navigationAccentless].
 */
@Immutable
data class NoMoneyNavigationAccents(
    val categories: NavigationAccent,
    val incomeSources: NavigationAccent,
    val budgets: NavigationAccent,
    val goals: NavigationAccent,
    val recurring: NavigationAccent,
    val exchangeRates: NavigationAccent,
)

// Nothing OS monochrome accents: every menu tile stays strictly neutral gray
// so Signal Red remains reserved for active navigation and destructive actions.
val lightNoMoneyNavigationAccents = NoMoneyNavigationAccents(
    categories = NavigationAccent(fg = Color(0xFF2B2D32), bg = Color(0xFFD6D6D1)),
    incomeSources = NavigationAccent(fg = Color(0xFF2B2D32), bg = Color(0xFFD6D6D1)),
    budgets = NavigationAccent(fg = Color(0xFF2B2D32), bg = Color(0xFFD6D6D1)),
    goals = NavigationAccent(fg = Color(0xFF2B2D32), bg = Color(0xFFD6D6D1)),
    recurring = NavigationAccent(fg = Color(0xFF2B2D32), bg = Color(0xFFD6D6D1)),
    exchangeRates = NavigationAccent(fg = Color(0xFF2B2D32), bg = Color(0xFFD6D6D1)),
)

val darkNoMoneyNavigationAccents = NoMoneyNavigationAccents(
    categories = NavigationAccent(fg = Color(0xFFD2D4DA), bg = Color(0xFF2F3136)),
    incomeSources = NavigationAccent(fg = Color(0xFFD2D4DA), bg = Color(0xFF2F3136)),
    budgets = NavigationAccent(fg = Color(0xFFD2D4DA), bg = Color(0xFF2F3136)),
    goals = NavigationAccent(fg = Color(0xFFD2D4DA), bg = Color(0xFF2F3136)),
    recurring = NavigationAccent(fg = Color(0xFFD2D4DA), bg = Color(0xFF2F3136)),
    exchangeRates = NavigationAccent(fg = Color(0xFFD2D4DA), bg = Color(0xFF2F3136)),
)

/**
 * The accent for a destination that has none — Reportes, Backup and
 * Configuración in the reference. They are the three the menu deliberately
 * leaves neutral, so the six colored tiles above stay findable by hue instead
 * of turning into a nine-color grid where no single tile stands out.
 *
 * Takes its two values from the ambient theme rather than pinning literals,
 * because unlike the six above it IS a surface/text role and already has
 * tokens.
 */
fun navigationAccentless(onSurfaceVariant: Color, surfaceVariant: Color): NavigationAccent =
    NavigationAccent(fg = onSurfaceVariant, bg = surfaceVariant)
