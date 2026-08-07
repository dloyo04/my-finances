package com.myfinances.feature.ledger

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.myfinances.designsystem.color.BiyuyoSemanticColors
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.ledger.domain.EntryType

/**
 * [com.myfinances.ui.entry.EntryRow]'s icon/color pair for one [EntryType] —
 * see [entryVisuals]. [tint] and [containerColor] are always resolved FROM
 * [BiyuyoSemanticColors] at the call site, never a literal — this type only
 * carries the already-token-sourced value one call deeper, the same "caller
 * resolves the token, component only carries/paints it" split
 * [com.myfinances.ui.entry.EntryRow.iconContainerColor] itself documents.
 *
 * Carries no rendered copy: a type-to-label mapping is a screen's own
 * concern (`DashboardLabels.entryTypeLabel`), not this shared visuals lookup
 * — a screen consuming this may already have a different label to show for
 * the same [EntryType].
 */
internal data class EntryVisuals(
    val icon: ImageVector,
    val tint: Color,
    val containerColor: Color?,
)

/**
 * Resolves the icon and semantic color pair for [entryType] — pure, so the
 * mapping is testable (and triangulable) without a Compose host. `internal`
 * so both [DashboardScreen] and the transaction list screen consume the same
 * single mapping rather than each carrying its own copy.
 */
internal fun entryVisuals(entryType: EntryType, semanticColors: BiyuyoSemanticColors): EntryVisuals = when (entryType) {
    EntryType.INCOME -> EntryVisuals(
        icon = BiyuyoSemanticIcons.income,
        tint = semanticColors.income.fg,
        containerColor = semanticColors.income.bg,
    )
    EntryType.EXPENSE -> EntryVisuals(
        icon = BiyuyoSemanticIcons.expense,
        tint = semanticColors.expense.fg,
        containerColor = semanticColors.expense.bg,
    )
    EntryType.TRANSFER -> EntryVisuals(
        icon = BiyuyoSemanticIcons.transfer,
        tint = semanticColors.transfer.fg,
        containerColor = semanticColors.transfer.bg,
    )
    EntryType.ADJUSTMENT -> EntryVisuals(
        icon = BiyuyoSemanticIcons.adjustment,
        tint = semanticColors.adjustment.fg,
        containerColor = semanticColors.adjustment.bg,
    )
}
