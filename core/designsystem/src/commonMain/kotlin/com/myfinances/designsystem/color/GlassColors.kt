package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * The four glass-surface color tokens the translucent surface tier composes
 * from (closes D16). `glass`/`glassBorder` back Card and Dock; Modal uses a
 * distinct `glassModal`/`glassModalBorder` pair rather than a lighter or
 * darker variant of the default, because a modal sits above other surfaces
 * and needs its own separation from the backdrop.
 */
data class BiyuyoGlassColors(
    val glass: Color,
    val glassBorder: Color,
    val glassModal: Color,
    val glassModalBorder: Color,
    /**
     * Card's inset top-edge specular highlight. Theme-aware for the same
     * reason [glassBorder] is: a fixed `White @0.5` measures 1.00:1 against a
     * pale card (a no-op) and 5.32:1 against a dark one (a bright stripe), so
     * a single value cannot serve both — it is inert exactly where it was
     * designed and loud exactly where it was not.
     */
    val glassHighlight: Color = Color.White.copy(alpha = 0.5f),
    /**
     * Whether these are the dark-theme tokens. Glass compositing is not
     * symmetric: whatever a translucent wash does NOT cover is filled in by the
     * backdrop, so the same alpha lightens a tint over a pale backdrop and
     * darkens it over a near-black one. Consumers that need to compensate for
     * that direction read this rather than re-deriving it from token alphas.
     */
    val isDark: Boolean = false,
)

val lightBiyuyoGlassColors = BiyuyoGlassColors(
    glass = Color.White.copy(alpha = 0.42f),
    glassBorder = Color.White.copy(alpha = 0.72f),
    glassModal = Color.White.copy(alpha = 0.62f),
    glassModalBorder = Color.White.copy(alpha = 0.85f),
)

val darkBiyuyoGlassColors = BiyuyoGlassColors(
    glass = Color.White.copy(alpha = 0.09f),
    glassBorder = Color.White.copy(alpha = 0.16f),
    // Numerically equal to darkBiyuyoColors.surface (#141112), kept as its own
    // literal for the same reason the mesh stops are separate from
    // primary/expense.fg: this token is Modal's own intent, not a reference
    // that would recolor if the surface token changes.
    //
    // Updated with the Bosque palette. It previously held #16211D — the OLD
    // palette's green-tinted charcoal — which survived the palette migration
    // precisely BECAUSE it is a literal rather than a reference, and would have
    // left every dark modal tinted green over warm-black surfaces.
    glassModal = Color(red = 20, green = 17, blue = 18).copy(alpha = 0.55f),
    glassModalBorder = Color.White.copy(alpha = 0.14f),
    // At the light theme's 0.5 this stripe measures 5.32:1 against a dark
    // card — brighter than most body text. Dropped to a hairline.
    glassHighlight = Color.White.copy(alpha = 0.10f),
    isDark = true,
)
