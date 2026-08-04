---
name: biyuyo-design-tokens
description: "Trigger: writing or reviewing any Compose UI in this repo — every color, size, radius, spacing and text style must come from BiyuyoTheme tokens. Never hardcode a Color, dp, or sp, and never import material3."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  # `[root]` only, deliberately. Adding `androidApp` here makes the sync script
  # REGENERATE androidApp/AGENTS.md's auto-invoke table from scope matches
  # alone — and the three skills listed there today (architecture, coroutines,
  # money) all declare `scope: [root]`, so that table is hand-written and would
  # be replaced by this skill's four rows. The root table is the canonical index
  # and already reaches every module.
  scope: [root]
  auto_invoke:
    - "Writing a Compose composable"
    - "Choosing a color, spacing, radius, or text style"
    - "Reviewing UI code for hardcoded values"
    - "Adding a component to core/ui"
---

# Biyuyo Design Tokens

Every visual value comes from `BiyuyoTheme`, or carries a KDoc saying why it
cannot. A `material3` import is always a defect.

> **The enforced copy of the rule lives in `AGENTS.md` § Design Tokens, not
> here.** The commit guardian loads only `AGENTS.md` (`RULES_FILE`, read with a
> plain `cat` — no includes, no globs), so it never sees this file. If the two
> ever disagree, `AGENTS.md` wins and this file is the bug. This skill's job is
> the token API below, which is far too long to live in a rules file.

The rule in one line: **use the token if it exists; if none exists, a private
named constant with a KDoc is fine; the moment a second call site wants the same
value, promote it.** Color has no exception — a literal outside the palette
cannot be theme-correct in both modes.

> **This is not a Tailwind/shadcn token set.** There is no `primary-foreground`,
> no `-subdued`, no `-highlight`, no `bg-*` class. Those names come from web
> token systems and **do not exist here**. The real API is below.

## The four token groups

```kotlin
BiyuyoTheme.colors          // BiyuyoColors      — surfaces, text, brand
BiyuyoTheme.semanticColors  // BiyuyoSemanticColors — money meaning
BiyuyoTheme.spacing         // xs sm md lg xl xxl
BiyuyoTheme.radii           // input pill dock accountCard card button segment iconTile
BiyuyoTheme.shapes          // same names, as continuous-curvature Shapes
BiyuyoTheme.typography      // display headline title body label caption
BiyuyoTheme.surfaceStyle    // the ambient glass/solid tier
BiyuyoTheme.motion          // quick standard enter exit press — see `biyuyo-motion`
```

## 1. Colors — `BiyuyoTheme.colors`

Three surface depths, each with its own text color. **Pair them by index** —
`onSurfaceVariant` belongs on `surfaceVariant`, not on `surface`.

| surface | its text | use for |
| --- | --- | --- |
| `background` | `onSurface` | the page behind everything |
| `surface` | `onSurface` | cards, panels |
| `surfaceVariant` | `onSurfaceVariant` | inset tracks, tonal fills, muted rows |
| `surface3` | `onSurface3` | the quietest step; tertiary text |

Plus: `outline` (hairline dividers/borders), `outlineSoft` (the fainter one),
and `primary` (the brand — buttons, selected states, focus).

**`primary` is the only brand color.** There is no `secondary`. A second accent
is not available as a token; if a design needs one, that is a design-system
change, not a local `Color(0xFF…)`.

## 2. Money meaning — `BiyuyoTheme.semanticColors`

Five roles, each a `SemanticColors(fg, bg?)` pair:

`income` · `expense` · `transfer` · `adjustment` · `destructive`

```kotlin
val income = BiyuyoTheme.semanticColors.income
Text(color = income.fg)                 // the amount / the label
Box(Modifier.background(income.bg!!))   // its tinted container (nullable!)
```

`bg` is **nullable** — `destructive` has none, because a destructive action is
text or an icon, never a tinted pill. Never `!!` without checking.

### Money colors are NOT status colors
`income` is not "success" and `expense` is not "error". In a finance app a
spend is a normal event; painting it like a failure is wrong. Never map these
roles onto a generic success/warning/danger scale.

### Never color alone
The design rule, verbatim: *"Nunca solo color — siempre + signo, icono y
etiqueta."* Any element carrying a money role needs at least two channels —
color **plus** a sign, an icon, or a word.

The icon half is a token too:

```kotlin
BiyuyoSemanticIcons.income      // ArrowDown  — into the account
BiyuyoSemanticIcons.expense     // ArrowUp    — away from it
BiyuyoSemanticIcons.transfer    // ArrowsLeftRight
BiyuyoSemanticIcons.adjustment  // Sliders
BiyuyoSemanticIcons.destructive // Trash
```

Render with `BiyuyoIcon(icon, contentDescription, tint)`. Any other Phosphor
glyph is fine for non-semantic use: `PhosphorIcons.Regular.Wallet`.

## 3. Text — `BiyuyoTheme.typography`

`display` (JetBrains Mono, tabular figures — **amounts only**) ·
`headline` · `title` · `body` · `label` · `caption`.

`caption` is the 11sp annotation style: text that labels something which already
carries the meaning — a badge on a row, a provider under a balance, a word under
a dock glyph. At `label`'s 13sp all of those competed with what they annotated.

Every style already carries `colors.onSurface`. Override with `.copy(color = …)`
when the role differs; never build a `TextStyle()` from scratch.

> **Trap:** `BasicText` comes from `compose.foundation` and has **no
> `LocalContentColor`**. A `TextStyle` with an unspecified color renders literal
> **black** — right by accident in light, invisible in dark. Always go through a
> `BiyuyoTheme.typography` style.

Amounts use `display` because tabular figures keep a column of numbers aligned.
Never use it for prose.

## 4. Surfaces — `SurfaceStyle`

Never draw a panel with `Modifier.background(...)` + a shape. Route it through
the injected style so glass/solid stays a one-line theme switch:

```kotlin
Modifier.then(style.surfaceModifier(shape, SurfaceRole.Card, tint = null))
```

Roles: `Card` · `Dock` · `Modal` · `Selection` (the heavier wash for a
selected chip / active segment).

**Do not pass `style` at call sites.** Every component defaults to the ambient
`LocalSurfaceStyle.current`, so `Chip(label, onClick = {})` already follows the
screen's tier. Passing `style = BiyuyoTheme.surfaceStyle` is redundant; pass
`SolidSurfaceStyle` only to deliberately opt one component OUT of glass.

## 5. Spacing — `BiyuyoTheme.spacing`

The scale exists (`xs 4 · sm 8 · md 12 · lg 16 · xl 24 · xxl 32`); what was
missing is which one goes where. Pick by role, not by feel:

| Role | Token | Exemplar |
| --- | --- | --- |
| Screen edge padding | `lg` | Dashboard's root content padding (measured from the reference: `16px`) |
| Item-to-item gap in a list/column | `sm`–`md` | `Arrangement.spacedBy` between rows |
| Icon/glyph-to-label gap | `xs` | `AmountDisplay`'s currency-to-figure gap |

A component's own internal padding is part of ITS contract, not the
caller's guess — never repeated as a raw value at every call site.

**A surface's internal padding is not guaranteed to land on a spacing step.**
Measure it from the reference screen (Golden Rule 12); if it does not match
`sm`–`xxl`, it is a calibrated private constant with a KDoc, same as
`BiyuyoRadii.card` (26, not the token sheet's ambiguous 20–26 range —
"the screen wins" applies to spacing exactly as it does to radius). Confirmed
case: Dashboard's hero balance card — the same card `radii.card` was measured
from — pads at `20px`, which is neither `lg` (16) nor `xl` (24). Do not round
it to the nearest step; name it (`heroCardPadding = 20.dp`) when that
component gets built. Rounding to the nearest existing token is fine for
generic gaps that were never deliberately measured; it is wrong for a
surface whose reference value is on record.

## 6. Motion — `BiyuyoTheme.motion`

Durations, easings and the press spring. Full usage rules (when to animate,
which duration, direction-correct easing) live in `biyuyo-motion` — this is
only the token index.

## 7. Contrast is a requirement, not a review note

Any new color pairing must clear **WCAG AA 4.5:1** — measured, not eyeballed.

For a label on a colored fill, use `onColorFor(fill)`: it picks white or
near-black from the fill's own luminance (crossover 0.179). A hardcoded
`Color.White` label breaks in any theme whose fill is light.

Two traps that already cost real bugs here:

- **Translucent surfaces are theme-directional.** Whatever an alpha wash does
  not cover is filled in by the backdrop, so the same alpha *lightens* a tint
  over a pale backdrop and *darkens* it over a dark one. Validate a composited
  result against **both** themes; a raw hex tells you nothing.
- **Additive blend modes invert with backdrop luminance.** `BlendMode.Plus`
  white is near-invisible on white and maximal on black. Check the blend mode
  before blaming the color.

## Forbidden

| Don't | Do |
| --- | --- |
| `Color(0xFF4C7B71)` | `BiyuyoTheme.colors.primary` |
| `Color.White` on a fill | `onColorFor(fill)` |
| `16.dp` | `BiyuyoTheme.spacing.lg` |
| `RoundedCornerShape(16.dp)` | `BiyuyoTheme.shapes.button` (continuous curvature, not a circular arc) |
| `TextStyle(fontSize = 15.sp)` | `BiyuyoTheme.typography.body` |
| `Modifier.background(c, shape)` for a panel | `style.surfaceModifier(shape, role)` |
| `import androidx.compose.material3.*` | `compose.foundation` + these tokens |
| `Modifier.shadow()` for dark-mode elevation | step up `surface` → `surfaceVariant` → `surface3` |
| An instant snap on a user-triggered state change | `animateFloatAsState`/`AnimatedVisibility` + `BiyuyoTheme.motion` (see `biyuyo-motion`) |

The last row is not style preference: a drop shadow cannot separate a surface
from a near-black background (measured — pure black at alpha 0.5 over `#0B0909`
stays below the perceptible floor). Dark themes signal elevation with surface
lightness.

## Where tokens live

`core/designsystem/src/commonMain/kotlin/com/myfinances/designsystem/`
— `color/` · `dimension/` · `typography/` · `icon/` · `surface/`

`core/ui` **must never depend on `core/ui-glass`.** Components stay dumb; the
tier is injected through `SurfaceStyle`.
