package com.nomoney.feature.ledger.debtposition

import com.nomoney.ui.chip.PixelCurrencyChoice
import com.nomoney.ui.chip.PixelSelectionRow
import com.nomoney.ui.chip.PixelSelectionList
import com.nomoney.money.MoneyDisplayFormatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CalendarBlank
import com.adamglin.phosphoricons.regular.Trash
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovementKind
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.CurrencyDefinition
import com.nomoney.money.Money
import com.nomoney.ui.button.PrimaryCtaButton
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.chip.PixelActionChip
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.field.NoMoneyTextField
import com.nomoney.ui.form.rememberDatePickerLauncher
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.AlertTone
import com.nomoney.ui.modal.NoMoneyAlertDialog
import com.nomoney.ui.modal.NothingFullScreenForm
import kotlinx.datetime.LocalDate

/** Active tab indicator dot diameter (`4dp`). */
private val debtFormTabDotSize: Dp = 4.dp

/** Calibrated gap between Nothing tab label and active dot (`3dp`). */
private val debtFormTabDotGap: Dp = 3.dp

/** The caller retains the draft and controls when a failed save is shown. */
@Composable
fun DebtCreationFormScreen(
    draft: DebtCreationDraft,
    showErrors: Boolean,
    onDraftChange: (DebtCreationDraft) -> Unit,
    onBack: () -> Unit,
    onInvalid: () -> Unit,
    onCreate: (DebtCommitment) -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val validation = validateDebtCreation(draft)
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    NothingFullScreenForm(
        visible = true,
        title = "NUEVO COMPROMISO",
        onDismiss = { if (!busy) onBack() },
        modifier = modifier,
        bottomBar = {
            PrimaryCtaButton(
                label = if (busy) "Guardando…" else "Crear compromiso",
                enabled = !busy,
                onClick = {
                    when (validation) {
                        is DebtFormResult.Valid -> onCreate(validation.value)
                        is DebtFormResult.Invalid -> onInvalid()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        BasicText(
            text = "Crear un compromiso no mueve saldo. Las entregas y pagos reales se vinculan después.",
            style = typography.body.copy(color = colors.onSurfaceVariant),
        )

        // Borderless Nothing OS Direction Tabs with 4dp Signal Red active dot
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BasicText("DIRECCIÓN", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    DebtDirection.OWE to "↓ ME PRESTAN",
                    DebtDirection.OWED_TO_ME to "↑ PRESTO",
                ).forEach { (dir, label) ->
                    val selected = draft.direction == dir
                    Column(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { if (!busy) onDraftChange(draft.copy(direction = dir)) },
                            )
                            .padding(vertical = spacing.xs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(debtFormTabDotGap),
                    ) {
                        BasicText(
                            text = label,
                            style = typography.monoLabel.copy(
                                fontSize = 11.sp,
                                color = if (selected) colors.onSurface else colors.onSurface3,
                            ),
                        )
                        if (selected) {
                            Box(modifier = Modifier.size(debtFormTabDotSize).background(colors.primary, CircleShape))
                        } else {
                            Spacer(modifier = Modifier.size(debtFormTabDotSize))
                        }
                    }
                }
            }
        }

        NoMoneyTextField(
            value = draft.counterpartyName,
            onValueChange = { if (!busy) onDraftChange(draft.copy(counterpartyName = it)) },
            label = "PERSONA O CONTRAPARTE",
            placeholder = "Ej. Gabriela",
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            BasicText("MONEDA DEL COMPROMISO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                CurrencyDefinition.all.forEach { currency ->
                    PixelCurrencyChoice(
                        label = currency.code,
                        selected = currency.code == draft.currency.value,
                        enabled = !busy,
                        onClick = { if (!busy) onDraftChange(draft.copy(currency = CurrencyCode(currency.code))) },
                    )
                }
            }
        }

        NoMoneyTextField(
            value = draft.amount,
            onValueChange = { if (!busy) onDraftChange(draft.copy(amount = it)) },
            label = "MONTO ACORDADO (${draft.currency.value})",
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal,
        )

        DebtFormError(showErrors, validation)
    }
}

@Composable
internal fun DebtEditFormScreen(
    draft: DebtCreationDraft,
    delivered: Money,
    showErrors: Boolean,
    busy: Boolean,
    onDraftChange: (DebtCreationDraft) -> Unit,
    onBack: () -> Unit,
    onInvalid: () -> Unit,
    onSave: (DebtCommitment) -> Unit,
) {
    val validation = validateDebtEdit(draft, delivered)
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val dirText = if (draft.direction == DebtDirection.OWE) "↓ ME PRESTAN" else "↑ PRESTO"

    NothingFullScreenForm(
        visible = true,
        title = "EDITAR COMPROMISO",
        onDismiss = { if (!busy) onBack() },
        bottomBar = {
            PrimaryCtaButton(
                label = if (busy) "Guardando…" else "Guardar cambios",
                enabled = !busy,
                onClick = {
                    when (validation) {
                        is DebtFormResult.Valid -> onSave(validation.value)
                        is DebtFormResult.Invalid -> onInvalid()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        BasicText(
            text = "$dirText · MONEDA FIJA ${draft.currency.value}",
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
        )
        NoMoneyTextField(
            value = draft.counterpartyName,
            onValueChange = { if (!busy) onDraftChange(draft.copy(counterpartyName = it)) },
            label = "PERSONA O CONTRAPARTE",
        )
        NoMoneyTextField(
            value = draft.amount,
            onValueChange = { if (!busy) onDraftChange(draft.copy(amount = it)) },
            label = "MONTO ACORDADO (${draft.currency.value})",
            supportingText = if (delivered.amount > BigDecimal.ZERO) {
                "Mínimo permitido según entregas registradas: ${MoneyDisplayFormatter.compact(delivered, privacyHidden = false)}."
            } else {
                null
            },
            keyboardType = KeyboardType.Decimal,
        )
        DebtFormError(showErrors, validation)
    }
}

/** Cross-currency amounts are confirmed separately; the caller retains the draft. */
@Composable
fun DebtMovementFormScreen(
    commitment: DebtCommitment,
    kind: DebtMovementKind,
    draft: DebtMovementDraft,
    accounts: List<DebtAccountOption>,
    today: LocalDate,
    showErrors: Boolean,
    onDraftChange: (DebtMovementDraft) -> Unit,
    onBack: () -> Unit,
    onInvalid: () -> Unit,
    onSubmit: (DebtMovementSubmission) -> Unit,
    modifier: Modifier = Modifier,
    editing: Boolean = false,
    busy: Boolean = false,
    onDelete: (() -> Unit)? = null,
    dailyRate: (CurrencyCode, CurrencyCode) -> String? = { _, _ -> null },
) {
    val validation = validateDebtMovement(draft, commitment, kind, accounts, today)
    val account = accounts.singleOrNull { it.id == draft.accountId }
    val crossCurrency = account != null && account.currency != commitment.promised.currency
    val suggestedDailyRate = account?.takeIf { crossCurrency }?.let { dailyRate(it.currency, commitment.promised.currency) }
    val expected = expectedDebtEquivalent(draft, commitment, accounts)

    LaunchedEffect(account?.id, crossCurrency, suggestedDailyRate) {
        if (!editing && crossCurrency && draft.rate.isBlank() && !suggestedDailyRate.isNullOrBlank()) {
            onDraftChange(applyDebtRateSuggestion(draft, suggestedDailyRate))
        }
    }
    val openCalendar = rememberDatePickerLauncher(draft.date) { if (!busy) onDraftChange(draft.copy(date = it)) }
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    val style = LocalSurfaceStyle.current
    var confirmingDelete by remember { mutableStateOf(false) }

    val baseTitle = when (kind) {
        DebtMovementKind.DELIVERY -> if (editing) "Editar entrega" else "Registrar entrega"
        DebtMovementKind.REPAYMENT -> when {
            editing && commitment.direction == DebtDirection.OWE -> "Editar pago"
            editing -> "Editar cobro"
            commitment.direction == DebtDirection.OWE -> "Registrar pago"
            else -> "Registrar cobro"
        }
    }

    Box(modifier = modifier) {
        NothingFullScreenForm(
            visible = true,
            title = baseTitle.uppercase(),
            onDismiss = { if (!busy) onBack() },
            bottomBar = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    PrimaryCtaButton(
                        label = if (busy) "Guardando…" else if (editing) "Guardar cambios" else baseTitle,
                        enabled = !busy,
                        onClick = {
                            when (validation) {
                                is DebtFormResult.Valid -> onSubmit(validation.value)
                                is DebtFormResult.Invalid -> onInvalid()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (editing && onDelete != null) {
                        TextButton(
                            label = "Eliminar movimiento vinculado",
                            enabled = !busy,
                            tint = semantic.destructive.fg,
                            leadingIcon = PhosphorIcons.Regular.Trash,
                            onClick = { confirmingDelete = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                BasicText(
                    text = "CONTRAPARTE · ${commitment.promised.currency.value}",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
                BasicText(
                    text = commitment.counterpartyName,
                    style = typography.headline.copy(color = colors.onSurface),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                BasicText("CUENTA DEL MOVIMIENTO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                if (accounts.isEmpty()) {
                    BasicText("No hay cuentas disponibles.", style = typography.body.copy(color = colors.onSurfaceVariant))
                } else {
                    PixelSelectionList {
                        accounts.forEach { option ->
                            PixelSelectionRow(
                                title = option.name,
                                trailingMeta = option.currency.value,
                                selected = option.id == draft.accountId,
                                enabled = !busy,
                                onClick = {
                                    if (!busy) {
                                        val selectedDraft = selectDebtAccount(draft, account, option, commitment.promised.currency)
                                        val nextDraft = if (option.currency != commitment.promised.currency) {
                                            applyDebtRateSuggestion(selectedDraft, dailyRate(option.currency, commitment.promised.currency))
                                        } else {
                                            selectedDraft
                                        }
                                        onDraftChange(nextDraft)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Nothing OS Translucent Calendar Trigger
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                BasicText("FECHA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(style.surfaceModifier(shapes.formCard, SurfaceRole.Card))
                        .clickable(enabled = !busy, onClick = openCalendar)
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = draft.date?.let(::formatDebtShortDate) ?: "Seleccionar fecha",
                        style = typography.monoLabel.copy(
                            fontSize = 12.sp,
                            color = if (draft.date != null) colors.onSurface else colors.onSurface3,
                        ),
                    )
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.CalendarBlank,
                        contentDescription = "Abrir calendario",
                        tint = colors.onSurfaceVariant,
                        size = 18.dp,
                    )
                }
            }

            NoMoneyTextField(
                value = draft.actualAmount,
                onValueChange = { if (!busy) onDraftChange(changeDebtActualAmount(draft, it)) },
                label = if (crossCurrency && account != null) {
                    "MONTO EN CUENTA (${account.currency.value})"
                } else {
                    "MONTO (${account?.currency?.value ?: commitment.promised.currency.value})"
                },
                supportingText = if (crossCurrency && account != null) {
                    "Importe que entra o sale realmente de ${account.name}."
                } else {
                    null
                },
                placeholder = "0.00",
                keyboardType = KeyboardType.Decimal,
            )

            AnimatedVisibility(
                visible = crossCurrency,
                enter = fadeIn(tween(motion.quick, easing = motion.enter)),
                exit = fadeOut(tween(motion.quick, easing = motion.exit)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    NothingDottedHorizontalDivider()
                    NoMoneyTextField(
                        value = draft.rate,
                        onValueChange = { if (!busy) onDraftChange(changeDebtRate(draft, it)) },
                        label = "TASA DE CAMBIO (1 ${account?.currency?.value ?: ""} → ${commitment.promised.currency.value})",
                        placeholder = suggestedDailyRate ?: "0.00",
                        supportingText = "Editable. Cuántos ${commitment.promised.currency.value} equivale 1 ${account?.currency?.value ?: "unidad"}.",
                        keyboardType = KeyboardType.Decimal,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        if (!suggestedDailyRate.isNullOrBlank()) {
                            PixelActionChip(
                                label = "Tasa del día · $suggestedDailyRate",
                                highlighted = draft.rate == suggestedDailyRate,
                                enabled = !busy,
                                onClick = {
                                    onDraftChange(changeDebtRate(draft, suggestedDailyRate))
                                },
                            )
                        }
                        PixelActionChip(
                            label = if (draft.commitmentAmount.isNotEmpty()) "Equivalente aplicado" else "Aplicar equivalente",
                            highlighted = draft.commitmentAmount.isNotEmpty(),
                            enabled = !busy && expected != null,
                            onClick = {
                                onDraftChange(confirmDebtEquivalent(draft, commitment, accounts))
                            },
                        )
                    }
                    BasicText(
                        text = expected?.let { "EQUIVALENTE EN DEUDA · ${MoneyDisplayFormatter.compact(it, privacyHidden = false)}" }
                            ?: "INGRESA MONTO Y TASA PARA CALCULAR EL EQUIVALENTE EN ${commitment.promised.currency.value}",
                        style = typography.monoLabel.copy(
                            color = if (draft.commitmentAmount.isNotEmpty()) colors.onSurface else colors.onSurfaceVariant,
                        ),
                    )
                }
            }

            DebtFormError(showErrors, validation)
        }

        if (editing && onDelete != null) {
            NoMoneyAlertDialog(
                visible = confirmingDelete,
                icon = PhosphorIcons.Regular.Trash,
                title = "Eliminar movimiento",
                message = "Se archivará este asiento de caja y la posición pendiente del compromiso se actualizará de forma atómica.",
                confirmLabel = "Eliminar",
                cancelLabel = "Cancelar",
                tone = AlertTone.Destructive,
                onConfirm = {
                    confirmingDelete = false
                    onDelete()
                },
                onDismiss = { confirmingDelete = false },
            )
        }
    }
}

/** The kit has no standalone animated error text; the form owns its validation message. */
@Composable
private fun DebtFormError(showErrors: Boolean, validation: DebtFormResult<*>) {
    val motion = NoMoneyTheme.motion
    AnimatedVisibility(
        visible = showErrors && validation is DebtFormResult.Invalid,
        enter = fadeIn(tween(motion.quick, easing = motion.enter)),
        exit = fadeOut(tween(motion.quick, easing = motion.exit)),
    ) {
        if (validation is DebtFormResult.Invalid) {
            BasicText(
                text = validation.message.uppercase(),
                style = NoMoneyTheme.typography.monoLabel.copy(color = NoMoneyTheme.colors.primary),
            )
        }
    }
}
