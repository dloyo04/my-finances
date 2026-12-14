package com.nomoney.designsystem.shape

import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.UnevenRoundedRectangle
import com.nomoney.designsystem.dimension.NoMoneyRadii
import com.nomoney.designsystem.dimension.nomoneyRadii

/**
 * The ready-made [Shape] for each surface role, so no call site ever builds one.
 *
 * WHY THESE ARE NOT `RoundedCornerShape`: Compose's own rounded rectangle is
 * built from circular arcs, which means curvature jumps discontinuously at each
 * arc/straight-edge junction. `RoundedCornerStyle.Continuous` is G2 continuous —
 * the squircle — so curvature ramps smoothly into the corner.
 *
 * That is not only an aesthetic preference here. The glass tier's `lens()`
 * effect refracts the backdrop ALONG the shape's edge, so a curvature
 * discontinuity lands squarely inside the refraction band and reads as a kink
 * at every corner. The shapes library is by the same author as the backdrop
 * library for exactly this reason.
 *
 * Every member is typed as Compose's [Shape], never as a `com.kyant.shapes`
 * type, so consumers need nothing on their classpath but this module.
 *
 * Derived from [NoMoneyRadii] rather than restating the numbers: the radius
 * values stay the single source of truth, and this layer only decides how a
 * radius becomes a curve.
 */
data class NoMoneyShapes(
    val input: Shape,
    /**
     * A true capsule, not a rounded rectangle with an absurd radius. The old
     * `pill = 999.dp` trick relies on the radius being clamped to half the
     * shortest side; [Capsule] states that intent directly and stays correct at
     * any size.
     */
    val pill: Shape,
    val dock: Shape,
    val accountCard: Shape,
    val card: Shape,
    val button: Shape,
    val segment: Shape,

    /** The small leading tile behind a row or card icon. */
    val iconTile: Shape,

    /** A grouped card on a create or edit form — see [NoMoneyRadii.formCard]. */
    val formCard: Shape,

    /**
     * A [com.nomoney.designsystem.surface.SurfaceRole.Modal] bottom sheet:
     * [NoMoneyRadii.card] on the top two corners only, square on the bottom —
     * the bottom edge sits off-screen against the sheet's own dismissal
     * gesture, so only the top corners ever touch the glass tier's `lens()`
     * refraction band.
     *
     * VERIFIED, not a fallback: `com.kyant.shapes.RoundedRectangle` (used by
     * every other member of this class) takes one radius for all four
     * corners, but the same library also ships `UnevenRoundedRectangle`,
     * which accepts one radius per corner and keeps the identical
     * `RoundedCornerStyle.Continuous` curvature — so this shape never falls
     * back to Compose's own `RoundedCornerShape` (see this class's own KDoc
     * for why a curvature discontinuity would matter here).
     */
    val sheet: Shape,
)

/**
 * A continuous-curvature shape for a radius that has no token yet: a value
 * measured from a reference screen with a single call site, which the token
 * rules keep as a private named constant until a second caller wants it.
 *
 * Exists so such a surface still gets the same corner curve as every token
 * shape — without it, the only shape a feature could build from a bare radius
 * is Compose's circular-arc `RoundedCornerShape`, which this file's own KDoc
 * explains is wrong for the glass tier. The moment the radius gains a second
 * caller, it belongs in [NoMoneyRadii] and [NoMoneyShapes] instead.
 */
fun continuousRoundedShape(radius: Dp): Shape = RoundedRectangle(radius, RoundedCornerStyle.Continuous)

/** Builds the [NoMoneyShapes] set from a radius token set. */
fun nomoneyShapes(radii: NoMoneyRadii = nomoneyRadii): NoMoneyShapes = NoMoneyShapes(
    input = RoundedRectangle(radii.input, RoundedCornerStyle.Continuous),
    pill = Capsule(RoundedCornerStyle.Continuous),
    dock = RoundedRectangle(radii.dock, RoundedCornerStyle.Continuous),
    accountCard = RoundedRectangle(radii.accountCard, RoundedCornerStyle.Continuous),
    card = RoundedRectangle(radii.card, RoundedCornerStyle.Continuous),
    button = RoundedRectangle(radii.button, RoundedCornerStyle.Continuous),
    segment = RoundedRectangle(radii.segment, RoundedCornerStyle.Continuous),
    iconTile = RoundedRectangle(radii.iconTile, RoundedCornerStyle.Continuous),
    formCard = RoundedRectangle(radii.formCard, RoundedCornerStyle.Continuous),
    sheet = UnevenRoundedRectangle(
        topStart = radii.card,
        topEnd = radii.card,
        bottomEnd = 0.dp,
        bottomStart = 0.dp,
        style = RoundedCornerStyle.Continuous,
    ),
)
