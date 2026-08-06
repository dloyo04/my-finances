package com.myfinances.designsystem.surface

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The surface roles a [SurfaceStyle] implementation styles distinctly.
 * `Card` is the default: most call sites never pass this parameter. Role
 * governs the color/shadow/highlight profile; the shape (and therefore the
 * corner radius) is a separate, caller-supplied axis — see [SurfaceStyle].
 *
 * [Selection] is the chosen state of an interactive control — a selected chip,
 * a segmented toggle's active segment. It carries a HEAVIER tint than [Card]:
 * a passive container (a status badge) only labels something, while a selected
 * control has to win against its unselected siblings at a glance. On glass
 * tiers that difference is what keeps "selected" readable without falling back
 * to a flat opaque fill.
 *
 * [Button] is the tier-neutral action surface used by primary call-to-action
 * components. It stays flat and borderless in every tier: solid uses the
 * caller's opaque tint, while translucent and glass tiers composite that tint
 * over the normal glass base without changing the other roles.
 */
enum class SurfaceRole { Card, Dock, Modal, Selection, Button }

/**
 * A pluggable surface-drawing strategy. Components ask for a [Modifier] and
 * never know which tier is behind it — the active tier is selected once,
 * outside this module, and every component reads the same contract.
 *
 * [tint] is the container's fill only — an optional override of whatever
 * neutral background the [role] would otherwise resolve to (e.g. a
 * semantic-colored chip). It is never a foreground/text color: the surface
 * never draws text, so the component that asks for this modifier still
 * colors its own text from the same semantic token. `= null` is
 * byte-identical to the pre-tint contract: every existing caller keeps its
 * current neutral rendering with no change required.
 *
 * Single abstract member: a compiler-enforced contract, not a `kotlin.test`
 * assertion. There is no test for this interface itself.
 */
@Stable
interface SurfaceStyle {
    @Composable
    fun surfaceModifier(shape: Shape, role: SurfaceRole = SurfaceRole.Card, tint: Color? = null): Modifier
}

/**
 * The hairline border every surface-drawing tier shares for an untinted role.
 * Promoted out of two module-local private copies — this module's own
 * translucent/solid tiers and `:core:ui-glass`'s basic tier both declared
 * `1.dp` independently — the moment a second module wanted the exact same
 * value, same precedent as every other value promoted on its second call
 * site (AGENTS.md Design Tokens clause 3).
 */
val surfaceBorderWidth: Dp = 1.dp

/**
 * The tint wash Card/Dock/Modal share on the two tiers that never draw real
 * blur — this module's translucent tier and `:core:ui-glass`'s basic-glass
 * tier — as opposed to the full glass tier's stronger 0.90-0.92
 * (`glassTintAlpha` in `:core:ui-glass`, which composites against a REAL
 * backdrop and needs the extra weight to read as its own color). Promoted for
 * the same reason as [surfaceBorderWidth]: both tiers had independently
 * settled on 0.35 for this exact purpose.
 */
val historicalTintOverlayAlpha: Float = 0.35f
