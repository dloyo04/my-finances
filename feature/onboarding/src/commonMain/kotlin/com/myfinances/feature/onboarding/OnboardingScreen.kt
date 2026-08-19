package com.myfinances.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowsSplit
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.Bell
import com.adamglin.phosphoricons.regular.Briefcase
import com.adamglin.phosphoricons.regular.Building
import com.adamglin.phosphoricons.regular.Buildings
import com.adamglin.phosphoricons.regular.CalendarBlank
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.CaretUp
import com.adamglin.phosphoricons.regular.CheckCircle
import com.adamglin.phosphoricons.regular.Coin
import com.adamglin.phosphoricons.regular.CreditCard
import com.adamglin.phosphoricons.regular.CurrencyCircleDollar
import com.adamglin.phosphoricons.regular.CurrencyDollar
import com.adamglin.phosphoricons.regular.Gift
import com.adamglin.phosphoricons.regular.HandHeart
import com.adamglin.phosphoricons.regular.Handshake
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.Laptop
import com.adamglin.phosphoricons.regular.Minus
import com.adamglin.phosphoricons.regular.Money
import com.adamglin.phosphoricons.regular.PiggyBank
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.RadioButton
import com.adamglin.phosphoricons.regular.SealPercent
import com.adamglin.phosphoricons.regular.Storefront
import com.adamglin.phosphoricons.regular.Suitcase
import com.adamglin.phosphoricons.regular.Ticket
import com.adamglin.phosphoricons.regular.TrendUp
import com.adamglin.phosphoricons.regular.Wallet
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.money.CurrencyDefinition
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.background.biyuyoMeshBackground
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.color.entitySwatches
import com.myfinances.designsystem.dimension.compactGlyphIconSize
import com.myfinances.designsystem.dimension.infoRowIconSize
import com.myfinances.designsystem.dimension.infoRowIconTileSize
import com.myfinances.designsystem.dimension.minimumTouchTargetSize
import com.myfinances.designsystem.dimension.selectionBorderWidth
import com.myfinances.designsystem.dimension.selectionGridIconSize
import com.myfinances.designsystem.dimension.smallGlyphIconSize
import com.myfinances.designsystem.dimension.stepHeaderIconSize
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.designsystem.surface.surfaceBorderWidth
import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.FirstAccountType
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.ui.button.PrimaryCtaButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.field.BiyuyoTextField
import com.myfinances.ui.motion.pressGrowth
import androidx.compose.ui.graphics.vector.ImageVector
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

    // `Onboarding.dc.html`'s own hand-off card, the screen [OnboardingStep.AccountIntro]
    // renders — reintroduced as its own step rather than folded into the form below,
    // per the same reference the earlier redesign pass read too literally the other way.
    const val ACCOUNT_INTRO_EYEBROW = "Paso 2 de 3"
    const val ACCOUNT_INTRO_TITLE = "Crea tu primera cuenta"
    const val ACCOUNT_INTRO_SUBTITLE = "¿Dónde tienes tus riales? Efectivo, un banco o una " +
        "billetera. Abrimos el mismo formulario de siempre — después agregas las que quieras."
    // Same literal text as [ACCOUNT_CTA] on purpose — the reference draws both buttons
    // with "Crear cuenta": this one only NAVIGATES to the form below, [ACCOUNT_CTA] is
    // what actually creates the account.
    const val ACCOUNT_INTRO_CTA = "Crear cuenta"

    // NOT `ACCOUNT_TITLE`/`ACCOUNT_SUBTITLE`: that headline-plus-paragraph pair
    // belongs to [ACCOUNT_INTRO_TITLE]'s own separate hand-off card above, the
    // screen the user taps THROUGH to reach this one. `AccountEdit.dc.html` —
    // what this step actually renders — has no such paragraph, only this one
    // small title in its top bar.
    const val ACCOUNT_FORM_TITLE = "Nueva cuenta"
    const val ACCOUNT_NAME = "Nombre de la cuenta"
    const val ACCOUNT_NAME_HINT = "Cuenta corriente"
    const val ACCOUNT_TYPE_LABEL = "Tipo de cuenta"
    const val OPENING_BALANCE = "Saldo inicial"
    const val OPENING_BALANCE_HINT = "0,00"
    const val CURRENCY_ROW_LABEL = "Moneda"
    const val OPENING_DATE_LABEL = "Fecha de apertura"
    const val MINIMUM_BALANCE_LABEL = "Balance mínimo deseado"
    const val MINIMUM_BALANCE_HINT = "Sin definir"
    const val MINIMUM_BALANCE_OPTIONAL = "Opcional"
    const val ALERT_TOGGLE_LABEL = "Avisarme si el balance baja demasiado"
    const val ALERT_THRESHOLD_LABEL = "Umbral de alerta"
    const val ALERT_THRESHOLD_EXPLANATION = "Te avisamos entre el mínimo y este % del mínimo; " +
        "por debajo del mínimo, la alerta es crítica."
    const val ACCOUNT_CTA = "Crear cuenta"

    // `Onboarding.dc.html`'s own hand-off card, the screen [OnboardingStep.SourceIntro]
    // renders — same reasoning as [ACCOUNT_INTRO_TITLE] above.
    const val SOURCE_INTRO_EYEBROW = "Paso 3 de 3 · opcional"
    const val SOURCE_INTRO_TITLE = "¿De dónde viene tu plata?"
    const val SOURCE_INTRO_SUBTITLE = "Crea una fuente de ingreso — como tu salario. Es " +
        "opcional: puedes saltarla y agregarla después desde Fuentes de ingreso."
    // Same literal text as [SOURCE_CTA] on purpose — see [ACCOUNT_INTRO_CTA].
    const val SOURCE_INTRO_CTA = "Crear fuente"
    // The step's own skip: it runs setup with a blank income source WITHOUT ever
    // visiting the real form below, matching `Onboarding.dc.html`'s hand-off card —
    // `FuenteIngresoEdit.dc.html` has no skip control of its own.
    const val SOURCE_INTRO_SKIP = "Saltar por ahora"

    // Same reasoning as `ACCOUNT_FORM_TITLE`: the "¿De dónde viene tu plata?"
    // paragraph is [SOURCE_INTRO_TITLE]'s own hand-off card above, not
    // `FuenteIngresoEdit.dc.html`'s own header — which is just this title.
    const val SOURCE_FORM_TITLE = "Nueva fuente"
    const val SOURCE_PREVIEW_HINT = "Así se va a ver al elegir un ingreso"
    const val INCOME_SOURCE = "Fuente de ingreso (opcional)"
    const val INCOME_SOURCE_HINT = "Sueldo"
    const val SOURCE_ICON_LABEL = "Ícono"
    const val SOURCE_COLOR_LABEL = "Color"
    const val SOURCE_CONTEXT_LABEL = "Contexto separado"
    const val SOURCE_CONTEXT_EXPLANATION = "Separa los movimientos de esta fuente en los reportes."
    const val SOURCE_CTA = "Crear fuente"

    /** One label per [FirstAccountType] — an exhaustive `when` with no `else`, same as [failureMessage]. */
    fun accountTypeLabel(type: FirstAccountType): String = when (type) {
        FirstAccountType.CASH -> "Efectivo"
        FirstAccountType.BANK -> "Banco"
        FirstAccountType.SAVINGS -> "Ahorros"
        FirstAccountType.CREDIT_CARD -> "Tarjeta"
    }

    const val ERROR_RETRY = "Reintentar"
    const val CATEGORIES_DONE = "Categorías creadas"
    const val ACCOUNT_DONE = "Cuenta creada"
    const val SOURCE_DONE = "Fuente de ingreso guardada"

    /** The one line in [OnboardingUiState.completedStepLabels] that needs a value baked in. */
    fun currencyDone(code: String): String = "Moneda base guardada · $code"

    const val DONE_TITLE = "¡Quedó fino!"
    const val DONE_SUBTITLE = "Ya está todo listo. Tu cuenta, tu moneda y tus categorías " +
        "quedaron configuradas. Ahora sí, a llevar la cuenta de tu biyuyo."
    const val DONE_CTA = "Ir al dashboard"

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
 * full catalog. A first-run screen asking a brand-new user to pick from every
 * supported currency is the chip row this replaced; three is what the reference design
 * (`Onboarding.dc.html`) shows, and [OnboardingLabelsTest] pins each code against
 * the real catalog so this list cannot silently drift onto an unsupported one.
 *
 * [tileLabel] is presentation, not the ISO code: Venezuelan users recognize
 * "Bs." far faster than "VES", exactly as the reference design renders it —
 * the other two tiles show their ISO code because that IS how those two are
 * recognized. That one IS a screen-specific override and stays here.
 *
 * The NAME is not. This list used to carry its own copy of each currency's
 * Spanish name, because `CurrencyDefinition`'s were English — so the wizard
 * worked around the kernel instead of fixing it. The kernel speaks Spanish
 * now, and [name] reads straight from it, which is what stops the two from
 * drifting into different words for the same currency.
 */
internal data class OnboardingCurrencyOption(
    val code: String,
    val tileLabel: String,
    // Null for `accountCurrencyOptions`: four rows already read as a longer list
    // than three, and there is no curated one-line reason to pick each of the
    // catalog entries the Currency step's own shortlist leaves out.
    val sub: String? = null,
) {
    /** Resolved from the money kernel rather than stored, so there is one name per currency. */
    val name: String get() = CurrencyDefinition.forCode(code).displayName
}

internal val onboardingCurrencyOptions = listOf(
    OnboardingCurrencyOption(
        code = "USD",
        tileLabel = "USD",
        sub = "La más usada para ahorrar",
    ),
    OnboardingCurrencyOption(
        code = "VES",
        tileLabel = "Bs.",
        sub = "Moneda local",
    ),
    OnboardingCurrencyOption(
        code = "EUR",
        tileLabel = "EUR",
        sub = "Zona euro",
    ),
)

/**
 * The Account step's OWN currency choice — a four-currency shortlist, not
 * [com.myfinances.money.CurrencyDefinition.all]'s full catalog. `AccountEdit.dc.html`
 * shows this field COLLAPSED with a menu behind it, not an always-open list of
 * every catalog entry — one inline row per supported currency was the full-catalog
 * list this replaced.
 *
 * [OnboardingForm.baseCurrency] and this field are deliberately independent:
 * base currency is what net worth gets REPORTED in (`:shared:exchange` converts
 * every account into it for the dashboard total), while an account's own
 * currency is simply whatever it actually holds. Locking the first account to
 * the base currency — this screen's own first version did — breaks the moment
 * a user has accounts in more than one currency, which the app's own
 * multi-currency support exists to allow. USD/EUR/VES cover every
 * [onboardingCurrencyOptions] base-currency choice, so whatever seeded this
 * field is always a member of it; USDT is the fourth because Tether is the one
 * non-fiat balance this app's own users actually hold.
 */
internal val accountCurrencyOptions: List<OnboardingCurrencyOption> = listOf(
    OnboardingCurrencyOption(code = "USD", tileLabel = "USD"),
    OnboardingCurrencyOption(code = "EUR", tileLabel = "EUR"),
    OnboardingCurrencyOption(code = "VES", tileLabel = "Bs."),
    OnboardingCurrencyOption(code = "USDT", tileLabel = "USDT"),
)

/** The account type grid's own icon per [FirstAccountType] — an exhaustive `when`, same reasoning as [OnboardingLabels.accountTypeLabel]. */
private fun accountTypeIcon(type: FirstAccountType): ImageVector = when (type) {
    FirstAccountType.CASH -> PhosphorIcons.Regular.Money
    FirstAccountType.BANK -> PhosphorIcons.Regular.Bank
    FirstAccountType.SAVINGS -> PhosphorIcons.Regular.PiggyBank
    FirstAccountType.CREDIT_CARD -> PhosphorIcons.Regular.CreditCard
}

/**
 * The income source icon picker's 16 options, matching `FuenteIngresoEdit.dc.html`'s own
 * set. [key] is what `IncomeSource.icon` persists — kebab-case, matching Phosphor's own
 * web class naming (`ph-<kebab-name>`) rather than this Kotlin symbol's PascalCase, so the
 * stored value stays stable even if the Kotlin binding this maps through is ever renamed.
 */
internal data class OnboardingIncomeIconOption(val key: String, val icon: ImageVector)

internal val onboardingIncomeIconOptions: List<OnboardingIncomeIconOption> = listOf(
    OnboardingIncomeIconOption("briefcase", PhosphorIcons.Regular.Briefcase),
    OnboardingIncomeIconOption("laptop", PhosphorIcons.Regular.Laptop),
    OnboardingIncomeIconOption("building", PhosphorIcons.Regular.Building),
    OnboardingIncomeIconOption("storefront", PhosphorIcons.Regular.Storefront),
    OnboardingIncomeIconOption("gift", PhosphorIcons.Regular.Gift),
    OnboardingIncomeIconOption("piggy-bank", PhosphorIcons.Regular.PiggyBank),
    OnboardingIncomeIconOption("buildings", PhosphorIcons.Regular.Buildings),
    OnboardingIncomeIconOption("ticket", PhosphorIcons.Regular.Ticket),
    OnboardingIncomeIconOption("currency-circle-dollar", PhosphorIcons.Regular.CurrencyCircleDollar),
    OnboardingIncomeIconOption("suitcase", PhosphorIcons.Regular.Suitcase),
    OnboardingIncomeIconOption("handshake", PhosphorIcons.Regular.Handshake),
    OnboardingIncomeIconOption("currency-dollar", PhosphorIcons.Regular.CurrencyDollar),
    OnboardingIncomeIconOption("hand-heart", PhosphorIcons.Regular.HandHeart),
    OnboardingIncomeIconOption("money", PhosphorIcons.Regular.Money),
    OnboardingIncomeIconOption("trend-up", PhosphorIcons.Regular.TrendUp),
    OnboardingIncomeIconOption("house", PhosphorIcons.Regular.House),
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

/** [OnboardingProgressDots]' own scale — a track this short has no other caller to share a token with. */
private val progressDotSize = 7.dp

/** The Currency step's header icon (Coin) — no second caller yet, so it stays its own constant. */
private val currencyHeaderIconSize = 29.dp

/** The Error step's per-line success glyph (CheckCircle). */
private val successGlyphSize = 17.dp

/**
 * `durationMillis`/`easing` come from [com.myfinances.designsystem.BiyuyoTheme.motion],
 * read by the caller in composition and passed in — this function's own scope
 * (`AnimatedContentTransitionScope.() -> ContentTransform`) is not `@Composable`,
 * so it cannot read the token itself.
 *
 * Two different [Easing] values reach here on purpose, never the same one both
 * ways: `enter` for content arriving, `exit` for content leaving — see
 * `biyuyo-motion`'s own rule against a symmetric curve on one transition.
 */
private fun <T> stepTransitionSpec(durationMillis: Int, easing: Easing) =
    tween<T>(durationMillis = durationMillis, easing = easing)

/**
 * The onboarding subtitle's own size and line height. [BiyuyoTheme.typography]'s
 * `body` has no explicit `lineHeight` — it falls back to the font's tight
 * natural metrics, which read as cramped on this screen's multi-line
 * paragraphs. A LOCAL override, not a change to the shared `body` style every
 * other screen in the app also uses: the screen wins over the token sheet when
 * they disagree (AGENTS.md Design Reference, PRD D6), and no other screen in
 * this app has asked for a bigger paragraph yet.
 */
private val onboardingBodyFontSize = 16.sp
private val onboardingBodyLineHeight = 24.sp

@Composable
private fun onboardingSubtitleStyle(color: Color, textAlign: TextAlign = TextAlign.Start) =
    BiyuyoTheme.typography.body.copy(
        color = color,
        fontSize = onboardingBodyFontSize,
        lineHeight = onboardingBodyLineHeight,
        textAlign = textAlign,
    )

/**
 * The width a hero paragraph wraps at, on top of [TextAlign.Center] — matching
 * `Onboarding.dc.html`'s own hero steps, which cap their paragraph at
 * `max-width:290px` inside a 324px content column (`text-align:center` on the
 * wrapping div) rather than letting it run edge to edge. Left full-width, the
 * paragraph's longest wrapped line sits so close to the column's own width
 * that centering barely reads; narrowing it first is what makes the centered
 * block look deliberate instead of a stray line-break.
 */
private const val heroParagraphWidthFraction = 0.9f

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
    val motionQuick = BiyuyoTheme.motion.quick
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.xs)) {
        repeat(3) { index ->
            // Advancing to the next step is direct user interaction (a CTA
            // tap), so the active dot's width and every dot's color animate
            // rather than snap, same rule as every other stateful control here.
            val width by animateDpAsState(
                targetValue = if (index == activeIndex) smallGlyphIconSize else progressDotSize,
                animationSpec = tween(motionQuick),
                label = "progressDotWidth",
            )
            val color by animateColorAsState(
                targetValue = if (index <= activeIndex) colors.primary else colors.outline,
                animationSpec = tween(motionQuick),
                label = "progressDotColor",
            )
            Box(
                modifier = Modifier
                    .height(progressDotSize)
                    .width(width)
                    .background(color = color, shape = BiyuyoTheme.shapes.pill),
            )
        }
    }
}

/**
 * One row of [onboardingCurrencyOptions] — a leading code tile, name + sub, a trailing
 * selection glyph. [style] follows the ambient [LocalSurfaceStyle], the same convention
 * `core/ui`'s own [com.myfinances.ui.chip.Chip] and [com.myfinances.ui.entry.AccountCard]
 * use: a screen sets its glass tier once and every surface-bearing row here follows it,
 * instead of staying a hardcoded flat fill regardless of tier.
 *
 * The selected/unselected border stays a manual override on top of [style]'s own hairline
 * border, matching `Onboarding.dc.html`'s own selected state exactly (`2px solid` primary
 * vs `1px solid` outline) on every tier — [SurfaceRole.Selection]'s tinted-fill treatment
 * would replace the row's background outright, which the reference never does.
 *
 * [tint], when non-null, is forwarded straight to [style]'s own `surfaceModifier` — for
 * [SolidSurfaceStyle] specifically, a non-null tint is what flattens the profile's neutral
 * [BiyuyoColors.outline] hairline and card-level drop shadow away (see `solidProfile` in
 * `:core:designsystem`). [AccountCurrencyField]'s nested rows need exactly that: without
 * it, the untinted Card profile's own dark shadow sits right behind this row's animated
 * selection ring, and against `colors.primary`'s own very dark, low-saturation green the two
 * blend into what reads as a plain black frame instead of a green one — a defect that never
 * showed on the Currency step's own list because that one stays on the ambient (glass) tier,
 * which never draws a `Modifier.shadow` at all.
 */
@Composable
private fun CurrencyOptionRow(
    option: OnboardingCurrencyOption,
    selected: Boolean,
    onClick: () -> Unit,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    tint: Color? = null,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = BiyuyoTheme.shapes.card
    val motionQuick = BiyuyoTheme.motion.quick
    // The border stays in the chain always, at a constant width — only its
    // color animates to transparent when unselected — so tapping a row never
    // snaps the ring in or out, matching `biyuyo-motion`'s rule against an
    // instant swap on a direct tap.
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else Color.Transparent,
        animationSpec = tween(motionQuick),
        label = "currencyOptionBorder",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurface3,
        animationSpec = tween(motionQuick),
        label = "currencyOptionIcon",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(shape, SurfaceRole.Card, tint = tint))
            .border(selectionBorderWidth, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(spacing.lg),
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
            option.sub?.let { BasicText(text = it, style = typography.caption.copy(color = colors.onSurface3)) }
        }
        BiyuyoIcon(
            icon = if (selected) PhosphorIcons.Regular.CheckCircle else PhosphorIcons.Regular.RadioButton,
            // The check/ring shape IS the non-color signal the "never color alone"
            // rule asks for, but a screen reader cannot see a shape — so selection
            // is named here too, not left to the icon's tint alone.
            contentDescription = if (selected) "Seleccionada" else null,
            tint = iconTint,
            size = smallGlyphIconSize,
        )
    }
}

/** The 4-cell account type grid — `AccountEdit.dc.html`'s own icon+label cards. */
@Composable
private fun AccountTypeGrid(
    selected: FirstAccountType,
    onSelect: (FirstAccountType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = BiyuyoTheme.shapes.card
    val motionQuick = BiyuyoTheme.motion.quick

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        FirstAccountType.entries.forEach { type ->
            val active = type == selected
            // All three animated rather than swapped instantly: a tap on this
            // grid is direct user interaction, and `biyuyo-motion`'s hard rule
            // against a snap applies to the fill and border exactly as much as
            // to a more obviously "animated" control.
            val contentColor by animateColorAsState(
                targetValue = if (active) onColorFor(colors.primary) else colors.onSurfaceVariant,
                animationSpec = tween(motionQuick),
                label = "accountTypeContent",
            )
            val fillColor by animateColorAsState(
                targetValue = if (active) colors.primary else colors.surface,
                animationSpec = tween(motionQuick),
                label = "accountTypeFill",
            )
            // The border stays in the modifier chain always — only its color
            // animates to transparent on the active cell — rather than adding
            // and removing a `.border()` modifier, which would still snap.
            val borderColor by animateColorAsState(
                targetValue = if (active) Color.Transparent else colors.outline,
                animationSpec = tween(motionQuick),
                label = "accountTypeBorder",
            )
            // Same press-grow feedback as `BiyuyoButton`, not the platform's
            // default ripple: a rectangular ripple ignores this cell's own
            // rounded `shape` and reads as a stray hover/shadow instead of a
            // deliberate press. `indication = null` below removes it; this
            // modifier replaces it.
            val interactionSource = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .pressGrowth(interactionSource)
                    .background(fillColor, shape)
                    .border(surfaceBorderWidth, borderColor, shape)
                    .selectable(
                        selected = active,
                        role = Role.RadioButton,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelect(type) },
                    )
                    .padding(vertical = spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                BiyuyoIcon(
                    icon = accountTypeIcon(type),
                    contentDescription = null,
                    tint = contentColor,
                    size = selectionGridIconSize,
                )
                BasicText(
                    text = OnboardingLabels.accountTypeLabel(type),
                    style = typography.caption.copy(color = contentColor, fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

/**
 * A read-only glass row: icon tile, label + value, and an optional trailing badge —
 * `AccountEdit.dc.html`'s own Moneda/Saldo/Fecha rows. Read-only because nothing on
 * this screen currently lets the user CHANGE what it shows: currency was chosen a step
 * ago, and the opening date defaults to today with no picker in this pass (see the
 * redesign's own follow-up list).
 */
@Composable
private fun ReadOnlyInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
    helperText: String? = null,
    style: SurfaceStyle = LocalSurfaceStyle.current,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(BiyuyoTheme.shapes.card, SurfaceRole.Card))
            .padding(spacing.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Box(
                modifier = Modifier
                    .size(infoRowIconTileSize)
                    .background(colors.surface, BiyuyoTheme.shapes.iconTile),
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(icon = icon, contentDescription = null, tint = colors.onSurfaceVariant, size = infoRowIconSize)
            }
            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = label, style = typography.caption.copy(color = colors.onSurface3))
                BasicText(text = value, style = typography.body.copy(color = colors.onSurface))
            }
            if (trailingBadge != null) {
                BasicText(
                    text = trailingBadge.uppercase(),
                    style = typography.caption.copy(color = colors.onSurface3, fontWeight = FontWeight.Bold),
                )
            }
        }
        if (helperText != null) {
            BasicText(
                text = helperText,
                style = typography.caption.copy(color = colors.onSurface3),
                modifier = Modifier.padding(top = spacing.xs),
            )
        }
    }
}

/**
 * The Account step's currency picker — collapsed, matching `AccountEdit.dc.html`'s own
 * Moneda row, with the caret this reference draws as a menu behind it rather than the
 * always-open list [accountCurrencyOptions] replaced. Tapping expands the option list
 * INLINE, in the form's own layout flow — pushing whatever sits below it down rather
 * than floating a panel over the screen — reusing [CurrencyOptionRow] for each of the
 * four choices so selecting one reads exactly like the Currency step's own picker.
 *
 * Deliberately NOT a `Popup`: an early version anchored one below the row, but a
 * floating menu reads as leaving the form rather than answering one of its questions
 * inline, and it needed its own width-matching/max-height/scroll plumbing that this
 * plain expand-in-place doesn't. Selecting an option collapses it back
 * (`expanded = false` alongside `onSelect`), so the row still reads as "collapse,
 * select, re-collapse" — only the mechanism moved from an overlay to `AnimatedVisibility`
 * in the same column.
 *
 * Both the collapsed row and the expanded panel follow [style] — the same ambient
 * [LocalSurfaceStyle] every other row on this screen now reads from — so the panel
 * renders as real glass on a device that supports it, not a flat fill regardless of tier.
 *
 * Built on plain `compose.foundation`/`compose.animation` rather than any material
 * component: this kit never imports `material3` (see AGENTS.md's Design Tokens rule).
 */
@Composable
private fun AccountCurrencyField(
    selected: OnboardingCurrencyOption,
    onSelect: (OnboardingCurrencyOption) -> Unit,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = BiyuyoTheme.shapes.card
    val motionQuick = BiyuyoTheme.motion.quick
    val motionEnter = BiyuyoTheme.motion.enter
    val motionExit = BiyuyoTheme.motion.exit

    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(style.surfaceModifier(shape, SurfaceRole.Card))
                .clickable(onClick = { expanded = !expanded })
                .padding(spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(infoRowIconTileSize)
                    .background(colors.surface, BiyuyoTheme.shapes.iconTile),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = selected.tileLabel,
                    style = typography.caption.copy(color = colors.onSurfaceVariant, fontWeight = FontWeight.Bold),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = OnboardingLabels.CURRENCY_ROW_LABEL, style = typography.caption.copy(color = colors.onSurface3))
                BasicText(text = selected.name, style = typography.body.copy(color = colors.onSurface))
            }
            BiyuyoIcon(
                icon = if (expanded) PhosphorIcons.Regular.CaretUp else PhosphorIcons.Regular.CaretDown,
                contentDescription = if (expanded) "Contraer" else "Expandir",
                tint = colors.onSurface3,
                size = smallGlyphIconSize,
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(motionQuick, easing = motionEnter)) +
                expandVertically(
                    animationSpec = tween(motionQuick, easing = motionEnter),
                    expandFrom = Alignment.Top,
                ),
            exit = fadeOut(tween(motionQuick, easing = motionExit)) +
                shrinkVertically(
                    animationSpec = tween(motionQuick, easing = motionExit),
                    shrinkTowards = Alignment.Top,
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.xs)
                    .then(style.surfaceModifier(shape, SurfaceRole.Card))
                    .padding(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                accountCurrencyOptions.forEach { option ->
                    CurrencyOptionRow(
                        option = option,
                        selected = option.code == selected.code,
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                        // Flattened, not the ambient `style`: this row already
                        // sits inside the panel's OWN glass surface above, and
                        // stacking a second glass fill inside a glass fill is
                        // exactly what `biyuyo-component-reuse` forbids. `tint`
                        // rides along so `SolidSurfaceStyle` drops its OWN
                        // shadow + neutral border too — untinted, that shadow
                        // sat right behind the selection ring and, against
                        // `primary`'s own very dark green, read as plain black
                        // instead of a colored ring (see `CurrencyOptionRow`'s
                        // own KDoc for the full contrast story).
                        style = SolidSurfaceStyle,
                        tint = colors.surface,
                    )
                }
            }
        }
    }
}

/** The toggle track/knob geometry below — a calibration lifted straight from the reference switch, not a token. */
private val toggleTrackWidth = 44.dp
private val toggleTrackHeight = 26.dp
private val toggleKnobSize = 20.dp
private val toggleKnobInset = 3.dp

/**
 * A boolean switch matching `AccountEdit.dc.html`/`FuenteIngresoEdit.dc.html`'s own track
 * and knob. No component in `core/ui` draws a plain on/off toggle today — [SegmentedToggle]
 * picks among labeled options, a different shape of control — so this stays local until a
 * second onboarding-unrelated screen wants the same thing.
 */
@Composable
private fun OnboardingToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = BiyuyoTheme.colors
    val motionQuick = BiyuyoTheme.motion.quick
    // Both the track's fill and the knob's slide are USER-TRIGGERED state
    // changes — `biyuyo-motion`'s hard rule against an instant snap applies to
    // both, not just the more obviously "animated" controls.
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.surface3,
        animationSpec = tween(motionQuick),
        label = "onboardingToggleTrack",
    )
    val knobStart by animateDpAsState(
        targetValue = if (checked) toggleTrackWidth - toggleKnobSize - toggleKnobInset else toggleKnobInset,
        animationSpec = tween(motionQuick),
        label = "onboardingToggleKnob",
    )
    Box(
        modifier = modifier
            .size(width = toggleTrackWidth, height = toggleTrackHeight)
            .background(trackColor, BiyuyoTheme.shapes.pill)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
    ) {
        Box(
            modifier = Modifier
                .padding(start = knobStart)
                .padding(top = toggleKnobInset)
                .size(toggleKnobSize)
                .background(onColorFor(colors.primary), BiyuyoTheme.shapes.pill),
        )
    }
}

/** A toggle row: icon tile, label, trailing [OnboardingToggle] — the glass card shape every row on this screen shares. */
@Composable
private fun ToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(BiyuyoTheme.shapes.card, SurfaceRole.Card))
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Box(
                modifier = Modifier
                    .size(infoRowIconTileSize)
                    .background(colors.surface, BiyuyoTheme.shapes.iconTile),
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(icon = icon, contentDescription = null, tint = colors.onSurfaceVariant, size = infoRowIconSize)
            }
            BasicText(
                text = label,
                style = typography.body.copy(color = colors.onSurface),
                modifier = Modifier.weight(1f),
            )
            OnboardingToggle(checked = checked, onCheckedChange = onCheckedChange)
        }
        if (checked && content != null) {
            content()
        }
    }
}

/** The +/- stepper button's own hit-and-fill size — a compact control with no other caller to share a token with. */
private val stepperButtonSize = 32.dp
private val alertThresholdMin = 100
private val alertThresholdMax = 300
private val alertThresholdStep = 5

/** The stepper's percentage readout — sized down from [BiyuyoTheme]'s mono `display` style, same pattern as [currencyTileFontSize]. */
private val stepperPercentFontSize = 15.sp

/**
 * Keeps the stepper's compact visual circle while the screen-level view
 * configuration expands its button touch bounds to the shared minimum.
 */
@Composable
private fun ThresholdStepperButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    Box(
        modifier = Modifier
            .size(stepperButtonSize)
            .background(colors.surface, BiyuyoTheme.shapes.pill)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BiyuyoIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = colors.onSurfaceVariant,
            size = compactGlyphIconSize,
        )
    }
}

/** The balance-alert threshold's own +/- stepper — a percent, never free text (see [OnboardingForm.warningThresholdPercent]). */
@Composable
private fun AlertThresholdStepper(percent: Int, onPercentChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(text = OnboardingLabels.ALERT_THRESHOLD_LABEL, style = typography.label.copy(color = colors.onSurface))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                ThresholdStepperButton(
                    icon = PhosphorIcons.Regular.Minus,
                    contentDescription = "Bajar umbral",
                    onClick = {
                        onPercentChange(
                            (percent - alertThresholdStep).coerceIn(alertThresholdMin, alertThresholdMax),
                        )
                    },
                )
                BasicText(
                    text = "$percent%",
                    style = typography.display.copy(fontSize = stepperPercentFontSize, color = colors.primary),
                )
                ThresholdStepperButton(
                    icon = PhosphorIcons.Regular.Plus,
                    contentDescription = "Subir umbral",
                    onClick = {
                        onPercentChange(
                            (percent + alertThresholdStep).coerceIn(alertThresholdMin, alertThresholdMax),
                        )
                    },
                )
            }
        }
        BasicText(
            text = OnboardingLabels.ALERT_THRESHOLD_EXPLANATION,
            style = typography.caption.copy(color = colors.onSurface3),
        )
    }
}

/** The income source preview + icon/color pickers' shared tile size. */
private val incomeIconTileSize = 46.dp
private val incomeColorSwatchSize = 36.dp

/** The live preview's own glyph, sized up from [selectionGridIconSize] to read as the "real" row it previews. */
private val incomePreviewGlyphSize = 23.dp

/** An active icon-grid cell's fill — a soft wash of the swatch color, not the full-strength [EntitySwatch.swatch] the border already carries. */
private val incomeIconActiveFillAlpha = 0.16f

/** An active icon-grid cell's border — thinner than [selectionBorderWidth]'s 2dp: this ring frames a small icon tile, not a full-width row. */
private val incomeIconActiveBorder = 1.5.dp

/** How the just-picked icon/color would render as a real income source row, above the fields that choose them. */
@Composable
private fun IncomeLivePreview(icon: ImageVector, colorOption: EntitySwatch, name: String, darkTheme: Boolean, modifier: Modifier = Modifier) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val tileBg = if (darkTheme) colorOption.bgDark else colorOption.bgLight

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Box(
            modifier = Modifier.size(incomeIconTileSize).background(tileBg, BiyuyoTheme.shapes.iconTile),
            contentAlignment = Alignment.Center,
        ) {
            BiyuyoIcon(icon = icon, contentDescription = null, tint = colorOption.swatch, size = incomePreviewGlyphSize)
        }
        Column {
            BasicText(
                text = name.ifBlank { OnboardingLabels.INCOME_SOURCE_HINT },
                style = typography.body.copy(color = colors.onSurface, fontWeight = FontWeight.Bold),
            )
            BasicText(text = OnboardingLabels.SOURCE_PREVIEW_HINT, style = typography.caption.copy(color = colors.onSurface3))
        }
    }
}

/** The 16-icon grid, 6 per row — `FuenteIngresoEdit.dc.html`'s own layout, built from plain `Row`s rather than a lazy grid: 16 is a fixed, small count inside a Column that already scrolls. */
@Composable
private fun IncomeIconGrid(selected: String, tint: Color, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val motionQuick = BiyuyoTheme.motion.quick
    val columns = 6

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        onboardingIncomeIconOptions.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                row.forEach { option ->
                    val active = option.key == selected
                    // Fill, border and glyph tint all animate rather than swap
                    // instantly: a tap on this grid is direct user interaction,
                    // same reasoning as `AccountTypeGrid`'s own fix above.
                    val fillColor by animateColorAsState(
                        targetValue = if (active) tint.copy(alpha = incomeIconActiveFillAlpha) else colors.surfaceVariant,
                        animationSpec = tween(motionQuick),
                        label = "incomeIconFill",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (active) tint else Color.Transparent,
                        animationSpec = tween(motionQuick),
                        label = "incomeIconBorder",
                    )
                    val glyphTint by animateColorAsState(
                        targetValue = if (active) tint else colors.onSurfaceVariant,
                        animationSpec = tween(motionQuick),
                        label = "incomeIconGlyph",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(fillColor, BiyuyoTheme.shapes.iconTile)
                            .border(incomeIconActiveBorder, borderColor, BiyuyoTheme.shapes.iconTile)
                            .clickable(onClick = { onSelect(option.key) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        BiyuyoIcon(
                            icon = option.icon,
                            contentDescription = null,
                            tint = glyphTint,
                            size = selectionGridIconSize,
                        )
                    }
                }
                repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** The 8-swatch color row — scrolls horizontally rather than wrapping, matching the currency step's own overflow strategy. */
@Composable
private fun IncomeColorRow(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val spacing = BiyuyoTheme.spacing
    val motionQuick = BiyuyoTheme.motion.quick
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        entitySwatches.forEach { option ->
            val active = option.key == selected
            // Constant-width border, animated color: the swap this replaces
            // added/removed the whole `.border()` modifier on a tap, which
            // always snapped regardless of duration.
            val borderColor by animateColorAsState(
                targetValue = if (active) BiyuyoTheme.colors.onSurface else Color.Transparent,
                animationSpec = tween(motionQuick),
                label = "incomeColorBorder",
            )
            Box(
                modifier = Modifier
                    .size(incomeColorSwatchSize)
                    .background(option.swatch, BiyuyoTheme.shapes.pill)
                    .border(selectionBorderWidth, borderColor, BiyuyoTheme.shapes.pill)
                    .selectable(
                        selected = active,
                        role = Role.RadioButton,
                        onClick = { onSelect(option.key) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (active) {
                    BiyuyoIcon(
                        icon = PhosphorIcons.Regular.CheckCircle,
                        contentDescription = "Seleccionado",
                        tint = onColorFor(option.swatch),
                        size = compactGlyphIconSize,
                    )
                }
            }
        }
    }
}

/** [StepScaffold]'s `SubcomposeLayout` slots for [StepScaffold.centerWhenShort] steps. */
private enum class CenteredStepSlot { Content, ContentProbe, Footer }

/**
 * The layout every step shares: a content area with the step's call-to-action
 * below it. The two [centerWhenShort] branches solve genuinely different
 * layout problems, not one shared trick:
 *
 * - `false` (the data-entry forms — Account, Source, Currency): everything
 *   scrolls as ONE column, footer included as its last items. A footer held
 *   out on its own fixed area stays visible at a FIXED spot on the device
 *   screen no matter how far the content above it scrolls, which reads as a
 *   control floating over the view rather than as part of it — so the footer
 *   is reached by scrolling to it instead.
 * - `true` (the sparse hero/hand-off/confirmation steps — Welcome, the two
 *   intro cards, Error, Completed): the footer is pinned to the literal bottom
 *   edge, and content centers in whatever is left above it. This needs a real
 *   two-pass measurement, not a single `Column`: [SubcomposeLayout] measures
 *   the footer FIRST to get its exact height, then gives the content area a
 *   FIXED [Modifier.height] of `viewport - footerHeight` — fixed, not a
 *   [Modifier.heightIn] minimum, so content can never grow past its slot and
 *   push into the footer; content taller than that slot scrolls within it
 *   instead. A `weight(1f)` sibling was tried first and measured this area too
 *   short, silently clipping the last line of Welcome's own subtitle — this
 *   replaces it because that failure mode (content overlapping the footer, or
 *   getting clipped against it) is exactly what a fixed, measured slot rules
 *   out structurally.
 */
@Composable
private fun StepScaffold(
    centerWhenShort: Boolean,
    footer: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = BiyuyoTheme.spacing
    // `xl`/`lg` preserve the established side and seam spacing, while `xxl`
    // lifts every CTA one token above the bottom edge. The reference design's
    // own steps pad roughly 20-34dp around their content, a full tier above
    // what this screen shipped with — cramped enough that it was one of the
    // first things flagged once the redesign hit a real device.
    if (centerWhenShort) {
        SubcomposeLayout(modifier = modifier.fillMaxSize()) { constraints ->
            val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

            val footerPlaceable = subcompose(CenteredStepSlot.Footer) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xl)
                        .padding(top = spacing.lg, bottom = spacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    content = footer,
                )
            }.first().measure(looseConstraints)

            val contentAreaHeightPx = (constraints.maxHeight - footerPlaceable.height).coerceAtLeast(0)

            // Measured unconstrained, purely to learn how tall `content()`
            // WANTS to be — never placed. `Arrangement.Center` inside a
            // scrolling column with content taller than its own space places
            // the first child at a NEGATIVE offset (half the overflow above,
            // half below), and a capture at the scroll's default position
            // shows that offset view — clipping the last line whether or not
            // the column can technically still be scrolled to reach it. Two
            // different scaffold shapes hit this exact failure before this one:
            // a `weight(1f)` sibling and a fixed-height `Center` column both
            // repeated it. Computing the leading gap by hand and using
            // `Arrangement.Top` below sidesteps that math entirely — Top never
            // produces a negative offset, so scroll position 0 is always the
            // genuine top, overflow or not.
            //
            // `clearAndSetSemantics {}`: this composes `content()` a SECOND
            // time (once here to measure, once below to place), and without
            // this, every text/button node inside it exists TWICE in the
            // semantics tree — `onNodeWithText` and friends started failing
            // with an ambiguous-match error the moment this probe was added,
            // even though nothing about what the user sees changed.
            val naturalContentPlaceable = subcompose(CenteredStepSlot.ContentProbe) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Top only, not both edges: the footer below supplies
                        // its OWN top gap (`spacing.lg`), and giving content a
                        // trailing `xl` on top of that double-padded the seam
                        // between them for no reason — the exact few pixels
                        // that pushed the shortest supported viewport into
                        // overflow.
                        .padding(horizontal = spacing.xl)
                        .padding(top = spacing.xl)
                        .clearAndSetSemantics {},
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
            }.first().measure(looseConstraints.copy(maxHeight = Constraints.Infinity))

            val leadingGap = (contentAreaHeightPx - naturalContentPlaceable.height).coerceAtLeast(0) / 2
            val contentPlaceable = subcompose(CenteredStepSlot.Content) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(contentAreaHeightPx.toDp())
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = spacing.xl)
                        .padding(top = spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(leadingGap.toDp()))
                    content()
                }
            }.first().measure(looseConstraints)

            layout(constraints.maxWidth, constraints.maxHeight) {
                contentPlaceable.placeRelative(0, 0)
                footerPlaceable.placeRelative(0, constraints.maxHeight - footerPlaceable.height)
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = spacing.xl,
                    top = spacing.xl,
                    end = spacing.xl,
                    bottom = spacing.xxl,
                ),
            // `xl`, not `lg`: each field in this form is its own section, not a
            // tightly related list item, and the tighter gap read as cramped
            // once the form grew past three or four fields on a real device.
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
            horizontalAlignment = Alignment.Start,
        ) {
            content()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                content = footer,
            )
        }
    }
}

@Composable
private fun WelcomeStepBody(onStart: () -> Unit) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    StepScaffold(
        centerWhenShort = true,
        footer = {
            PrimaryCtaButton(
                label = OnboardingLabels.WELCOME_CTA,
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        MascotCard(size = welcomeMascotSize, contentDescription = "Biyuyo")
        BasicText(
            text = OnboardingLabels.WELCOME_TITLE,
            style = typography.headline.copy(textAlign = TextAlign.Center),
        )
        BasicText(
            text = OnboardingLabels.WELCOME_SUBTITLE,
            style = onboardingSubtitleStyle(colors.onSurfaceVariant, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(heroParagraphWidthFraction),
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
        centerWhenShort = false,
        footer = {
            PrimaryCtaButton(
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
        BasicText(text = subtitle, style = onboardingSubtitleStyle(colors.onSurfaceVariant))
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

/**
 * `Onboarding.dc.html`'s own hand-off card for the Account step: icon, "Paso 2
 * de 3", [OnboardingLabels.ACCOUNT_INTRO_TITLE] and its paragraph, one CTA into
 * the real form below. See [OnboardingStep.AccountIntro]'s own KDoc for why
 * this is a distinct step rather than folded into that form.
 */
@Composable
private fun AccountIntroStepBody(onContinue: () -> Unit) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors

    StepScaffold(
        centerWhenShort = true,
        footer = {
            PrimaryCtaButton(
                label = OnboardingLabels.ACCOUNT_INTRO_CTA,
                onClick = onContinue,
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
            text = OnboardingLabels.ACCOUNT_INTRO_EYEBROW,
            style = typography.caption.copy(
                color = colors.primary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        BasicText(
            text = OnboardingLabels.ACCOUNT_INTRO_TITLE,
            style = typography.headline.copy(textAlign = TextAlign.Center),
        )
        BasicText(
            text = OnboardingLabels.ACCOUNT_INTRO_SUBTITLE,
            style = onboardingSubtitleStyle(colors.onSurfaceVariant, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(heroParagraphWidthFraction),
        )
    }
}

@Composable
private fun AccountStepBody(
    form: OnboardingForm,
    balanceProblem: BalanceProblem?,
    minimumBalanceProblem: BalanceProblem?,
    onFormChange: (OnboardingForm) -> Unit,
    canContinue: Boolean,
    onContinue: () -> Unit,
) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    StepScaffold(
        centerWhenShort = false,
        footer = {
            PrimaryCtaButton(
                label = OnboardingLabels.ACCOUNT_CTA,
                onClick = onContinue,
                enabled = canContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        // No icon, no "Paso 2 de 3", no descriptive paragraph: `AccountEdit.dc.html`'s
        // own header is only this one title, in its top bar — see `ACCOUNT_FORM_TITLE`'s
        // own KDoc for why the longer version does not belong on this screen.
        BasicText(text = OnboardingLabels.ACCOUNT_FORM_TITLE, style = typography.title)

        BiyuyoTextField(
            value = form.accountName,
            onValueChange = { onFormChange(form.copy(accountName = it)) },
            label = OnboardingLabels.ACCOUNT_NAME,
            placeholder = OnboardingLabels.ACCOUNT_NAME_HINT,
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BasicText(
                text = OnboardingLabels.ACCOUNT_TYPE_LABEL,
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
            AccountTypeGrid(
                selected = form.accountType,
                onSelect = { onFormChange(form.copy(accountType = it)) },
            )
        }

        BiyuyoTextField(
            value = form.openingBalance,
            onValueChange = { onFormChange(form.copy(openingBalance = it)) },
            label = OnboardingLabels.OPENING_BALANCE,
            placeholder = OnboardingLabels.OPENING_BALANCE_HINT,
            keyboardType = KeyboardType.Decimal,
            isError = balanceProblem != null,
            supportingText = balanceProblem?.let { OnboardingLabels.balanceMessage(it) },
        )

        // The account's OWN currency — seeded from the base currency chosen a
        // step ago (`OnboardingViewModel.goToAccount`), but independently
        // changeable here. [accountCurrencyOptions]' own four-currency
        // shortlist, not the full catalog: this is the account's actual
        // holding currency, and an account in USDT is the ordinary
        // multi-currency case this field exists to allow, not an edge case.
        AccountCurrencyField(
            selected = accountCurrencyOptions.firstOrNull { it.code == form.accountCurrency?.value }
                ?: accountCurrencyOptions.first(),
            onSelect = { onFormChange(form.copy(accountCurrency = CurrencyCode(it.code))) },
        )

        // No date picker in this pass — the wizard has always opened the account
        // on whatever `today()` resolves to at submission, never a user choice,
        // and this row states that fact rather than implying it is editable.
        ReadOnlyInfoRow(
            icon = PhosphorIcons.Regular.CalendarBlank,
            label = OnboardingLabels.OPENING_DATE_LABEL,
            value = "Hoy",
        )

        BiyuyoTextField(
            value = form.minimumBalance,
            onValueChange = { onFormChange(form.copy(minimumBalance = it)) },
            label = OnboardingLabels.MINIMUM_BALANCE_LABEL,
            placeholder = OnboardingLabels.MINIMUM_BALANCE_HINT,
            keyboardType = KeyboardType.Decimal,
            isError = minimumBalanceProblem != null,
            supportingText = minimumBalanceProblem?.let { OnboardingLabels.balanceMessage(it) }
                ?: OnboardingLabels.MINIMUM_BALANCE_OPTIONAL,
        )

        ToggleRow(
            icon = PhosphorIcons.Regular.Bell,
            label = OnboardingLabels.ALERT_TOGGLE_LABEL,
            checked = form.alertEnabled,
            onCheckedChange = { onFormChange(form.copy(alertEnabled = it)) },
        ) {
            AlertThresholdStepper(
                percent = form.warningThresholdPercent,
                onPercentChange = { onFormChange(form.copy(warningThresholdPercent = it)) },
            )
        }
    }
}

/**
 * `Onboarding.dc.html`'s own hand-off card for the Source step: icon, "Paso 3
 * de 3 · opcional", [OnboardingLabels.SOURCE_INTRO_TITLE] and its paragraph,
 * one CTA into the real form below plus its own "Saltar por ahora" — the ONE
 * place this wizard can skip the income source entirely, matching the
 * reference: `FuenteIngresoEdit.dc.html` has no skip control of its own.
 */
@Composable
private fun SourceIntroStepBody(onContinue: () -> Unit, onSkip: () -> Unit, isSubmitting: Boolean) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors

    StepScaffold(
        centerWhenShort = true,
        footer = {
            PrimaryCtaButton(
                label = if (isSubmitting) OnboardingLabels.SUBMITTING else OnboardingLabels.SOURCE_INTRO_CTA,
                onClick = onContinue,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                label = OnboardingLabels.SOURCE_INTRO_SKIP,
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
            text = OnboardingLabels.SOURCE_INTRO_EYEBROW,
            style = typography.caption.copy(
                color = colors.primary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        BasicText(
            text = OnboardingLabels.SOURCE_INTRO_TITLE,
            style = typography.headline.copy(textAlign = TextAlign.Center),
        )
        BasicText(
            text = OnboardingLabels.SOURCE_INTRO_SUBTITLE,
            style = onboardingSubtitleStyle(colors.onSurfaceVariant, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(heroParagraphWidthFraction),
        )
    }
}

@Composable
private fun SourceStepBody(
    form: OnboardingForm,
    isSubmitting: Boolean,
    darkTheme: Boolean,
    onFormChange: (OnboardingForm) -> Unit,
    onCreateSource: () -> Unit,
) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val selectedColorOption = entitySwatches.first { it.key == form.incomeSourceColor }
    val selectedIcon = onboardingIncomeIconOptions.first { it.key == form.incomeSourceIcon }.icon

    StepScaffold(
        centerWhenShort = false,
        footer = {
            PrimaryCtaButton(
                label = if (isSubmitting) OnboardingLabels.SUBMITTING else OnboardingLabels.SOURCE_CTA,
                onClick = onCreateSource,
                enabled = !isSubmitting && form.incomeSourceName.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        // Same reasoning as `AccountStepBody`: `FuenteIngresoEdit.dc.html`'s own
        // header is only this title — no icon, no "Paso 3 de 3 · opcional", no
        // paragraph. See `SOURCE_FORM_TITLE`'s own KDoc.
        BasicText(text = OnboardingLabels.SOURCE_FORM_TITLE, style = typography.title)

        IncomeLivePreview(
            icon = selectedIcon,
            colorOption = selectedColorOption,
            name = form.incomeSourceName,
            darkTheme = darkTheme,
        )

        BiyuyoTextField(
            value = form.incomeSourceName,
            onValueChange = { onFormChange(form.copy(incomeSourceName = it)) },
            label = OnboardingLabels.INCOME_SOURCE,
            placeholder = OnboardingLabels.INCOME_SOURCE_HINT,
            imeAction = ImeAction.Done,
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BasicText(
                text = OnboardingLabels.SOURCE_ICON_LABEL,
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
            IncomeIconGrid(
                selected = form.incomeSourceIcon,
                tint = selectedColorOption.swatch,
                onSelect = { onFormChange(form.copy(incomeSourceIcon = it)) },
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BasicText(
                text = OnboardingLabels.SOURCE_COLOR_LABEL,
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
            IncomeColorRow(
                selected = form.incomeSourceColor,
                onSelect = { onFormChange(form.copy(incomeSourceColor = it)) },
            )
        }

        ToggleRow(
            icon = PhosphorIcons.Regular.ArrowsSplit,
            label = OnboardingLabels.SOURCE_CONTEXT_LABEL,
            checked = form.incomeSourceSeparateContext,
            onCheckedChange = { onFormChange(form.copy(incomeSourceSeparateContext = it)) },
        ) {
            BasicText(
                text = OnboardingLabels.SOURCE_CONTEXT_EXPLANATION,
                style = typography.caption.copy(color = colors.onSurface3),
            )
        }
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
        centerWhenShort = true,
        footer = {
            PrimaryCtaButton(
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
            style = typography.headline.copy(textAlign = TextAlign.Center),
        )
        if (completedStepLabels.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(LocalSurfaceStyle.current.surfaceModifier(BiyuyoTheme.shapes.card, SurfaceRole.Card))
                    .padding(spacing.lg),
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
        centerWhenShort = true,
        footer = {
            PrimaryCtaButton(
                label = OnboardingLabels.DONE_CTA,
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        MascotCard(size = completedMascotSize, contentDescription = "Biyuyo")
        BasicText(
            text = OnboardingLabels.DONE_TITLE,
            style = typography.headline.copy(textAlign = TextAlign.Center),
        )
        BasicText(
            text = OnboardingLabels.DONE_SUBTITLE,
            style = onboardingSubtitleStyle(colors.onSurfaceVariant, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(heroParagraphWidthFraction),
        )
    }
}

/**
 * The first-run wizard: eight steps matching the reference design
 * (`Onboarding.dc.html` in the Claude Design project) — Welcome, Currency,
 * AccountIntro, Account, SourceIntro, Source, Error and Completed.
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
    onAccountIntroContinue: () -> Unit,
    onAccountContinue: () -> Unit,
    onSourceIntroContinue: () -> Unit,
    onCreateSource: () -> Unit,
    onSkipSource: () -> Unit,
    onRetry: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    // Not read ambiently: nothing in this module's composition local set carries
    // it, and `androidApp` (the only real caller) already holds it as explicit
    // state for the same reason `ComponentCatalog` takes it as a parameter
    // rather than reaching for one. Defaults to light, matching `BiyuyoTheme`'s
    // own light-first default.
    darkTheme: Boolean = false,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val platformViewConfiguration = LocalViewConfiguration.current
    val touchTargetSize = minimumTouchTargetSize
    val onboardingViewConfiguration: ViewConfiguration =
        remember(platformViewConfiguration, touchTargetSize) {
            object : ViewConfiguration by platformViewConfiguration {
                override val minimumTouchTargetSize: DpSize = DpSize(
                    width = touchTargetSize,
                    height = touchTargetSize,
                )
            }
        }

    CompositionLocalProvider(LocalViewConfiguration provides onboardingViewConfiguration) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
            // The mesh is what the reference design's own background is — and
            // what gives the glass tier's buttons and cards something varied to
            // refract. A flat `colors.background` behind a glass fill reads as a
            // plain solid color, which is indistinguishable from not being glass
            // at all.
            .biyuyoMeshBackground(darkTheme)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // AccountIntro shares Account's dot and SourceIntro shares Source's: the
        // reference's own 3-dot indicator (`stepOrder = ['currency','account','source']`
        // in `Onboarding.dc.html`) treats each hand-off card and the real form it
        // leads to as one conceptual step, not two.
        val progressIndex = when (state.step) {
            OnboardingStep.Currency -> 0
            OnboardingStep.AccountIntro, OnboardingStep.Account -> 1
            OnboardingStep.SourceIntro, OnboardingStep.Source -> 2
            else -> null
        }
        if (progressIndex != null) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = spacing.sm), contentAlignment = Alignment.Center) {
                OnboardingProgressDots(activeIndex = progressIndex)
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            val motionStandard = BiyuyoTheme.motion.standard
            val motionEnter = BiyuyoTheme.motion.enter
            val motionExit = BiyuyoTheme.motion.exit
            AnimatedContent(
                targetState = state.step,
                modifier = Modifier.fillMaxSize(),
                label = "onboardingStep",
                transitionSpec = {
                    // Directional rather than a plain cross-fade, and the direction
                    // itself follows `OnboardingStep`'s declaration order (Welcome <
                    // Currency < AccountIntro < Account < SourceIntro < Source < Error
                    // < Completed): moving to a LATER step slides the new content in
                    // from the trailing edge as
                    // the old one recedes toward the leading edge, and the system
                    // back button (wired in `androidApp`, the only caller that knows
                    // about hardware back) reverses both the step and this slide by
                    // landing on an EARLIER ordinal.
                    val forward = targetState.ordinal > initialState.ordinal
                    val enterOffset: (Int) -> Int = if (forward) { width -> width / 4 } else { width -> -width / 4 }
                    val exitOffset: (Int) -> Int = if (forward) { width -> -width / 4 } else { width -> width / 4 }

                    (
                        slideInHorizontally(
                            animationSpec = stepTransitionSpec(motionStandard, motionEnter),
                            initialOffsetX = enterOffset,
                        ) +
                            fadeIn(stepTransitionSpec(motionStandard, motionEnter))
                        )
                        .togetherWith(
                            slideOutHorizontally(
                                animationSpec = stepTransitionSpec(motionStandard, motionExit),
                                targetOffsetX = exitOffset,
                            ) +
                                fadeOut(stepTransitionSpec(motionStandard, motionExit)),
                        )
                },
            ) { step ->
                when (step) {
                    OnboardingStep.Welcome -> WelcomeStepBody(onStart = onStart)
                    OnboardingStep.Currency -> CurrencyStepBody(
                        form = state.form,
                        onFormChange = onFormChange,
                        canContinue = state.currencyStepValid,
                        onContinue = onCurrencyContinue,
                    )
                    OnboardingStep.AccountIntro -> AccountIntroStepBody(onContinue = onAccountIntroContinue)
                    OnboardingStep.Account -> AccountStepBody(
                        form = state.form,
                        balanceProblem = state.balanceProblem,
                        minimumBalanceProblem = state.minimumBalanceProblem,
                        onFormChange = onFormChange,
                        canContinue = state.accountStepValid,
                        onContinue = onAccountContinue,
                    )
                    OnboardingStep.SourceIntro -> SourceIntroStepBody(
                        onContinue = onSourceIntroContinue,
                        onSkip = onSkipSource,
                        isSubmitting = state.isSubmitting,
                    )
                    OnboardingStep.Source -> SourceStepBody(
                        form = state.form,
                        isSubmitting = state.isSubmitting,
                        darkTheme = darkTheme,
                        onFormChange = onFormChange,
                        onCreateSource = onCreateSource,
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
}
}
