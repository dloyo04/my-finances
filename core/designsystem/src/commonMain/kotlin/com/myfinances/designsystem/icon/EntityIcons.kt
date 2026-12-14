package com.myfinances.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.AirplaneTilt
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.Barbell
import com.adamglin.phosphoricons.regular.Bed
import com.adamglin.phosphoricons.regular.Bicycle
import com.adamglin.phosphoricons.regular.BookOpen
import com.adamglin.phosphoricons.regular.BowlFood
import com.adamglin.phosphoricons.regular.Briefcase
import com.adamglin.phosphoricons.regular.Buildings
import com.adamglin.phosphoricons.regular.Bus
import com.adamglin.phosphoricons.regular.Calendar
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.Car
import com.adamglin.phosphoricons.regular.ChartLineUp
import com.adamglin.phosphoricons.regular.Clock
import com.adamglin.phosphoricons.regular.Coffee
import com.adamglin.phosphoricons.regular.Coins
import com.adamglin.phosphoricons.regular.Confetti
import com.adamglin.phosphoricons.regular.CreditCard
import com.adamglin.phosphoricons.regular.Crown
import com.adamglin.phosphoricons.regular.CurrencyBtc
import com.adamglin.phosphoricons.regular.CurrencyCircleDollar
import com.adamglin.phosphoricons.regular.DeviceMobile
import com.adamglin.phosphoricons.regular.FilmSlate
import com.adamglin.phosphoricons.regular.FirstAidKit
import com.adamglin.phosphoricons.regular.ForkKnife
import com.adamglin.phosphoricons.regular.GameController
import com.adamglin.phosphoricons.regular.GasPump
import com.adamglin.phosphoricons.regular.Gift
import com.adamglin.phosphoricons.regular.Globe
import com.adamglin.phosphoricons.regular.GraduationCap
import com.adamglin.phosphoricons.regular.Hamburger
import com.adamglin.phosphoricons.regular.HandCoins
import com.adamglin.phosphoricons.regular.HandHeart
import com.adamglin.phosphoricons.regular.Handshake
import com.adamglin.phosphoricons.regular.Heart
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.HouseLine
import com.adamglin.phosphoricons.regular.Key
import com.adamglin.phosphoricons.regular.Laptop
import com.adamglin.phosphoricons.regular.Lightning
import com.adamglin.phosphoricons.regular.Megaphone
import com.adamglin.phosphoricons.regular.Money
import com.adamglin.phosphoricons.regular.Moped
import com.adamglin.phosphoricons.regular.MusicNotes
import com.adamglin.phosphoricons.regular.Package
import com.adamglin.phosphoricons.regular.Palette
import com.adamglin.phosphoricons.regular.PawPrint
import com.adamglin.phosphoricons.regular.Percent
import com.adamglin.phosphoricons.regular.PiggyBank
import com.adamglin.phosphoricons.regular.Pill
import com.adamglin.phosphoricons.regular.Pizza
import com.adamglin.phosphoricons.regular.Plant
import com.adamglin.phosphoricons.regular.Receipt
import com.adamglin.phosphoricons.regular.Rocket
import com.adamglin.phosphoricons.regular.Scissors
import com.adamglin.phosphoricons.regular.Shield
import com.adamglin.phosphoricons.regular.ShoppingBag
import com.adamglin.phosphoricons.regular.ShoppingCart
import com.adamglin.phosphoricons.regular.Sparkle
import com.adamglin.phosphoricons.regular.Star
import com.adamglin.phosphoricons.regular.Stethoscope
import com.adamglin.phosphoricons.regular.Storefront
import com.adamglin.phosphoricons.regular.TShirt
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.TelevisionSimple
import com.adamglin.phosphoricons.regular.Ticket
import com.adamglin.phosphoricons.regular.Train
import com.adamglin.phosphoricons.regular.Trophy
import com.adamglin.phosphoricons.regular.Umbrella
import com.adamglin.phosphoricons.regular.Wallet
import com.adamglin.phosphoricons.regular.WifiHigh
import com.adamglin.phosphoricons.regular.Wine
import com.adamglin.phosphoricons.regular.Wrench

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
    // Added for the income source picker: a piggy-bank, a building, a
    // handshake, a currency circle and the rest below were never in this
    // catalog because nothing before it needed them. Everything here so far
    // dresses a category, and a category is something you spend on.
    EntityIcon("piggy-bank", PhosphorIcons.Regular.PiggyBank),
    EntityIcon("buildings", PhosphorIcons.Regular.Buildings),
    EntityIcon("handshake", PhosphorIcons.Regular.Handshake),
    EntityIcon("currency-circle-dollar", PhosphorIcons.Regular.CurrencyCircleDollar),
    EntityIcon("house-line", PhosphorIcons.Regular.HouseLine),
    EntityIcon("hand-heart", PhosphorIcons.Regular.HandHeart),
    // The reference's own list of sixteen collapses to fewer once its Material
    // names are translated — two pairs land on the same glyph, so filling the
    // grid needs four more that mean "money arriving" rather than money going.
    EntityIcon("bank", PhosphorIcons.Regular.Bank),
    EntityIcon("wallet", PhosphorIcons.Regular.Wallet),
    EntityIcon("coins", PhosphorIcons.Regular.Coins),
    EntityIcon("hand-coins", PhosphorIcons.Regular.HandCoins),
    // Expanded everyday icons for richer category & source personalization
    EntityIcon("coffee", PhosphorIcons.Regular.Coffee),
    EntityIcon("hamburger", PhosphorIcons.Regular.Hamburger),
    EntityIcon("pizza", PhosphorIcons.Regular.Pizza),
    EntityIcon("wine", PhosphorIcons.Regular.Wine),
    EntityIcon("barbell", PhosphorIcons.Regular.Barbell),
    EntityIcon("music-notes", PhosphorIcons.Regular.MusicNotes),
    EntityIcon("game-controller", PhosphorIcons.Regular.GameController),
    EntityIcon("film-slate", PhosphorIcons.Regular.FilmSlate),
    EntityIcon("book-open", PhosphorIcons.Regular.BookOpen),
    EntityIcon("heart", PhosphorIcons.Regular.Heart),
    EntityIcon("wrench", PhosphorIcons.Regular.Wrench),
    EntityIcon("wifi-high", PhosphorIcons.Regular.WifiHigh),
    EntityIcon("globe", PhosphorIcons.Regular.Globe),
    EntityIcon("umbrella", PhosphorIcons.Regular.Umbrella),
    EntityIcon("bed", PhosphorIcons.Regular.Bed),
    EntityIcon("credit-card", PhosphorIcons.Regular.CreditCard),
    EntityIcon("ticket", PhosphorIcons.Regular.Ticket),
    EntityIcon("scissors", PhosphorIcons.Regular.Scissors),
    EntityIcon("camera", PhosphorIcons.Regular.Camera),
    EntityIcon("bicycle", PhosphorIcons.Regular.Bicycle),
    EntityIcon("train", PhosphorIcons.Regular.Train),
    EntityIcon("rocket", PhosphorIcons.Regular.Rocket),
    EntityIcon("plant", PhosphorIcons.Regular.Plant),
    EntityIcon("star", PhosphorIcons.Regular.Star),
    EntityIcon("crown", PhosphorIcons.Regular.Crown),
    EntityIcon("trophy", PhosphorIcons.Regular.Trophy),
    EntityIcon("shield", PhosphorIcons.Regular.Shield),
    EntityIcon("key", PhosphorIcons.Regular.Key),
    EntityIcon("clock", PhosphorIcons.Regular.Clock),
    EntityIcon("calendar", PhosphorIcons.Regular.Calendar),
    EntityIcon("currency-btc", PhosphorIcons.Regular.CurrencyBtc),
    EntityIcon("megaphone", PhosphorIcons.Regular.Megaphone),
    EntityIcon("package", PhosphorIcons.Regular.Package),
    EntityIcon("palette", PhosphorIcons.Regular.Palette),
    EntityIcon("sparkle", PhosphorIcons.Regular.Sparkle),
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
 * The mirror of `entitySwatchOrFallback`, and for the same reason: there is no
 * state in the design where a row renders without a glyph or without a colour,
 * so leaving the substitute to the call site only means every call site writes
 * it — and one of them eventually writes a different one.
 */
fun entityIconFor(key: String?): ImageVector =
    entityIcons.firstOrNull { it.key == key }?.icon
        ?: entityIcons.first { it.key == entityIconFallbackKey }.icon

/**
 * Builds a curated subset of [entityIcons] by key, in the given order.
 *
 * Fails loudly on an unknown key rather than dropping it silently — a
 * dropped entry would shrink a picker's grid by one cell and nobody would
 * notice, while an unresolved reference here fails the very first test run.
 */
private fun subsetOf(vararg keys: String): List<EntityIcon> =
    keys.map { key ->
        entityIcons.firstOrNull { it.key == key }
            ?: error("EntityIcons.subsetOf: no catalog entry for key \"$key\"")
    }

/**
 * The category picker's own curated list, transcribed from the reference
 * screen in its order.
 */
val categoryPickerIcons: List<EntityIcon> = subsetOf(
    "fork-knife",
    "coffee",
    "hamburger",
    "pizza",
    "bowl-food",
    "wine",
    "shopping-cart",
    "shopping-bag",
    "t-shirt",
    "storefront",
    "package",
    "moped",
    "car",
    "gas-pump",
    "bus",
    "bicycle",
    "train",
    "airplane-tilt",
    "house",
    "bed",
    "key",
    "wrench",
    "lightning",
    "wifi-high",
    "device-mobile",
    "laptop",
    "receipt",
    "credit-card",
    "money",
    "currency-btc",
    "first-aid-kit",
    "pill",
    "stethoscope",
    "barbell",
    "heart",
    "scissors",
    "confetti",
    "television-simple",
    "film-slate",
    "music-notes",
    "game-controller",
    "ticket",
    "camera",
    "palette",
    "graduation-cap",
    "book-open",
    "briefcase",
    "paw-print",
    "plant",
    "gift",
    "umbrella",
    "shield",
    "star",
    "tag",
)

val incomeSourcePickerIcons: List<EntityIcon> = subsetOf(
    "money",
    "piggy-bank",
    "chart-line-up",
    "briefcase",
    "handshake",
    "currency-circle-dollar",
    "currency-btc",
    "house-line",
    "buildings",
    "hand-heart",
    "gift",
    "laptop",
    "storefront",
    "bank",
    "wallet",
    "coins",
    "hand-coins",
    "rocket",
    "globe",
    "megaphone",
    "trophy",
    "crown",
    "sparkle",
    "percent",
)
