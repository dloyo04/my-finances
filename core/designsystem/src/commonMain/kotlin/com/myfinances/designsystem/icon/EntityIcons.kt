package com.myfinances.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.AirplaneTilt
import com.adamglin.phosphoricons.regular.BowlFood
import com.adamglin.phosphoricons.regular.Briefcase
import com.adamglin.phosphoricons.regular.Bus
import com.adamglin.phosphoricons.regular.Car
import com.adamglin.phosphoricons.regular.ChartLineUp
import com.adamglin.phosphoricons.regular.Confetti
import com.adamglin.phosphoricons.regular.DeviceMobile
import com.adamglin.phosphoricons.regular.FirstAidKit
import com.adamglin.phosphoricons.regular.ForkKnife
import com.adamglin.phosphoricons.regular.GasPump
import com.adamglin.phosphoricons.regular.Gift
import com.adamglin.phosphoricons.regular.GraduationCap
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.Laptop
import com.adamglin.phosphoricons.regular.Lightning
import com.adamglin.phosphoricons.regular.Money
import com.adamglin.phosphoricons.regular.Moped
import com.adamglin.phosphoricons.regular.PawPrint
import com.adamglin.phosphoricons.regular.Percent
import com.adamglin.phosphoricons.regular.Pill
import com.adamglin.phosphoricons.regular.Receipt
import com.adamglin.phosphoricons.regular.ShoppingBag
import com.adamglin.phosphoricons.regular.ShoppingCart
import com.adamglin.phosphoricons.regular.Stethoscope
import com.adamglin.phosphoricons.regular.Storefront
import com.adamglin.phosphoricons.regular.TShirt
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.TelevisionSimple

/**
 * One glyph a user can pin to a category or an income source, addressed by the
 * key the domain persists.
 *
 * The domain stores a plain [String] and knows nothing about drawing, which is
 * the whole point — a `Category` must survive being read on a platform that has
 * no Compose at all. Something has to close that gap, and it belongs beside
 * [com.myfinances.designsystem.color.entitySwatches] rather than inside a
 * screen, for the same reason: which glyph a key means is a design decision,
 * and two screens resolving the same key differently is the defect this
 * prevents.
 */
data class EntityIcon(
    val key: String,
    val icon: ImageVector,
)

/**
 * Every glyph a category or income source may carry, in the order the picker
 * draws them.
 *
 * The first eighteen are the picker's own list, transcribed from the reference
 * screen in its order. The rest exist because the reference contradicts itself:
 * the list screen renders `laptop`, `stethoscope` and others that its own
 * picker never offers, which would leave a seeded category wearing a glyph its
 * owner could not choose again after changing it once. The catalog is therefore
 * the union — the picker's curated set first, then what the seeded tree needs to
 * arrive fully dressed.
 */
val entityIcons: List<EntityIcon> = listOf(
    EntityIcon("fork-knife", PhosphorIcons.Regular.ForkKnife),
    EntityIcon("shopping-cart", PhosphorIcons.Regular.ShoppingCart),
    EntityIcon("moped", PhosphorIcons.Regular.Moped),
    EntityIcon("car", PhosphorIcons.Regular.Car),
    EntityIcon("gas-pump", PhosphorIcons.Regular.GasPump),
    EntityIcon("bus", PhosphorIcons.Regular.Bus),
    EntityIcon("house", PhosphorIcons.Regular.House),
    EntityIcon("receipt", PhosphorIcons.Regular.Receipt),
    EntityIcon("lightning", PhosphorIcons.Regular.Lightning),
    EntityIcon("first-aid-kit", PhosphorIcons.Regular.FirstAidKit),
    EntityIcon("confetti", PhosphorIcons.Regular.Confetti),
    EntityIcon("television-simple", PhosphorIcons.Regular.TelevisionSimple),
    EntityIcon("money", PhosphorIcons.Regular.Money),
    EntityIcon("briefcase", PhosphorIcons.Regular.Briefcase),
    EntityIcon("paw-print", PhosphorIcons.Regular.PawPrint),
    // The reference writes this one key in Material's snake_case while every
    // other entry beside it is a Phosphor name. Normalized rather than copied:
    // a key that does not match the glyph library it addresses resolves to
    // nothing, and one inconsistent key is a typo, not a convention.
    EntityIcon("shopping-bag", PhosphorIcons.Regular.ShoppingBag),
    EntityIcon("airplane-tilt", PhosphorIcons.Regular.AirplaneTilt),
    EntityIcon("graduation-cap", PhosphorIcons.Regular.GraduationCap),
    EntityIcon("bowl-food", PhosphorIcons.Regular.BowlFood),
    EntityIcon("pill", PhosphorIcons.Regular.Pill),
    EntityIcon("stethoscope", PhosphorIcons.Regular.Stethoscope),
    EntityIcon("t-shirt", PhosphorIcons.Regular.TShirt),
    EntityIcon("device-mobile", PhosphorIcons.Regular.DeviceMobile),
    EntityIcon("laptop", PhosphorIcons.Regular.Laptop),
    EntityIcon("storefront", PhosphorIcons.Regular.Storefront),
    EntityIcon("chart-line-up", PhosphorIcons.Regular.ChartLineUp),
    EntityIcon("gift", PhosphorIcons.Regular.Gift),
    EntityIcon("percent", PhosphorIcons.Regular.Percent),
    EntityIcon("tag", PhosphorIcons.Regular.Tag),
)

/**
 * What an entity wears when nobody has chosen for it. The reference's create
 * form starts here before the user touches the picker.
 */
const val entityIconFallbackKey: String = "tag"

/**
 * Resolves a persisted key to the glyph it names, falling back rather than
 * returning null.
 *
 * Deliberately asymmetric with `entitySwatchFor`, which does return null. A
 * swatch is a set of four colours a caller already has to unpack, so a missing
 * one has an obvious substitute at the call site; an icon has no such seam.
 * There is no state in the design where a category row renders without a glyph,
 * so every call site would immediately write the same fallback — and one of
 * them would eventually write a different one.
 */
fun entityIconFor(key: String?): ImageVector =
    entityIcons.firstOrNull { it.key == key }?.icon
        ?: entityIcons.first { it.key == entityIconFallbackKey }.icon
