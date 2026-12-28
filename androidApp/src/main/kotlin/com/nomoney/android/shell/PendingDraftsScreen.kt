package com.nomoney.android.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretLeft
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.android.notifications.PendingBankDraft
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.ui.button.HeaderCreatePill
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.divider.NothingDottedVerticalDivider
import com.nomoney.ui.feedback.LocalPrivacyHidden
import com.nomoney.ui.icon.NoMoneyIcon

/** Standard Nothing OS sub-screen circular back disc (`40dp`, matching Budgets/Goals/Reports/Debts). */
private val draftsHeaderDiscSize: Dp = 40.dp

/** Header & timeline status dot diameter (`6dp`). */
private val draftsDotSize: Dp = 6.dp

private fun formatDraftDisplayAmount(draft: PendingBankDraft, hidden: Boolean): String {
    val isIncome = draft.mode == "INCOME"
    val sign = if (isIncome) "+" else "−"
    val parsed = runCatching {
        val dec = BigDecimal.parseString(draft.amount.trim().replace(',', '.'))
        MoneyDisplayFormatter.format(Money(dec.abs(), CurrencyCode(draft.currency)))
    }.getOrNull()
    return if (parsed != null) {
        if (hidden) "$sign ${parsed.symbol} •••" else "$sign ${parsed.symbol} ${parsed.amount}"
    } else {
        if (hidden) "$sign ${draft.currency} •••" else "$sign ${draft.currency} ${draft.amount}"
    }
}

/**
 * Flat Nothing OS Pending Drafts logbook (`03-bitacora.html`) directly on the dot-matrix canvas:
 * zero nested cards, Ndot57 header with Signal Red dot, and vertical dotted timeline rail.
 */
@Composable
fun PendingDraftsScreen(
    drafts: List<PendingBankDraft>,
    onBack: () -> Unit,
    onConfirm: (PendingBankDraft) -> Unit,
    onDiscard: (String) -> Unit,
    statementImport: @Composable (() -> Unit)? = null,
) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current
    val hidden = LocalPrivacyHidden.current
    val motion = NoMoneyTheme.motion
    var page by remember { mutableIntStateOf(0) }
    val pageSize = 20
    val lastPage = ((drafts.size - 1).coerceAtLeast(0)) / pageSize
    val currentPage = page.coerceAtMost(lastPage)
    val pageDrafts = drafts.drop(currentPage * pageSize).take(pageSize)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        // Header: [CaretLeft] + 6dp Signal Red dot + Ndot57 "POR CONFIRMAR"
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(draftsHeaderDiscSize)
                    .then(style.surfaceModifier(CircleShape, SurfaceRole.Card))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.CaretLeft,
                    contentDescription = "Volver",
                    tint = colors.onSurface,
                    size = 18.dp,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(modifier = Modifier.size(draftsDotSize).background(colors.primary, CircleShape))
                BasicText(
                    text = "POR CONFIRMAR",
                    style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                )
            }
        }

        BasicText(
            text = "Revisa los movimientos detectados por notificaciones, voz o importación antes de anotarlos en tu libro.",
            style = typography.body.copy(color = colors.onSurfaceVariant),
        )

        statementImport?.invoke()

        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("BORRADORES", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                BasicText(
                    text = "${drafts.size.toString().padStart(2, '0')} PENDIENTES",
                    style = typography.monoLabel.copy(color = colors.onSurface3),
                )
            }
            NothingDottedHorizontalDivider()

            AnimatedContent(
                targetState = pageDrafts,
                transitionSpec = {
                    fadeIn(tween(motion.standard, easing = motion.enter)) togetherWith
                        fadeOut(tween(motion.standard, easing = motion.exit))
                },
                label = "pending drafts",
            ) { visibleDrafts ->
                if (visibleDrafts.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        BasicText("TODO AL DÍA", style = typography.monoLabel.copy(color = colors.primary))
                        BasicText("Sin pendientes", style = typography.title.copy(color = colors.onSurface))
                        BasicText(
                            text = "Los movimientos detectados aparecerán aquí para que puedas revisarlos.",
                            style = typography.body.copy(color = colors.onSurfaceVariant),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        visibleDrafts.forEach { draft ->
                            val isIncome = draft.mode == "INCOME"
                            val accent = if (isIncome) semantic.income.fg else colors.primary
                            val kindTag = if (isIncome) "↑ INGRESO" else "↓ GASTO"
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxHeight().padding(top = spacing.xs),
                                    ) {
                                        Box(modifier = Modifier.size(draftsDotSize).background(accent, CircleShape))
                                        NothingDottedVerticalDivider(modifier = Modifier.weight(1f))
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = spacing.md, bottom = spacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            BasicText(
                                                text = draft.bankName.uppercase(),
                                                style = typography.monoLabel.copy(color = accent),
                                            )
                                            BasicText(
                                                text = "$kindTag · ${draft.currency}",
                                                style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurface3),
                                            )
                                        }
                                        BasicText(
                                            text = formatDraftDisplayAmount(draft, hidden),
                                            style = typography.display.copy(
                                                fontSize = 24.sp,
                                                color = if (isIncome) semantic.income.fg else colors.onSurface,
                                            ),
                                        )
                                        draft.note?.takeIf { it.isNotBlank() }?.let {
                                            BasicText(
                                                text = it,
                                                style = typography.body.copy(color = colors.onSurfaceVariant),
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = spacing.xs),
                                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            HeaderCreatePill(
                                                label = "Anotar",
                                                onClick = { onConfirm(draft) },
                                            )
                                            TextButton(
                                                label = "Descartar",
                                                tint = NoMoneyTheme.semanticColors.destructive.fg,
                                                onClick = { onDiscard(draft.id) },
                                            )
                                        }
                                    }
                                }
                                NothingDottedHorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
        if (lastPage > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                TextButton("Anterior", onClick = { page = currentPage - 1 }, enabled = currentPage > 0)
                BasicText("${currentPage + 1}/${lastPage + 1}", style = typography.monoLabel)
                TextButton("Siguiente", onClick = { page = currentPage + 1 }, enabled = currentPage < lastPage)
            }
        }
        Spacer(Modifier.height(dockClearance + spacing.xl))
    }
}
