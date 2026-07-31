package com.myfinances.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.adamglin.phosphoricons.regular.ArrowsSplit
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.Bell
import com.adamglin.phosphoricons.regular.Briefcase
import com.adamglin.phosphoricons.regular.Building
import com.adamglin.phosphoricons.regular.Buildings
import com.adamglin.phosphoricons.regular.CalendarBlank
import com.adamglin.phosphoricons.regular.CaretRight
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
import com.myfinances.designsystem.background.biyuyoMeshBackground
import com.myfinances.designsystem.color.IncomeSourceColorOption
import com.myfinances.designsystem.color.incomeSourceColorOptions
import com.myfinances.designsystem.dimension.smallGlyphIconSize
import com.myfinances.designsystem.dimension.stepHeaderIconSize
import com.myfinances.money.CurrencyCode
import com.myfinances.money.CurrencyDefinition
import com.myfinances.onboarding.domain.FirstAccountType
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.field.BiyuyoTextField
import androidx.compose.foundation.horizontalScroll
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

    const val ACCOUNT_STEP_LABEL = "Paso 2 de 3"
    const val ACCOUNT_TITLE = "Crea tu primera cuenta"
    const val ACCOUNT_SUBTITLE = "¿Dónde tienes tus riales? Puede ser efectivo, un banco o una " +
        "billetera. Después agregas las que quieras."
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

    const val SOURCE_STEP_LABEL = "Paso 3 de 3 · opcional"
    const val SOURCE_TITLE = "¿De dónde viene tu plata?"
    const val SOURCE_SUBTITLE = "Crea una fuente de ingreso, como tu salario. Es opcional: " +
        "podés agregarla después desde Fuentes de ingreso."
    const val SOURCE_PREVIEW_HINT = "Así se va a ver al elegir un ingreso"
    const val INCOME_SOURCE = "Fuente de ingreso (opcional)"
    const val INCOME_SOURCE_HINT = "Sueldo"
    const val SOURCE_ICON_LABEL = "Ícono"
    const val SOURCE_COLOR_LABEL = "Color"
    const val SOURCE_CONTEXT_LABEL = "Contexto separado"
    const val SOURCE_CONTEXT_EXPLANATION = "Separa los movimientos de esta fuente en los reportes."
    const val SOURCE_CTA = "Crear fuente"
    const val SOURCE_SKIP = "Saltar por ahora"

    /** One label per [FirstAccountType] — an exhaustive `when` with no `else`, same as [failureMessage]. */
    fun accountTypeLabel(type: FirstAccountType): String = when (type) {
        FirstAccountType.CASH -> "Efectivo"
        FirstAccountType.BANK -> "Banco"
        FirstAccountType.SAVINGS -> "Ahorros"
        FirstAccountType.CREDIT_CARD -> "Tarjeta"
    }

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
    // Null for `accountCurrencyOptions`: nine rows already read as a longer list
    // than three, and there is no curated one-line reason to pick each of the
    // six catalog entries the Currency step's own shortlist leaves out.
    val sub: String? = null,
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
 * The Account step's OWN currency choice — every currency
 * [com.myfinances.money.CurrencyDefinition] supports, not the Currency step's
 * three-option shortlist.
 *
 * The two are deliberately independent: [OnboardingForm.baseCurrency] is the
 * currency net worth gets REPORTED in (`:shared:exchange` converts every
 * account into it for the dashboard total), while an account's own currency is
 * simply whatever it actually holds. Locking the first account to the base
 * currency — this screen's own first version did — breaks the moment a user
 * has accounts in more than one currency, which the app's own multi-currency
 * support exists to allow.
 *
 * Spanish display names, not [com.myfinances.money.CurrencyDefinition.displayName]:
 * that field is an English catalog description ("Argentine Peso"), never meant
 * for user-facing text in this app's own voice.
 */
private val accountCurrencyDisplayNames: Map<String, String> = mapOf(
    "USD" to "Dólar estadounidense",
    "VES" to "Bolívar venezolano",
    "EUR" to "Euro",
    "ARS" to "Peso argentino",
    "BRL" to "Real brasileño",
    "GBP" to "Libra esterlina",
    "USDT" to "Tether",
    "JPY" to "Yen japonés",
    "KWD" to "Dinar kuwaití",
)

internal val accountCurrencyOptions: List<OnboardingCurrencyOption> = CurrencyDefinition.all.map { definition ->
    OnboardingCurrencyOption(
        code = definition.code,
        // "Bs." for VES, matching `onboardingCurrencyOptions`' own override — the
        // ISO code otherwise, which is how the other eight are actually recognized.
        tileLabel = if (definition.code == "VES") "Bs." else definition.code,
        name = accountCurrencyDisplayNames[definition.code] ?: definition.code,
    )
}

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
 * How long a step-to-step transition takes. Quick enough that six steps in a
 * row never feel like a wait, slow enough to read as motion rather than a cut.
 */
private const val stepTransitionMillis = 260

private fun <T> stepTransitionSpec() = tween<T>(durationMillis = stepTransitionMillis)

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
private fun onboardingSubtitleStyle(color: Color) =
    BiyuyoTheme.typography.body.copy(
        color = color,
        fontSize = onboardingBodyFontSize,
        lineHeight = onboardingBodyLineHeight,
    )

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
            option.sub?.let { BasicText(text = it, style = typography.caption.copy(color = colors.onSurface3)) }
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

/** The account type grid cell's icon size — a first-run flourish this one row alone wants. */
private val accountTypeIconSize = 20.dp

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

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        FirstAccountType.entries.forEach { type ->
            val active = type == selected
            val contentColor = if (active) onColorFor(colors.primary) else colors.onSurfaceVariant
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(if (active) colors.primary else colors.surface, shape)
                    .let { if (!active) it.border(currencyOptionUnselectedBorder, colors.outline, shape) else it }
                    .clickable(onClick = { onSelect(type) })
                    .padding(vertical = spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                BiyuyoIcon(
                    icon = accountTypeIcon(type),
                    contentDescription = null,
                    tint = contentColor,
                    size = accountTypeIconSize,
                )
                BasicText(
                    text = OnboardingLabels.accountTypeLabel(type),
                    style = typography.caption.copy(color = contentColor, fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

/** A row's icon tile size, shared by every glass info row below. */
private val infoRowIconTileSize = 36.dp
private val infoRowIconSize = 19.dp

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
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceVariant, BiyuyoTheme.shapes.card)
            .padding(spacing.md),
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
    Box(
        modifier = modifier
            .size(width = toggleTrackWidth, height = toggleTrackHeight)
            .background(if (checked) colors.primary else colors.surface3, BiyuyoTheme.shapes.pill)
            .clickable(onClick = { onCheckedChange(!checked) }),
    ) {
        Box(
            modifier = Modifier
                .padding(start = if (checked) toggleTrackWidth - toggleKnobSize - toggleKnobInset else toggleKnobInset)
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
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceVariant, BiyuyoTheme.shapes.card)
            .padding(spacing.md),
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

private val stepperButtonSize = 32.dp
private val alertThresholdMin = 100
private val alertThresholdMax = 300
private val alertThresholdStep = 5

/** The +/- stepper's own glyph size — smaller than [smallGlyphIconSize], this row's buttons are compact by design. */
private val stepperGlyphSize = 18.dp

/** The stepper's percentage readout — sized down from [BiyuyoTheme]'s mono `display` style, same pattern as [currencyTileFontSize]. */
private val stepperPercentFontSize = 15.sp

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
                Box(
                    modifier = Modifier
                        .size(stepperButtonSize)
                        .background(colors.surface, BiyuyoTheme.shapes.pill)
                        .clickable(
                            onClick = { onPercentChange((percent - alertThresholdStep).coerceIn(alertThresholdMin, alertThresholdMax)) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    BiyuyoIcon(icon = PhosphorIcons.Regular.Minus, contentDescription = "Bajar umbral", tint = colors.onSurfaceVariant, size = stepperGlyphSize)
                }
                BasicText(
                    text = "$percent%",
                    style = typography.display.copy(fontSize = stepperPercentFontSize, color = colors.primary),
                )
                Box(
                    modifier = Modifier
                        .size(stepperButtonSize)
                        .background(colors.surface, BiyuyoTheme.shapes.pill)
                        .clickable(
                            onClick = { onPercentChange((percent + alertThresholdStep).coerceIn(alertThresholdMin, alertThresholdMax)) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    BiyuyoIcon(icon = PhosphorIcons.Regular.Plus, contentDescription = "Subir umbral", tint = colors.onSurfaceVariant, size = stepperGlyphSize)
                }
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
private val incomeIconGridCellSize = 20.dp
private val incomeColorSwatchSize = 36.dp

/** The live preview's own glyph, sized up from [incomeIconGridCellSize] to read as the "real" row it previews. */
private val incomePreviewGlyphSize = 23.dp

/** An active icon-grid cell's fill — a soft wash of the swatch color, not the full-strength [IncomeSourceColorOption.swatch] the border already carries. */
private val incomeIconActiveFillAlpha = 0.16f

/** An active icon-grid cell's border — thinner than [currencyOptionSelectedBorder]'s 2dp: this ring frames a small icon tile, not a full-width row. */
private val incomeIconActiveBorder = 1.5.dp

/** How the just-picked icon/color would render as a real income source row, above the fields that choose them. */
@Composable
private fun IncomeLivePreview(icon: ImageVector, colorOption: IncomeSourceColorOption, name: String, darkTheme: Boolean, modifier: Modifier = Modifier) {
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
    val columns = 6

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        onboardingIncomeIconOptions.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                row.forEach { option ->
                    val active = option.key == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(
                                if (active) tint.copy(alpha = incomeIconActiveFillAlpha) else colors.surfaceVariant,
                                BiyuyoTheme.shapes.iconTile,
                            )
                            .let {
                                if (active) it.border(incomeIconActiveBorder, tint, BiyuyoTheme.shapes.iconTile) else it
                            }
                            .clickable(onClick = { onSelect(option.key) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        BiyuyoIcon(
                            icon = option.icon,
                            contentDescription = null,
                            tint = if (active) tint else colors.onSurfaceVariant,
                            size = incomeIconGridCellSize,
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
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        incomeSourceColorOptions.forEach { option ->
            val active = option.key == selected
            Box(
                modifier = Modifier
                    .size(incomeColorSwatchSize)
                    .background(option.swatch, BiyuyoTheme.shapes.pill)
                    .let {
                        if (active) it.border(currencyOptionSelectedBorder, BiyuyoTheme.colors.onSurface, BiyuyoTheme.shapes.pill) else it
                    }
                    .clickable(onClick = { onSelect(option.key) }),
                contentAlignment = Alignment.Center,
            ) {
                if (active) {
                    BiyuyoIcon(
                        icon = PhosphorIcons.Regular.CheckCircle,
                        contentDescription = "Seleccionado",
                        tint = onColorFor(option.swatch),
                        size = stepperGlyphSize,
                    )
                }
            }
        }
    }
}

/**
 * The layout every step shares: a content area (top-aligned for data-entry
 * steps, centered for hero/confirmation ones WHEN IT FITS) with the step's
 * call-to-action pinned below it — never inside the scroll, so the button is
 * never lost off-screen on a short device the way the single-screen form's
 * failure banner once was.
 *
 * Every step scrolls, including the "centered" ones: [centerWhenShort] only
 * changes whether short content centers vertically or stacks from the top. A
 * hero step's content is short on almost every real device, but "almost" is
 * not "always" — the bigger paragraph spacing this screen gained made the
 * Welcome step's own text overflow the smallest phone this app targets, and a
 * step with no scroll at all would have clipped it with no way to reach the
 * rest. `heightIn(min = maxHeight)` is what makes centering possible without
 * giving that up: `Modifier.verticalScroll` measures its child with unbounded
 * height, which leaves `Arrangement.Center` nothing to distribute and silently
 * collapses it to top-alignment — forcing a minimum height equal to the
 * viewport restores the leftover space centering needs, while content taller
 * than that minimum still grows past it and scrolls instead of clipping.
 */
@Composable
private fun StepScaffold(
    centerWhenShort: Boolean,
    footer: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = BiyuyoTheme.spacing
    Column(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .let { if (centerWhenShort) it.heightIn(min = viewportHeight) else it }
                    // `xl`/`lg`, not `lg`/`md`: the reference design's own steps pad
                    // roughly 20-34dp around their content, a full tier above what
                    // this screen shipped with — cramped enough that it was one of
                    // the first things flagged once the redesign hit a real device.
                    .padding(spacing.xl),
                verticalArrangement = if (centerWhenShort) Arrangement.Center else Arrangement.spacedBy(spacing.lg),
                horizontalAlignment = if (centerWhenShort) Alignment.CenterHorizontally else Alignment.Start,
                content = content,
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = spacing.xl, vertical = spacing.lg),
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
        centerWhenShort = true,
        footer = {
            FilledButton(label = OnboardingLabels.WELCOME_CTA, onClick = onStart, modifier = Modifier.fillMaxWidth())
        },
    ) {
        MascotCard(size = welcomeMascotSize, contentDescription = "Biyuyo")
        BasicText(text = OnboardingLabels.WELCOME_TITLE, style = typography.headline)
        BasicText(
            text = OnboardingLabels.WELCOME_SUBTITLE,
            style = onboardingSubtitleStyle(colors.onSurfaceVariant),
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
        BasicText(text = OnboardingLabels.ACCOUNT_SUBTITLE, style = onboardingSubtitleStyle(colors.onSurfaceVariant))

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
        // changeable here. Full catalog, not the Currency step's three-option
        // shortlist: this is the account's actual holding currency, and an
        // account in USDT or a currency the base-currency shortlist never
        // offered is the ordinary multi-currency case, not an edge case.
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BasicText(
                text = OnboardingLabels.CURRENCY_ROW_LABEL,
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                accountCurrencyOptions.forEach { option ->
                    CurrencyOptionRow(
                        option = option,
                        selected = form.accountCurrency == CurrencyCode(option.code),
                        onClick = { onFormChange(form.copy(accountCurrency = CurrencyCode(option.code))) },
                    )
                }
            }
        }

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

@Composable
private fun SourceStepBody(
    form: OnboardingForm,
    isSubmitting: Boolean,
    darkTheme: Boolean,
    onFormChange: (OnboardingForm) -> Unit,
    onCreateSource: () -> Unit,
    onSkip: () -> Unit,
) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val selectedColorOption = incomeSourceColorOptions.first { it.key == form.incomeSourceColor }
    val selectedIcon = onboardingIncomeIconOptions.first { it.key == form.incomeSourceIcon }.icon

    StepScaffold(
        centerWhenShort = false,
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
        BasicText(text = OnboardingLabels.SOURCE_SUBTITLE, style = onboardingSubtitleStyle(colors.onSurfaceVariant))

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
        centerWhenShort = true,
        footer = {
            FilledButton(label = OnboardingLabels.DONE_CTA, onClick = onContinue, modifier = Modifier.fillMaxWidth())
        },
    ) {
        MascotCard(size = completedMascotSize, contentDescription = "Biyuyo")
        BasicText(text = OnboardingLabels.DONE_TITLE, style = typography.headline)
        BasicText(
            text = OnboardingLabels.DONE_SUBTITLE,
            style = onboardingSubtitleStyle(colors.onSurfaceVariant),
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
    // Not read ambiently: nothing in this module's composition local set carries
    // it, and `androidApp` (the only real caller) already holds it as explicit
    // state for the same reason `ComponentCatalog` takes it as a parameter
    // rather than reaching for one. Defaults to light, matching `BiyuyoTheme`'s
    // own light-first default.
    darkTheme: Boolean = false,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            // The mesh is what the reference design's own background is — and
            // what gives the glass tier's buttons and cards something varied to
            // refract. A flat `colors.background` behind a glass fill reads as a
            // plain solid color, which is indistinguishable from not being glass
            // at all.
            .biyuyoMeshBackground(darkTheme),
    ) {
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
            AnimatedContent(
                targetState = state.step,
                label = "onboardingStep",
                transitionSpec = {
                    // A step always moves FORWARD (there is no back navigation in
                    // this wizard — see `OnboardingStep`'s own KDoc), so the
                    // transition is directional rather than a plain cross-fade:
                    // the new step slides in from the trailing edge as the old
                    // one recedes, matching the sense of moving ahead.
                    (slideInHorizontally(animationSpec = stepTransitionSpec()) { it / 4 } + fadeIn(stepTransitionSpec()))
                        .togetherWith(
                            slideOutHorizontally(animationSpec = stepTransitionSpec()) { -it / 4 } +
                                fadeOut(stepTransitionSpec()),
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
                    OnboardingStep.Account -> AccountStepBody(
                        form = state.form,
                        balanceProblem = state.balanceProblem,
                        minimumBalanceProblem = state.minimumBalanceProblem,
                        onFormChange = onFormChange,
                        canContinue = state.accountStepValid,
                        onContinue = onAccountContinue,
                    )
                    OnboardingStep.Source -> SourceStepBody(
                        form = state.form,
                        isSubmitting = state.isSubmitting,
                        darkTheme = darkTheme,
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
}
