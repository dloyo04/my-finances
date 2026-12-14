package com.myfinances.android.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.ChartBar
import com.adamglin.phosphoricons.regular.CloudArrowUp
import com.adamglin.phosphoricons.regular.CurrencyCircleDollar
import com.adamglin.phosphoricons.regular.Gear
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.PiggyBank
import com.adamglin.phosphoricons.regular.Repeat
import com.adamglin.phosphoricons.regular.SealPercent
import com.adamglin.phosphoricons.regular.SquaresFour
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.Wallet
import com.myfinances.designsystem.BiyuyoTheme

/**
 * Every management destination the "Más" menu can open.
 *
 * An enum rather than the serializable route objects the [BiyuyoShell] graph
 * uses, because eight of these nine have no screen yet: they all resolve to the
 * same placeholder, and the key is what tells that placeholder WHICH
 * destination it is standing in for. When a real screen lands, its key stops
 * routing to the placeholder and starts routing to it — the menu never changes.
 */
enum class ShellDestinationKey {
    // A dock slot rather than a menu tile — the only key here that the "Más"
    // grid does not render. It still needs a key because it still has no
    // screen, and the placeholder still has to name it.
    ACCOUNTS,
    CATEGORIES,
    INCOME_SOURCES,
    BUDGETS,
    GOALS,
    RECURRING,
    EXCHANGE_RATES,
    REPORTS,
    BACKUP,
    SETTINGS,
}

/**
 * The glyphs the shell paints, transcribed from `MenuMas.dc.html`.
 *
 * Kept in one object rather than spread across call sites so the dock, the menu
 * tiles and the placeholder screen a tile opens cannot drift into showing three
 * different icons for one destination.
 */
object ShellIcons {
    val home: ImageVector get() = PhosphorIcons.Regular.House
    val accounts: ImageVector get() = PhosphorIcons.Regular.Bank
    val converter: ImageVector get() = PhosphorIcons.Regular.CurrencyCircleDollar
    val reports: ImageVector get() = PhosphorIcons.Regular.ChartBar
    val more: ImageVector get() = PhosphorIcons.Regular.SquaresFour
    val settings: ImageVector get() = PhosphorIcons.Regular.Gear

    fun forDestination(key: ShellDestinationKey): ImageVector = when (key) {
        ShellDestinationKey.ACCOUNTS -> PhosphorIcons.Regular.Bank
        ShellDestinationKey.CATEGORIES -> PhosphorIcons.Regular.Tag
        ShellDestinationKey.INCOME_SOURCES -> PhosphorIcons.Regular.SealPercent
        ShellDestinationKey.BUDGETS -> PhosphorIcons.Regular.Wallet
        ShellDestinationKey.GOALS -> PhosphorIcons.Regular.PiggyBank
        ShellDestinationKey.RECURRING -> PhosphorIcons.Regular.Repeat
        ShellDestinationKey.EXCHANGE_RATES -> PhosphorIcons.Regular.CurrencyCircleDollar
        ShellDestinationKey.REPORTS -> PhosphorIcons.Regular.ChartBar
        ShellDestinationKey.BACKUP -> PhosphorIcons.Regular.CloudArrowUp
        ShellDestinationKey.SETTINGS -> PhosphorIcons.Regular.Gear
    }
}

/** Dock slot labels that are not menu tiles. */
object ShellLabels {
    const val HOME = "Inicio"
    const val ACCOUNTS = "Cuentas"
    const val CONVERTER = "Conversor"
    const val REPORTS = "Reportes"
    const val MORE = "Más"
    const val ADD_ENTRY_CONTENT_DESCRIPTION = "Anotar movimiento"
}

/** The title the placeholder screen shows for a destination that has no screen yet. */
fun titleFor(key: ShellDestinationKey): String = when (key) {
    ShellDestinationKey.ACCOUNTS -> ShellLabels.ACCOUNTS
    ShellDestinationKey.CATEGORIES -> MoreMenuLabels.CATEGORIES
    ShellDestinationKey.INCOME_SOURCES -> MoreMenuLabels.INCOME_SOURCES
    ShellDestinationKey.BUDGETS -> MoreMenuLabels.BUDGETS
    ShellDestinationKey.GOALS -> MoreMenuLabels.GOALS
    ShellDestinationKey.RECURRING -> MoreMenuLabels.RECURRING
    ShellDestinationKey.EXCHANGE_RATES -> MoreMenuLabels.EXCHANGE_RATES
    ShellDestinationKey.REPORTS -> MoreMenuLabels.REPORTS
    ShellDestinationKey.BACKUP -> MoreMenuLabels.BACKUP
    ShellDestinationKey.SETTINGS -> MoreMenuLabels.SETTINGS
}

/**
 * The nine tiles in display order, with the six that carry an identity color
 * and the three the reference deliberately leaves neutral.
 *
 * Composable because the accents come from the ambient theme, which is what
 * keeps the tiles correct in both light and dark without this list knowing
 * which one is in force.
 */
@Composable
fun moreMenuEntries(): List<MoreMenuEntry> {
    val accents = BiyuyoTheme.navigationAccents
    return listOf(
        MoreMenuEntry(MoreMenuLabels.CATEGORIES, ShellDestinationKey.CATEGORIES, accents.categories),
        MoreMenuEntry(MoreMenuLabels.INCOME_SOURCES, ShellDestinationKey.INCOME_SOURCES, accents.incomeSources),
        MoreMenuEntry(MoreMenuLabels.BUDGETS, ShellDestinationKey.BUDGETS, accents.budgets),
        MoreMenuEntry(MoreMenuLabels.GOALS, ShellDestinationKey.GOALS, accents.goals),
        MoreMenuEntry(MoreMenuLabels.RECURRING, ShellDestinationKey.RECURRING, accents.recurring),
        MoreMenuEntry(MoreMenuLabels.EXCHANGE_RATES, ShellDestinationKey.EXCHANGE_RATES, accents.exchangeRates),
        MoreMenuEntry(MoreMenuLabels.REPORTS, ShellDestinationKey.REPORTS, accent = null),
        MoreMenuEntry(MoreMenuLabels.BACKUP, ShellDestinationKey.BACKUP, accent = null),
        MoreMenuEntry(MoreMenuLabels.SETTINGS, ShellDestinationKey.SETTINGS, accent = null),
    )
}
