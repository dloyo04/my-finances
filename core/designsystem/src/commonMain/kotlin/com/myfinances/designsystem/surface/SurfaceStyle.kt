package com.myfinances.designsystem.surface

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/**
 * The three surface roles a [SurfaceStyle] implementation styles distinctly.
 * `Card` is the default: most call sites never pass this parameter. Role
 * governs the color/shadow/highlight profile; the shape (and therefore the
 * corner radius) is a separate, caller-supplied axis — see [SurfaceStyle].
 */
enum class SurfaceRole { Card, Dock, Modal }

/**
 * A pluggable surface-drawing strategy. Components ask for a [Modifier] and
 * never know which tier is behind it — the active tier is selected once,
 * outside this module, and every component reads the same contract.
 *
 * Single abstract member: a compiler-enforced contract, not a `kotlin.test`
 * assertion. There is no test for this interface itself.
 */
@Stable
interface SurfaceStyle {
    @Composable
    fun surfaceModifier(shape: Shape, role: SurfaceRole = SurfaceRole.Card): Modifier
}
