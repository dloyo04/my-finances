package com.myfinances.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.money.CurrencyCode
import com.myfinances.money.CurrencyDefinition
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.chip.Chip
import com.myfinances.ui.field.BiyuyoTextField

/**
 * Every user-facing string on this screen, in one place.
 *
 * Not a resource bundle yet — the app ships one language and adding a
 * localization layer for a single locale is machinery without a user. Gathered
 * here anyway so that the day it needs one, the strings are already in a single
 * file rather than scattered through the layout. The tests read from here too,
 * so a wording change cannot silently break them.
 */
object OnboardingLabels {
    const val TITLE = "Bienvenido a Biyuyo"
    const val SUBTITLE = "Configuremos tu primera cuenta. Podés cambiar todo después."
    const val ACCOUNT_NAME = "Nombre de la cuenta"
    const val ACCOUNT_NAME_HINT = "Cuenta corriente"
    const val OPENING_BALANCE = "Saldo inicial"
    const val OPENING_BALANCE_HINT = "0,00"
    const val CURRENCY = "Moneda base"
    const val CURRENCY_SUPPORT = "Es la moneda en la que vas a ver tus totales."
    const val INCOME_SOURCE = "Fuente de ingreso (opcional)"
    const val INCOME_SOURCE_HINT = "Sueldo"
    const val SUBMIT = "Empezar"
    const val SUBMITTING = "Creando…"
    const val COMPLETED = "Todo listo"
    const val COMPLETED_DETAIL = "Ya podés empezar a registrar tus movimientos."
    const val CONTINUE = "Continuar"

    /**
     * One message per CAUSE. An exhaustive `when` with no `else`, like
     * [failureMessage] — a fourth cause must break the build rather than inherit
     * whichever message happened to be first.
     */
    fun balanceMessage(problem: BalanceProblem): String = when (problem) {
        BalanceProblem.Ambiguous ->
            "\"1.500\" puede leerse como mil quinientos o como uno con cinco. " +
                "Escribilo sin punto — 1500 — o con decimales, 1500,00."
        BalanceProblem.NotANumber ->
            "Escribí solo números, con coma o punto para los decimales."
        BalanceProblem.Negative ->
            "El saldo inicial no puede ser negativo. Si la cuenta está en rojo, " +
                "cargá 0 y registrá la deuda como un movimiento."
    }

    /**
     * Turns a failed [SetupResult.Step] into something the user can act on.
     *
     * An exhaustive `when` with no `else`, deliberately: adding a fifth step to
     * the domain must break this build rather than quietly reuse another step's
     * message and tell the user the wrong thing to retry.
     */
    fun failureMessage(step: SetupResult.Step): String = when (step) {
        SetupResult.Step.CATEGORY_SEED ->
            "No pudimos crear las categorías iniciales. Probá de nuevo."
        SetupResult.Step.ACCOUNT ->
            "No pudimos crear la cuenta. Revisá el nombre y el saldo, y probá de nuevo."
        SetupResult.Step.BASE_CURRENCY ->
            "Creamos la cuenta, pero no pudimos guardar la moneda base. Probá de nuevo."
        SetupResult.Step.INCOME_SOURCE ->
            "Creamos la cuenta, pero no pudimos guardar la fuente de ingreso. Probá de nuevo."
        SetupResult.Step.COMPLETION ->
            "Guardamos todo, pero no pudimos dejar registrado que terminaste. Probá de nuevo."
    }
}

/**
 * The first-run form.
 *
 * Dumb, like the component kit it is built from: it renders [state] and reports
 * edits through [onFormChange]. It decides nothing about validity — that lives
 * in [OnboardingViewModel], which is where it can be tested without a Compose
 * tree.
 */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onFormChange: (OnboardingForm) -> Unit,
    onSubmit: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors

    if (state.step == OnboardingStep.Completed) {
        Column(
            modifier = modifier.fillMaxSize().padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            BasicText(text = OnboardingLabels.COMPLETED, style = typography.headline)
            BasicText(
                text = OnboardingLabels.COMPLETED_DETAIL,
                style = typography.body.copy(color = colors.onSurfaceVariant),
            )
            // The hand-off to the shell is the user's tap, not a timer or an
            // effect firing on the state change. An automatic jump makes the
            // confirmation a flash nobody reads, and leaves the one screen that
            // says setup WORKED unreachable in practice.
            FilledButton(
                label = OnboardingLabels.CONTINUE,
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }

    val scrollState = rememberScrollState()

    // The banner below renders ABOVE the fields, but the button that produces it
    // sits at the bottom of a scrolling form — so on a short screen the user taps
    // Empezar and sees absolutely nothing change. Found by a test that asserted
    // the message was visible rather than merely present.
    LaunchedEffect(state.failedStep) {
        if (state.failedStep != null) scrollState.animateScrollTo(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = OnboardingLabels.TITLE, style = typography.headline)
        BasicText(
            text = OnboardingLabels.SUBTITLE,
            style = typography.body.copy(color = colors.onSurfaceVariant),
        )

        // The failure banner sits ABOVE the fields, not under the button: the
        // user's next action is to fix an input, and a message below the fold
        // of a scrolling form is a message nobody reads.
        state.failedStep?.let { step ->
            BasicText(
                text = OnboardingLabels.failureMessage(step),
                style = typography.body.copy(color = BiyuyoTheme.semanticColors.destructive.fg),
            )
        }

        BiyuyoTextField(
            value = state.form.accountName,
            onValueChange = { onFormChange(state.form.copy(accountName = it)) },
            label = OnboardingLabels.ACCOUNT_NAME,
            placeholder = OnboardingLabels.ACCOUNT_NAME_HINT,
        )

        BiyuyoTextField(
            value = state.form.openingBalance,
            onValueChange = { onFormChange(state.form.copy(openingBalance = it)) },
            label = OnboardingLabels.OPENING_BALANCE,
            placeholder = OnboardingLabels.OPENING_BALANCE_HINT,
            keyboardType = KeyboardType.Decimal,
            isError = state.balanceProblem != null,
            supportingText = state.balanceProblem?.let { OnboardingLabels.balanceMessage(it) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BasicText(
                text = OnboardingLabels.CURRENCY,
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                // Chips rather than a dropdown: the catalog is short enough to
                // show in full, and a first-run screen should not open a second
                // surface over itself to answer one question.
                CurrencyDefinition.all.forEach { definition ->
                    val code = CurrencyCode(definition.code)
                    Chip(
                        label = definition.code,
                        selected = state.form.baseCurrency == code,
                        onClick = { onFormChange(state.form.copy(baseCurrency = code)) },
                    )
                }
            }
            BasicText(
                text = OnboardingLabels.CURRENCY_SUPPORT,
                // `onSurfaceVariant`, not `onSurface3`. The design system's contrast
                // suite records the forward rule — captions on glass never use
                // `onSurface3` — and the number behind it: 3.49:1 over pure white,
                // below even the 3:1 tertiary bar, and verified only over flat
                // `surface`/`background`. This screen ships on the glass tier over a
                // mesh, and this is the line that explains what "moneda base" means.
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
        }

        BiyuyoTextField(
            value = state.form.incomeSourceName,
            onValueChange = { onFormChange(state.form.copy(incomeSourceName = it)) },
            label = OnboardingLabels.INCOME_SOURCE,
            placeholder = OnboardingLabels.INCOME_SOURCE_HINT,
            imeAction = ImeAction.Done,
        )

        FilledButton(
            label = if (state.isSubmitting) OnboardingLabels.SUBMITTING else OnboardingLabels.SUBMIT,
            onClick = onSubmit,
            // The same guard the ViewModel applies, mirrored here so the control
            // LOOKS unavailable as well as behaving that way. The ViewModel keeps
            // its own check because this is not the only possible caller.
            enabled = state.canSubmit,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
