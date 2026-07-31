package com.myfinances.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CheckCircle
import com.adamglin.phosphoricons.regular.Coin
import com.adamglin.phosphoricons.regular.PiggyBank
import com.adamglin.phosphoricons.regular.RadioButton
import com.adamglin.phosphoricons.regular.SealPercent
import com.adamglin.phosphoricons.regular.Wallet
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.smallGlyphIconSize
import com.myfinances.designsystem.dimension.stepHeaderIconSize
import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.field.BiyuyoTextField
import com.myfinances.ui.icon.BiyuyoIcon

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
    const val WELCOME_TITLE = "¡Épale! Soy Biyuyo"
    const val WELCOME_SUBTITLE = "Tu cochinito de confianza pa' llevar la cuenta de tu plata sin " +
        "enredos. Vamos a dejar todo listo en un momentico — son solo un par de pasos."
    const val WELCOME_CTA = "Empezar"

    const val CURRENCY_TITLE = "¿En qué moneda piensas tu plata?"
    const val CURRENCY_SUBTITLE_PREFIX = "Es la moneda en la que Biyuyo te muestra tu patrimonio " +
        "total. Elige bien: igual que la moneda de cada cuenta, "
    const val CURRENCY_SUBTITLE_EMPHASIS = "no se puede cambiar después"
    const val CURRENCY_CTA = "Continuar"

    const val ACCOUNT_STEP_LABEL = "Paso 2 de 3"
    const val ACCOUNT_TITLE = "Crea tu primera cuenta"
    const val ACCOUNT_SUBTITLE = "¿Dónde tienes tus riales? Puede ser efectivo, un banco o una " +
        "billetera. Después agregas las que quieras."
    const val ACCOUNT_NAME = "Nombre de la cuenta"
    const val ACCOUNT_NAME_HINT = "Cuenta corriente"
    const val OPENING_BALANCE = "Saldo inicial"
    const val OPENING_BALANCE_HINT = "0,00"
    const val ACCOUNT_CTA = "Crear cuenta"

    const val SOURCE_STEP_LABEL = "Paso 3 de 3 · opcional"
    const val SOURCE_TITLE = "¿De dónde viene tu plata?"
    const val SOURCE_SUBTITLE = "Crea una fuente de ingreso, como tu salario. Es opcional: " +
        "podés agregarla después desde Fuentes de ingreso."
    const val INCOME_SOURCE = "Fuente de ingreso (opcional)"
    const val INCOME_SOURCE_HINT = "Sueldo"
    const val SOURCE_CTA = "Crear fuente"
    const val SOURCE_SKIP = "Saltar por ahora"

    const val ERROR_RETRY = "Reintentar este paso"
    const val CATEGORIES_DONE = "Categorías creadas"
    const val ACCOUNT_DONE = "Cuenta creada"
    const val SOURCE_DONE = "Fuente de ingreso guardada"

    /** The one line in [OnboardingUiState.completedStepLabels] that needs a value baked in. */
    fun currencyDone(code: String): String = "Moneda base guardada · $code"

    const val DONE_TITLE = "¡Quedó fino!"
    const val DONE_SUBTITLE = "Ya está todo listo. Tu cuenta, tu moneda y tus categorías " +
        "quedaron configuradas. Ahora sí, a llevar la cuenta de tu biyuyo."
    const val DONE_CTA = "Ir a mi dashboard"

    const val SUBMITTING = "Creando…"

    /**
     * One message per CAUSE. An exhaustive `when` with no `else` — a fourth cause
     * must break the build rather than inherit whichever message happened to be
     * first.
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
     * Turns a failed [SetupResult.Step] into something the user can act on, and
     * doubles as the Error step's title.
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
 * The three currencies the wizard offers, not [com.myfinances.money.CurrencyDefinition.all]'s
 * full catalog. A first-run screen asking a brand-new user to pick from nine is
 * the full-catalog chip row this replaced; three is what the reference design
 * (`Onboarding.dc.html`) shows, and [OnboardingLabelsTest] pins each code against
 * the real catalog so this list cannot silently drift onto an unsupported one.
 *
 * [tileLabel] is presentation, not the ISO code: Venezuelan users recognize
 * "Bs." far faster than "VES", exactly as the reference design renders it —
 * the other two tiles show their ISO code because that IS how those two are
 * recognized. `CurrencyDefinition` stays untouched; this override lives here,
 * at the one screen that needs it.
 */
internal data class OnboardingCurrencyOption(
    val code: String,
    val tileLabel: String,
    val name: String,
    val sub: String,
)

internal val onboardingCurrencyOptions = listOf(
    OnboardingCurrencyOption(
        code = "USD",
        tileLabel = "USD",
        name = "Dólar estadounidense",
        sub = "La más usada para ahorrar",
    ),
    OnboardingCurrencyOption(
        code = "VES",
        tileLabel = "Bs.",
        name = "Bolívar venezolano",
        sub = "Moneda local",
    ),
    OnboardingCurrencyOption(
        code = "EUR",
        tileLabel = "EUR",
        name = "Euro",
        sub = "Zona euro",
    ),
)

/**
 * The mascot's real footprint on the welcome and completion cards — not a
 * design token, since no other component places art at this scale. Held here
 * so that the day Biyuyito's real artwork replaces this placeholder glyph, the
 * layout around it needs no resizing: `Onboarding.dc.html` renders its welcome
 * mascot at 150x130 and its completion one at 140x122; these are the square
 * footprints each rounds to.
 */
private val welcomeMascotSize = 140.dp
private val completedMascotSize = 130.dp

/**
 * The error step's mascot sits smaller and uncarded — `Onboarding.dc.html`'s
 * own 76x76 box around a 70x61 glyph — a muted acknowledgement rather than the
 * celebratory card [MascotCard] draws for welcome and completion.
 */
private val errorMascotSize = 64.dp

/** The currency tile's leading code/symbol, sized down from [BiyuyoTheme]'s mono `display` style. */
private val currencyTileFontSize = 13.sp

/** The square tile the code/symbol sits inside — a footprint sized for that text, not a token. */
private val currencyTileSize = 42.dp

/** `Onboarding.dc.html`'s own selected-row stroke — thick enough to read as a real selection, not a hairline. */
private val currencyOptionSelectedBorder = 2.dp

/** The unselected row's hairline, matching every other unselected outline in the kit. */
private val currencyOptionUnselectedBorder = 1.dp

/** [OnboardingProgressDots]' own scale — a track this short has no other caller to share a token with. */
private val progressDotSize = 7.dp

/** The Currency step's header icon (Coin) — no second caller yet, so it stays its own constant. */
private val currencyHeaderIconSize = 29.dp

/** The Error step's per-line success glyph (CheckCircle). */
private val successGlyphSize = 17.dp

/**
 * The card a mascot glyph sits inside on the welcome and completion steps —
 * identical decoration on both, so it is factored once instead of duplicated.
 */
@Composable
private fun MascotCard(size: Dp, contentDescription: String, modifier: Modifier = Modifier) {
    val colors = BiyuyoTheme.colors
    Box(
        modifier = modifier
            .background(colors.primary, BiyuyoTheme.shapes.card)
            .padding(BiyuyoTheme.spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.PiggyBank,
            contentDescription = contentDescription,
            tint = onColorFor(colors.primary),
            size = size,
        )
    }
}

/** The 3-dot tracker shown only while collecting Currency/Account/Source — [activeIndex] is 0..2. */
@Composable
private fun OnboardingProgressDots(activeIndex: Int, modifier: Modifier = Modifier) {
    val colors = BiyuyoTheme.colors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.xs)) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .height(progressDotSize)
                    .width(if (index == activeIndex) smallGlyphIconSize else progressDotSize)
                    .background(
                        color = if (index <= activeIndex) colors.primary else colors.outline,
                        shape = BiyuyoTheme.shapes.pill,
                    ),
            )
        }
    }
}

/** One row of [onboardingCurrencyOptions] — a leading code tile, name + sub, a trailing selection glyph. */
@Composable
private fun CurrencyOptionRow(
    option: OnboardingCurrencyOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = BiyuyoTheme.shapes.card

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(
                width = if (selected) currencyOptionSelectedBorder else currencyOptionUnselectedBorder,
                color = if (selected) colors.primary else colors.outline,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(currencyTileSize)
                .background(colors.surfaceVariant, BiyuyoTheme.shapes.iconTile),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = option.tileLabel,
                style = typography.display.copy(fontSize = currencyTileFontSize, color = colors.onSurface),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            BasicText(text = option.name, style = typography.body.copy(color = colors.onSurface))
            BasicText(text = option.sub, style = typography.caption.copy(color = colors.onSurface3))
        }
        BiyuyoIcon(
            icon = if (selected) PhosphorIcons.Regular.CheckCircle else PhosphorIcons.Regular.RadioButton,
            // The check/ring shape IS the non-color signal the "never color alone"
            // rule asks for, but a screen reader cannot see a shape — so selection
            // is named here too, not left to the icon's tint alone.
            contentDescription = if (selected) "Seleccionada" else null,
            tint = if (selected) colors.primary else colors.onSurface3,
            size = smallGlyphIconSize,
        )
    }
}

/**
 * The layout every step shares: a content area (scrollable for data-entry steps,
 * centered for hero/confirmation ones) with the step's call-to-action pinned
 * below it — never inside the scroll, so the button is never lost off-screen on
 * a short device the way the single-screen form's failure banner once was.
 */
@Composable
private fun StepScaffold(
    scrollable: Boolean,
    footer: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = BiyuyoTheme.spacing
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .let { if (scrollable) it.verticalScroll(rememberScrollState()) else it }
                .padding(spacing.lg),
            verticalArrangement = if (scrollable) Arrangement.spacedBy(spacing.md) else Arrangement.Center,
            horizontalAlignment = if (scrollable) Alignment.Start else Alignment.CenterHorizontally,
            content = content,
        )
        Column(
            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            content = footer,
        )
    }
}

@Composable
private fun WelcomeStepBody(onStart: () -> Unit) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    StepScaffold(
        scrollable = false,
        footer = {
            FilledButton(label = OnboardingLabels.WELCOME_CTA, onClick = onStart, modifier = Modifier.fillMaxWidth())
        },
    ) {
        MascotCard(size = welcomeMascotSize, contentDescription = "Biyuyo")
        BasicText(text = OnboardingLabels.WELCOME_TITLE, style = typography.headline)
        BasicText(
            text = OnboardingLabels.WELCOME_SUBTITLE,
            style = typography.body.copy(color = colors.onSurfaceVariant),
        )
    }
}

@Composable
private fun CurrencyStepBody(
    form: OnboardingForm,
    onFormChange: (OnboardingForm) -> Unit,
    canContinue: Boolean,
    onContinue: () -> Unit,
) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val subtitle = buildAnnotatedString {
        append(OnboardingLabels.CURRENCY_SUBTITLE_PREFIX)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.onSurface)) {
            append(OnboardingLabels.CURRENCY_SUBTITLE_EMPHASIS)
        }
        append(".")
    }

    StepScaffold(
        scrollable = true,
        footer = {
            FilledButton(
                label = OnboardingLabels.CURRENCY_CTA,
                onClick = onContinue,
                enabled = canContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.Coin,
            contentDescription = null,
            tint = colors.primary,
            size = currencyHeaderIconSize,
        )
        BasicText(text = OnboardingLabels.CURRENCY_TITLE, style = typography.headline)
        BasicText(text = subtitle, style = typography.caption.copy(color = colors.onSurfaceVariant))
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            onboardingCurrencyOptions.forEach { option ->
                CurrencyOptionRow(
                    option = option,
                    selected = form.baseCurrency == CurrencyCode(option.code),
                    onClick = { onFormChange(form.copy(baseCurrency = CurrencyCode(option.code))) },
                )
            }
        }
    }
}

@Composable
private fun AccountStepBody(
    form: OnboardingForm,
    balanceProblem: BalanceProblem?,
    onFormChange: (OnboardingForm) -> Unit,
    canContinue: Boolean,
    onContinue: () -> Unit,
) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors

    StepScaffold(
        scrollable = true,
        footer = {
            FilledButton(
                label = OnboardingLabels.ACCOUNT_CTA,
                onClick = onContinue,
                enabled = canContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.Wallet,
            contentDescription = null,
            tint = colors.primary,
            size = stepHeaderIconSize,
        )
        BasicText(
            text = OnboardingLabels.ACCOUNT_STEP_LABEL,
            style = typography.caption.copy(color = colors.primary, fontWeight = FontWeight.Bold),
        )
        BasicText(text = OnboardingLabels.ACCOUNT_TITLE, style = typography.headline)
        BasicText(text = OnboardingLabels.ACCOUNT_SUBTITLE, style = typography.body.copy(color = colors.onSurfaceVariant))

        BiyuyoTextField(
            value = form.accountName,
            onValueChange = { onFormChange(form.copy(accountName = it)) },
            label = OnboardingLabels.ACCOUNT_NAME,
            placeholder = OnboardingLabels.ACCOUNT_NAME_HINT,
        )
        BiyuyoTextField(
            value = form.openingBalance,
            onValueChange = { onFormChange(form.copy(openingBalance = it)) },
            label = OnboardingLabels.OPENING_BALANCE,
            placeholder = OnboardingLabels.OPENING_BALANCE_HINT,
            keyboardType = KeyboardType.Decimal,
            isError = balanceProblem != null,
            supportingText = balanceProblem?.let { OnboardingLabels.balanceMessage(it) },
        )
    }
}

@Composable
private fun SourceStepBody(
    form: OnboardingForm,
    isSubmitting: Boolean,
    onFormChange: (OnboardingForm) -> Unit,
    onCreateSource: () -> Unit,
    onSkip: () -> Unit,
) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors

    StepScaffold(
        scrollable = true,
        footer = {
            FilledButton(
                label = if (isSubmitting) OnboardingLabels.SUBMITTING else OnboardingLabels.SOURCE_CTA,
                onClick = onCreateSource,
                enabled = !isSubmitting && form.incomeSourceName.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                label = OnboardingLabels.SOURCE_SKIP,
                onClick = onSkip,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.SealPercent,
            contentDescription = null,
            tint = colors.primary,
            size = stepHeaderIconSize,
        )
        BasicText(
            text = OnboardingLabels.SOURCE_STEP_LABEL,
            style = typography.caption.copy(color = colors.primary, fontWeight = FontWeight.Bold),
        )
        BasicText(text = OnboardingLabels.SOURCE_TITLE, style = typography.headline)
        BasicText(text = OnboardingLabels.SOURCE_SUBTITLE, style = typography.body.copy(color = colors.onSurfaceVariant))

        BiyuyoTextField(
            value = form.incomeSourceName,
            onValueChange = { onFormChange(form.copy(incomeSourceName = it)) },
            label = OnboardingLabels.INCOME_SOURCE,
            placeholder = OnboardingLabels.INCOME_SOURCE_HINT,
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun ErrorStepBody(
    failedStep: SetupResult.Step?,
    completedStepLabels: List<String>,
    isSubmitting: Boolean,
    onRetry: () -> Unit,
) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    StepScaffold(
        scrollable = false,
        footer = {
            FilledButton(
                label = if (isSubmitting) OnboardingLabels.SUBMITTING else OnboardingLabels.ERROR_RETRY,
                onClick = onRetry,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.PiggyBank,
            contentDescription = null,
            tint = colors.primary,
            size = errorMascotSize,
        )
        BasicText(
            // `failedStep` is only ever null before the first attempt — reaching
            // this step at all means a `SetupResult.FailedAt` set it, and it is
            // never cleared while `step` stays `Error` (see `finishSetup`). The
            // fallback exists only so a future caller cannot crash the screen
            // by violating that invariant, not because it is expected to render.
            text = failedStep?.let { OnboardingLabels.failureMessage(it) } ?: OnboardingLabels.ERROR_RETRY,
            style = typography.headline,
        )
        if (completedStepLabels.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant, BiyuyoTheme.shapes.card)
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                completedStepLabels.forEach { label ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BiyuyoIcon(
                            icon = PhosphorIcons.Regular.CheckCircle,
                            contentDescription = null,
                            tint = colors.primary,
                            size = successGlyphSize,
                        )
                        BasicText(text = label, style = typography.caption.copy(color = colors.onSurfaceVariant))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedStepBody(onContinue: () -> Unit) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    StepScaffold(
        scrollable = false,
        footer = {
            FilledButton(label = OnboardingLabels.DONE_CTA, onClick = onContinue, modifier = Modifier.fillMaxWidth())
        },
    ) {
        MascotCard(size = completedMascotSize, contentDescription = "Biyuyo")
        BasicText(text = OnboardingLabels.DONE_TITLE, style = typography.headline)
        BasicText(
            text = OnboardingLabels.DONE_SUBTITLE,
            style = typography.body.copy(color = colors.onSurfaceVariant),
        )
    }
}

/**
 * The first-run wizard: six steps matching the reference design
 * (`Onboarding.dc.html` in the Claude Design project) — Welcome, Currency,
 * Account, Source, Error and Completed.
 *
 * Dumb, like every step body it dispatches to: it renders [state] and reports
 * intent through the callbacks. It decides nothing about validity — that lives
 * in [OnboardingViewModel] and [OnboardingUiState], which is where it can be
 * tested without a Compose tree.
 */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onFormChange: (OnboardingForm) -> Unit,
    onStart: () -> Unit,
    onCurrencyContinue: () -> Unit,
    onAccountContinue: () -> Unit,
    onCreateSource: () -> Unit,
    onSkipSource: () -> Unit,
    onRetry: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        val progressIndex = when (state.step) {
            OnboardingStep.Currency -> 0
            OnboardingStep.Account -> 1
            OnboardingStep.Source -> 2
            else -> null
        }
        if (progressIndex != null) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = spacing.sm), contentAlignment = Alignment.Center) {
                OnboardingProgressDots(activeIndex = progressIndex)
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (state.step) {
                OnboardingStep.Welcome -> WelcomeStepBody(onStart = onStart)
                OnboardingStep.Currency -> CurrencyStepBody(
                    form = state.form,
                    onFormChange = onFormChange,
                    canContinue = state.currencyStepValid,
                    onContinue = onCurrencyContinue,
                )
                OnboardingStep.Account -> AccountStepBody(
                    form = state.form,
                    balanceProblem = state.balanceProblem,
                    onFormChange = onFormChange,
                    canContinue = state.accountStepValid,
                    onContinue = onAccountContinue,
                )
                OnboardingStep.Source -> SourceStepBody(
                    form = state.form,
                    isSubmitting = state.isSubmitting,
                    onFormChange = onFormChange,
                    onCreateSource = onCreateSource,
                    onSkip = onSkipSource,
                )
                OnboardingStep.Error -> ErrorStepBody(
                    failedStep = state.failedStep,
                    completedStepLabels = state.completedStepLabels,
                    isSubmitting = state.isSubmitting,
                    onRetry = onRetry,
                )
                OnboardingStep.Completed -> CompletedStepBody(onContinue = onContinue)
            }
        }
    }
}
