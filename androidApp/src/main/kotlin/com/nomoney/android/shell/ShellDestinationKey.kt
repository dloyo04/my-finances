package com.nomoney.android.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.ChartBar
import com.adamglin.phosphoricons.regular.ChatCircleText
import com.adamglin.phosphoricons.regular.Clock
import com.adamglin.phosphoricons.regular.CloudArrowUp
import com.adamglin.phosphoricons.regular.FileArrowUp
import com.adamglin.phosphoricons.regular.Handshake
import com.adamglin.phosphoricons.regular.CurrencyCircleDollar
import com.adamglin.phosphoricons.regular.Gear
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.PiggyBank
import com.adamglin.phosphoricons.regular.PlugsConnected
import com.adamglin.phosphoricons.regular.Repeat
import com.adamglin.phosphoricons.regular.SealPercent
import com.adamglin.phosphoricons.regular.ShoppingCart
import com.adamglin.phosphoricons.regular.SquaresFour
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.Wallet
import com.nomoney.designsystem.NoMoneyTheme

/**
 * Every management destination the "Más" menu can open.
 *
 * An enum rather than the serializable route objects the [NoMoneyShell] graph
 * uses, because eight of these nine have no screen yet: they all resolve to the
 * same placeholder, and the key is what tells that placeholder WHICH
 * destination it is standing in for. When a real screen lands, its key stops
 * routing to the placeholder and starts routing to it — the menu never changes.
 */
enum class ShellDestinationKey {
    ACCOUNTS,
    PENDING_DRAFTS,
    STATEMENT_IMPORT,
    ASSISTANT_CHAT,
    MCP_SERVER,
    CATEGORIES,
    INCOME_SOURCES,
    BUDGETS,
    DEBTS,
    SHOPPING_LIST,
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
        ShellDestinationKey.PENDING_DRAFTS -> PhosphorIcons.Regular.Clock
        ShellDestinationKey.STATEMENT_IMPORT -> PhosphorIcons.Regular.FileArrowUp
        ShellDestinationKey.ASSISTANT_CHAT -> PhosphorIcons.Regular.ChatCircleText
        ShellDestinationKey.MCP_SERVER -> PhosphorIcons.Regular.PlugsConnected
        ShellDestinationKey.ACCOUNTS -> PhosphorIcons.Regular.Bank
        ShellDestinationKey.CATEGORIES -> PhosphorIcons.Regular.Tag
        ShellDestinationKey.INCOME_SOURCES -> PhosphorIcons.Regular.SealPercent
        ShellDestinationKey.BUDGETS -> PhosphorIcons.Regular.Wallet
        ShellDestinationKey.DEBTS -> PhosphorIcons.Regular.Handshake
        ShellDestinationKey.SHOPPING_LIST -> PhosphorIcons.Regular.ShoppingCart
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
    ShellDestinationKey.PENDING_DRAFTS -> "Por confirmar"
    ShellDestinationKey.STATEMENT_IMPORT -> "Importar estados"
    ShellDestinationKey.ASSISTANT_CHAT -> "Asistente IA"
    ShellDestinationKey.MCP_SERVER -> "Servidor MCP"
    ShellDestinationKey.ACCOUNTS -> ShellLabels.ACCOUNTS
    ShellDestinationKey.CATEGORIES -> MoreMenuLabels.CATEGORIES
    ShellDestinationKey.INCOME_SOURCES -> MoreMenuLabels.INCOME_SOURCES
    ShellDestinationKey.BUDGETS -> MoreMenuLabels.BUDGETS
    ShellDestinationKey.DEBTS -> MoreMenuLabels.DEBTS
    ShellDestinationKey.SHOPPING_LIST -> MoreMenuLabels.SHOPPING_LIST
    ShellDestinationKey.GOALS -> MoreMenuLabels.GOALS
    ShellDestinationKey.RECURRING -> MoreMenuLabels.RECURRING
    ShellDestinationKey.EXCHANGE_RATES -> MoreMenuLabels.EXCHANGE_RATES
    ShellDestinationKey.REPORTS -> MoreMenuLabels.REPORTS
    ShellDestinationKey.BACKUP -> MoreMenuLabels.BACKUP
    ShellDestinationKey.SETTINGS -> MoreMenuLabels.SETTINGS
}

/**
 * The menu tiles in display order.
 *
 * Composable because the accents come from the ambient theme, which is what
 * keeps the tiles correct in both light and dark without this list knowing
 * which one is in force.
 */
@Composable
fun moreMenuEntries(
    includeDebts: Boolean = false,
    includeShoppingList: Boolean = false,
    includeStatementImport: Boolean = false,
    includeAssistantChat: Boolean = false,
    includeMcpServer: Boolean = false,
): List<MoreMenuEntry> {
    val accents = NoMoneyTheme.navigationAccents
    return listOf(
        MoreMenuEntry("Por confirmar", ShellDestinationKey.PENDING_DRAFTS, accent = null),
        MoreMenuEntry(MoreMenuLabels.CATEGORIES, ShellDestinationKey.CATEGORIES, accents.categories),
        MoreMenuEntry(MoreMenuLabels.INCOME_SOURCES, ShellDestinationKey.INCOME_SOURCES, accents.incomeSources),
        MoreMenuEntry(MoreMenuLabels.BUDGETS, ShellDestinationKey.BUDGETS, accents.budgets),
        MoreMenuEntry(MoreMenuLabels.GOALS, ShellDestinationKey.GOALS, accents.goals),
        MoreMenuEntry(MoreMenuLabels.RECURRING, ShellDestinationKey.RECURRING, accents.recurring),
        MoreMenuEntry(MoreMenuLabels.REPORTS, ShellDestinationKey.REPORTS, accent = null),
        MoreMenuEntry(MoreMenuLabels.BACKUP, ShellDestinationKey.BACKUP, accent = null),
        MoreMenuEntry(MoreMenuLabels.SETTINGS, ShellDestinationKey.SETTINGS, accent = null),
    ) +
        (if (includeAssistantChat) listOf(MoreMenuEntry("Asistente IA", ShellDestinationKey.ASSISTANT_CHAT, accent = null)) else emptyList()) +
        (if (includeMcpServer) listOf(MoreMenuEntry("Servidor MCP", ShellDestinationKey.MCP_SERVER, accent = null)) else emptyList()) +
        (if (includeStatementImport) listOf(MoreMenuEntry("Importar estados", ShellDestinationKey.STATEMENT_IMPORT, accent = null)) else emptyList()) +
        (if (includeDebts) listOf(MoreMenuEntry(MoreMenuLabels.DEBTS, ShellDestinationKey.DEBTS, accent = null)) else emptyList()) +
        (if (includeShoppingList) listOf(MoreMenuEntry(MoreMenuLabels.SHOPPING_LIST, ShellDestinationKey.SHOPPING_LIST, accent = null)) else emptyList())
}
