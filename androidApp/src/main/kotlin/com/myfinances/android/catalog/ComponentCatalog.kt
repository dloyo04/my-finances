package com.myfinances.android.catalog

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.Briefcase
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.CreditCard
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.ShoppingCart
import com.adamglin.phosphoricons.regular.Wallet
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.ui.amount.AmountDisplay
import com.myfinances.ui.amount.AmountEntryField
import com.myfinances.ui.badge.StatusBadge
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.OutlinedButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.button.TonalButton
import com.myfinances.ui.chip.AddChip
import com.myfinances.ui.chip.Chip
import com.myfinances.ui.entry.AccountCard
import com.myfinances.ui.entry.EntryRow
import com.myfinances.ui.form.FormTopBar
import com.myfinances.ui.keypad.KeypadKey
import com.myfinances.ui.keypad.NumericKeypad
import com.myfinances.ui.progress.ProgressBar
import com.myfinances.ui.toggle.BiyuyoSwitch
import com.myfinances.ui.toggle.SegmentedOption
import com.myfinances.ui.toggle.SegmentedToggle
import com.myfinances.uiglass.BiyuyoBackdrop
import com.myfinances.uiglass.biyuyoGlassSource
import com.myfinances.uiglass.glassTierDiagnostics
import com.myfinances.uiglass.liquidGlass
import com.myfinances.uiglass.rememberBiyuyoBackdrop
import com.myfinances.uiglass.rememberCombinedBiyuyoBackdrop

/**
 * A dev-only gallery that renders every `:core:ui` dumb component over the
 * mesh background, with a live Solid⇄Glass switch. Its whole reason to exist
 * is to prove the switchability seam on-device: the toggle re-injects the
 * ambient [com.myfinances.designsystem.LocalSurfaceStyle] for the entire tree,
 * so every surface-bearing component flips tier without a single per-component
 * edit. Not a product screen — no ViewModel, no navigation, no persistence.
 */
@Composable
fun ComponentCatalog(
    backdrop: BiyuyoBackdrop,
    glassOn: Boolean,
    onToggleGlass: (Boolean) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    meshColors: List<Color>,
    accent: Color,
    paletteIndex: Int,
    onSelectPalette: (Int) -> Unit,
    backgroundStyle: BackgroundStyle,
    onSelectBackground: (BackgroundStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing

    Box(modifier = modifier.fillMaxSize()) {
        // The layer the glass samples. ORDER IS THE WHOLE TRICK: the capture
        // mark (`biyuyoGlassSource`) comes FIRST, so the mesh drawn after it
        // lands inside the captured layer — with the mark last, the layer
        // captured nothing and the lens had no pixels to bend. The opaque
        // theme base is drawn into the backdrop itself (MainActivity).
        Box(
            modifier = Modifier
                .matchParentSize()
                .biyuyoGlassSource(backdrop)
                // The opaque base must be painted HERE, not only into the
                // backdrop: drawing it inside `rememberBiyuyoBackdrop` fills
                // only the layer the glass samples, leaving the visible screen
                // on the Android window background — which never follows the
                // theme or the palette.
                .background(BiyuyoTheme.colors.background)
                .then(
                    when (backgroundStyle) {
                        BackgroundStyle.Mesh -> Modifier.paletteMesh(meshColors)
                        BackgroundStyle.MeshIntenso -> Modifier.paletteMesh(meshColors, intensity = 2.1f)
                        // Dark gets the stronger push: these signed offsets
                        // travel toward tints that sit far from a near-black
                        // base and much closer to a near-white one, so the same
                        // amplitude reads louder in light than in dark.
                        BackgroundStyle.Organico -> Modifier.organicNoise(
                            base = BiyuyoTheme.colors.background,
                            tintA = meshColors[0],
                            tintB = meshColors[1],
                            intensity = if (darkTheme) 1.7f else 1.2f,
                        )
                        BackgroundStyle.OrganicoIntenso -> Modifier.organicNoise(
                            base = BiyuyoTheme.colors.background,
                            tintA = meshColors[0],
                            tintB = meshColors[1],
                            intensity = if (darkTheme) 3.0f else 2.2f,
                        )
                        BackgroundStyle.Plano -> Modifier
                        BackgroundStyle.Gradiente -> Modifier.background(
                            Brush.verticalGradient(
                                listOf(BiyuyoTheme.colors.background, BiyuyoTheme.colors.surfaceVariant),
                            ),
                        )
                    },
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Header(
                glassOn = glassOn,
                onToggleGlass = onToggleGlass,
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme,
                paletteIndex = paletteIndex,
                onSelectPalette = onSelectPalette,
                backgroundStyle = backgroundStyle,
                onSelectBackground = onSelectBackground,
            )

            Section("Buttons — Filled / Tonal") {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    FilledButton(label = "Guardar", onClick = {})
                    TonalButton(label = "Duplicar", onClick = {})
                }
            }

            Section("Buttons — Outlined / Text (no fill, no style seam)") {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    OutlinedButton(label = "Cancelar", onClick = {})
                    TextButton(label = "Omitir", onClick = {})
                }
            }

            Section("Buttons — disabled") {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    FilledButton(label = "Guardar", onClick = {}, enabled = false)
                    OutlinedButton(label = "Cancelar", onClick = {}, enabled = false)
                }
            }

            Section("StatusBadge — every semantic role") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        StatusBadge("Activo", BiyuyoTheme.semanticColors.income)
                        StatusBadge("Vencido", BiyuyoTheme.semanticColors.expense)
                        StatusBadge("Transf.", BiyuyoTheme.semanticColors.transfer)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        StatusBadge("Pausado", BiyuyoTheme.semanticColors.adjustment)
                        StatusBadge("Eliminar", BiyuyoTheme.semanticColors.destructive)
                    }
                }
            }

            Section("Chip") {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Chip(label = "Todos", selected = true, onClick = {})
                    Chip(label = "Ingresos", onClick = {})
                    Chip(
                        label = "Gastos",
                        onClick = {},
                        tint = BiyuyoTheme.semanticColors.expense.fg,
                    )
                    Chip(
                        label = "Este mes",
                        selected = true,
                        onClick = {},
                        tint = accent,
                    )
                }
            }

            Section("ProgressBar — varias métricas") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    ProgressBar(
                        progress = 0.62f,
                        tint = BiyuyoTheme.colors.primary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ProgressBar(
                        progress = 0.28f,
                        tint = BiyuyoTheme.semanticColors.income.fg,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ProgressBar(
                        progress = 0.91f,
                        tint = BiyuyoTheme.semanticColors.expense.fg,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // A metric with no money meaning (a savings-goal pace, a
                    // budget period elapsed) — the accent's natural home, since
                    // painting it green or coral would imply income/expense.
                    ProgressBar(
                        progress = 0.45f,
                        tint = accent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Section("SegmentedToggle — primary / accent") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    var selected by remember { mutableIntStateOf(0) }
                    SegmentedToggle(
                        options = listOf("Gastos", "Ingresos", "Transf."),
                        selectedIndex = selected,
                        onSelect = { selected = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    var period by remember { mutableIntStateOf(1) }
                    SegmentedToggle(
                        options = listOf("Semana", "Mes", "Año"),
                        selectedIndex = period,
                        onSelect = { period = it },
                        tint = accent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Section("GlassSlider — combined backdrop, chromatic thumb") {
                // The tutorial's slider: the track is captured into its OWN
                // backdrop, and the thumb refracts screen + track at once via
                // a combined backdrop. Lens-only (no blur/vibrancy), with
                // chromatic aberration for the prismatic edge.
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val trackBackdrop = rememberBiyuyoBackdrop()
                    val thumbBackdrop = rememberCombinedBiyuyoBackdrop(backdrop, trackBackdrop)
                    val maxOffsetPx = with(LocalDensity.current) { (maxWidth - 56.dp).toPx() }
                    var thumbOffsetPx by remember(maxOffsetPx) { mutableFloatStateOf(maxOffsetPx / 2f) }

                    Box(
                        modifier = Modifier
                            .biyuyoGlassSource(trackBackdrop)
                            .background(BiyuyoTheme.colors.primary, BiyuyoTheme.shapes.pill)
                            .height(6.dp)
                            .fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(thumbOffsetPx.roundToInt(), 0) }
                            .draggable(
                                orientation = Orientation.Horizontal,
                                state = rememberDraggableState { delta ->
                                    thumbOffsetPx = (thumbOffsetPx + delta).coerceIn(0f, maxOffsetPx)
                                },
                            )
                            .liquidGlass(
                                backdrop = thumbBackdrop,
                                shape = BiyuyoTheme.shapes.pill,
                                refractionHeight = 12.dp,
                                refractionAmount = 16.dp,
                                blurRadius = 0.dp,
                                chromaticAberration = true,
                            )
                            .size(56.dp, 32.dp),
                    )
                }
            }

            Section("Glass bar — press to scale (Interactive tutorial)") {
                val animationScope = rememberCoroutineScope()
                val pressSpec = spring<Float>(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.001f)

                Row(
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    val barPress = remember { Animatable(0f) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .liquidGlass(
                                backdrop = backdrop,
                                shape = BiyuyoTheme.shapes.pill,
                                surfaceFill = Color.White.copy(alpha = 0.5f),
                                layerBlock = {
                                    val maxScale = (size.width + 16.dp.toPx()) / size.width
                                    val scale = lerp(1f, maxScale, barPress.value)
                                    scaleX = scale
                                    scaleY = scale
                                },
                            )
                            .clickable(interactionSource = null, indication = null) {}
                            .pointerInput(animationScope) {
                                awaitEachGesture {
                                    awaitFirstDown()
                                    animationScope.launch { barPress.animateTo(1f, pressSpec) }
                                    waitForUpOrCancellation()
                                    animationScope.launch { barPress.animateTo(0f, pressSpec) }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "Press me",
                            style = BiyuyoTheme.typography.body.copy(color = BiyuyoTheme.colors.onSurface),
                        )
                    }

                    val buttonPress = remember { Animatable(0f) }
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .liquidGlass(
                                backdrop = backdrop,
                                shape = BiyuyoTheme.shapes.pill,
                                surfaceTint = BiyuyoTheme.colors.primary,
                                layerBlock = {
                                    val maxScale = (size.width + 16.dp.toPx()) / size.width
                                    val scale = lerp(1f, maxScale, buttonPress.value)
                                    scaleX = scale
                                    scaleY = scale
                                },
                            )
                            .clickable(interactionSource = null, indication = null) {}
                            .pointerInput(animationScope) {
                                awaitEachGesture {
                                    awaitFirstDown()
                                    animationScope.launch { buttonPress.animateTo(1f, pressSpec) }
                                    waitForUpOrCancellation()
                                    animationScope.launch { buttonPress.animateTo(0f, pressSpec) }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BiyuyoIcon(
                            icon = PhosphorIcons.Regular.Plus,
                            contentDescription = "Agregar movimiento",
                            tint = Color.White,
                            size = 22.dp,
                        )
                    }
                }
            }

            Section("AmountDisplay") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    AmountDisplay(symbol = "$", amount = "1.234,56", sign = "+")
                    AmountDisplay(symbol = "$", amount = "84,20", sign = "-")
                }
            }

            Section("AmountEntryField + NumericKeypad — type to see the caret") {
                var typed by remember { mutableStateOf("") }
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    AmountEntryField(
                        label = "¿Cuánto salió?",
                        currencyLabel = "$",
                        amountText = typed,
                        placeholder = "0.00",
                        tint = BiyuyoTheme.semanticColors.expense.fg,
                        showCaret = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AmountEntryField(
                        label = "¿Cuánto entró?",
                        currencyLabel = "Bs.",
                        amountText = "640.00",
                        placeholder = "0.00",
                        tint = BiyuyoTheme.semanticColors.income.fg,
                        showCaret = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AmountEntryField(
                        label = "¿Cuánto vas a mover?",
                        currencyLabel = "$",
                        amountText = "",
                        placeholder = "0.00",
                        tint = BiyuyoTheme.semanticColors.transfer.fg,
                        showCaret = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    NumericKeypad(
                        onKey = { key -> typed = catalogKeypadText(typed, key) },
                        backspaceContentDescription = "Borrar",
                    )
                }
            }

            Section("Entry form kit — type toggle, tinted controls, add chip") {
                var typeIndex by remember { mutableIntStateOf(1) }
                var debtOn by remember { mutableStateOf(true) }
                val semantic = BiyuyoTheme.semanticColors
                // One tint drives every control below, the way the entry form
                // lets the type being saved colour its whole screen.
                val typeTint = when (typeIndex) {
                    0 -> semantic.income.fg
                    2 -> semantic.transfer.fg
                    else -> semantic.expense.fg
                }
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    FormTopBar(
                        title = "Salió biyuyo",
                        onClose = {},
                        closeContentDescription = "Cerrar",
                        onSave = {},
                        saveEnabled = true,
                        saveContentDescription = "Guardar",
                        saveTint = typeTint,
                    )
                    SegmentedToggle(
                        options = listOf(
                            SegmentedOption("Ingreso", BiyuyoSemanticIcons.income),
                            SegmentedOption("Gasto", BiyuyoSemanticIcons.expense),
                            SegmentedOption("Transferir", BiyuyoSemanticIcons.transfer),
                        ),
                        selectedIndex = typeIndex,
                        onSelect = { typeIndex = it },
                        tint = typeTint,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // The locked state the edit form shows: same toggle, taps ignored.
                    SegmentedToggle(
                        options = listOf(
                            SegmentedOption("Ingreso", BiyuyoSemanticIcons.income),
                            SegmentedOption("Gasto", BiyuyoSemanticIcons.expense),
                            SegmentedOption("Transferir", BiyuyoSemanticIcons.transfer),
                        ),
                        selectedIndex = 1,
                        onSelect = {},
                        tint = semantic.expense.fg,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FilledButton(
                        label = "Guardar",
                        onClick = {},
                        tint = typeTint,
                        leadingIcon = PhosphorIcons.Regular.Check,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        label = "Guardar y anotar otra",
                        onClick = {},
                        tint = typeTint,
                        leadingIcon = PhosphorIcons.Regular.Plus,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BiyuyoSwitch(checked = debtOn, onCheckedChange = { debtOn = it }, checkedTint = typeTint)
                        BasicText(
                            text = "Marcar como deuda",
                            style = BiyuyoTheme.typography.body,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Chip(label = "#esencial", onClick = {})
                        Chip(label = "#mercado", onClick = {})
                        AddChip(label = "Etiqueta", tint = typeTint, onClick = {})
                    }
                }
            }

            Section("EntryRow — ingreso y gasto") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    EntryRow(
                        icon = {
                            BiyuyoIcon(
                                icon = PhosphorIcons.Regular.Briefcase,
                                contentDescription = null,
                                tint = BiyuyoTheme.semanticColors.income.fg,
                            )
                        },
                        iconContainerColor = BiyuyoTheme.semanticColors.income.bg,
                        title = "Sueldo",
                        amount = "+$ 2.400,00",
                        amountColor = BiyuyoTheme.semanticColors.income.fg,
                        subtitle = "Hoy · Transferencia",
                    )
                    EntryRow(
                        icon = {
                            BiyuyoIcon(
                                icon = PhosphorIcons.Regular.ShoppingCart,
                                contentDescription = null,
                                tint = BiyuyoTheme.semanticColors.expense.fg,
                            )
                        },
                        iconContainerColor = BiyuyoTheme.semanticColors.expense.bg,
                        title = "Supermercado",
                        amount = "-$ 84,20",
                        amountColor = BiyuyoTheme.semanticColors.expense.fg,
                        subtitle = "Hoy · Tarjeta",
                    )
                    EntryRow(
                        icon = {
                            BiyuyoIcon(
                                icon = BiyuyoSemanticIcons.transfer,
                                contentDescription = null,
                                tint = BiyuyoTheme.semanticColors.transfer.fg,
                            )
                        },
                        iconContainerColor = BiyuyoTheme.semanticColors.transfer.bg,
                        title = "A caja de ahorro",
                        amount = "$ 500,00",
                        amountColor = BiyuyoTheme.semanticColors.transfer.fg,
                        subtitle = "Ayer · Transferencia",
                    )
                }
            }

            Section("AccountCard") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    AccountCard(
                        icon = {
                            BiyuyoIcon(
                                icon = PhosphorIcons.Regular.CreditCard,
                                contentDescription = null,
                                tint = BiyuyoTheme.colors.onSurfaceVariant,
                            )
                        },
                        label = "Cuenta corriente",
                        balance = "$ 12.480,00",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AccountCard(
                        icon = {
                            BiyuyoIcon(
                                icon = PhosphorIcons.Regular.Bank,
                                contentDescription = null,
                                tint = BiyuyoTheme.colors.onSurfaceVariant,
                            )
                        },
                        label = "Caja de ahorro",
                        balance = "$ 48.900,00",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AccountCard(
                        icon = {
                            BiyuyoIcon(
                                icon = PhosphorIcons.Regular.Wallet,
                                contentDescription = null,
                                tint = BiyuyoTheme.colors.onSurfaceVariant,
                            )
                        },
                        label = "Efectivo",
                        balance = "$ 3.150,00",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

    }
}

/**
 * Replicates the design system's mesh geometry (same centers, radii and
 * alphas) but with a candidate palette's colors, so palettes can be compared
 * without touching `:core:designsystem`. The shipped `biyuyoMeshBackground()`
 * hardcodes its own trio by design — the mesh is theme-invariant there.
 */
private fun Modifier.paletteMesh(colors: List<Color>, intensity: Float = 1f): Modifier = drawBehind {
    val stops = listOf(
        Triple(colors[0].copy(alpha = 0.24f * intensity), Offset(0.12f, 0.06f), 0.42f),
        Triple(colors[1].copy(alpha = 0.20f * intensity), Offset(0.92f, 0.10f), 0.42f),
        Triple(colors[2].copy(alpha = 0.12f * intensity), Offset(0.55f, 0.88f), 0.48f),
    )
    stops.forEach { (color, position, radiusFraction) ->
        val center = Offset(position.x * size.width, position.y * size.height)
        val corners = listOf(
            Offset(0f, 0f),
            Offset(size.width, 0f),
            Offset(0f, size.height),
            Offset(size.width, size.height),
        )
        val farthest = corners.maxOf { corner ->
            val dx = corner.x - center.x
            val dy = corner.y - center.y
            sqrt(dx * dx + dy * dy)
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(color, color.copy(alpha = 0f)),
                center = center,
                radius = (radiusFraction * farthest).coerceAtLeast(1f),
            ),
        )
    }
}

@Composable
private fun Header(
    glassOn: Boolean,
    onToggleGlass: (Boolean) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    paletteIndex: Int,
    onSelectPalette: (Int) -> Unit,
    backgroundStyle: BackgroundStyle,
    onSelectBackground: (BackgroundStyle) -> Unit,
) {
    val spacing = BiyuyoTheme.spacing
    // The header is ALL controls — palette chips, background chips, and the two
    // switches — so it is pinned to the solid tier as a subtree rather than by
    // repeating `style =` on each one.
    //
    // This must be explicit. Every component used to default to
    // `SolidSurfaceStyle`, so the header was solid for free; now the kit follows
    // the ambient tier, which for this screen is the very glass these controls
    // turn on. Left alone, the Solid⇄Glass switch becomes glass itself — and if
    // glass ever renders it unreadable there is no way left to switch back.
    CompositionLocalProvider(LocalSurfaceStyle provides SolidSurfaceStyle) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            BasicText(
                text = "Biyuyo — component catalog",
                style = BiyuyoTheme.typography.title.copy(color = BiyuyoTheme.colors.onSurface),
            )
            BasicText(
                text = glassTierDiagnostics(),
                style = BiyuyoTheme.typography.label.copy(color = BiyuyoTheme.colors.onSurfaceVariant),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                catalogPalettes.forEachIndexed { index, candidate ->
                    Chip(
                        label = candidate.name,
                        selected = index == paletteIndex,
                        onClick = { onSelectPalette(index) },
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                BackgroundStyle.entries.forEach { option ->
                    Chip(
                        label = option.label,
                        selected = option == backgroundStyle,
                        onClick = { onSelectBackground(option) },
                    )
                }
            }
            SegmentedToggle(
                options = listOf("Solid", "Glass"),
                selectedIndex = if (glassOn) 1 else 0,
                onSelect = { onToggleGlass(it == 1) },
                modifier = Modifier.fillMaxWidth(),
            )
            SegmentedToggle(
                options = listOf("Claro", "Oscuro"),
                selectedIndex = if (darkTheme) 1 else 0,
                onSelect = { onToggleTheme(it == 1) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Just enough key handling to make the catalog keypad visibly drive its field.
 * The real entry rules (decimal precision per currency, digit caps) belong to
 * the entry form's own input logic, not to a gallery.
 */
private fun catalogKeypadText(current: String, key: KeypadKey): String = when (key) {
    is KeypadKey.Digit -> current + key.value
    KeypadKey.Decimal -> if ('.' in current) current else if (current.isEmpty()) "0." else "$current."
    KeypadKey.Backspace -> current.dropLast(1)
}

@Composable
private fun Section(label: String, content: @Composable () -> Unit) {
    val spacing = BiyuyoTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        BasicText(
            text = label,
            style = BiyuyoTheme.typography.label.copy(color = BiyuyoTheme.colors.onSurfaceVariant),
        )
        content()
    }
}
