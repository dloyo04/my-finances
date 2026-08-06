---
name: biyuyo-component-reuse
description: "Trigger: Building or restyling a screen, writing a Compose composable, adding a component to core/ui, deciding whether an element gets a glass surface. Reuse core/ui and core/ui-glass components before hand-rolling new UI."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Building or restyling a screen"
    - "Writing a Compose composable"
    - "Adding a component to core/ui"
    - "Choosing whether to apply a glass surface"
---

## Activation Contract

Load this skill when:
- Starting or restyling any screen, after the Design Reference step in AGENTS.md.
- Writing a Compose composable that renders a button, toggle, card, chip, badge, field, row, or progress element.
- Deciding whether an element should sit on a glass surface.

## Hard Rules

- Before writing new Compose UI, glob `core/ui/src/commonMain/kotlin/com/myfinances/ui/**` and `core/ui-glass/.../uiglass/**` for a component that already expresses the element. Reuse it.
- A hand-rolled button/toggle/card/badge/chip/field/row is allowed only when no `core/ui` component fits, and the KDoc says why. The moment a second screen wants the same shape, promote it to `core/ui` (same rule as tokens, AGENTS.md Design Tokens clause 3).
- Glass is a `SurfaceStyle`, never a literal — no `Modifier.background(Color.White.copy(alpha = ...))` to fake it. Route through `style.surfaceModifier(shape, SurfaceRole.*)`.
- Glass is the control layer floating above content, not the content layer itself. Use `SurfaceRole.Dock` / `Modal` / `Selection` for floating or functional chrome (dock, sheets, the active state); reserve `SurfaceRole.Card` for a panel that summarizes content, never a dense scrolling list or a body-text block.
- Never nest one glass surface inside another (e.g. a `Card` glass tile inside a `Modal` glass sheet). Flatten the inner one to a solid token fill.
- A shape passed to `surfaceModifier` must come from `BiyuyoTheme.shapes` (continuous curvature) — a circular-arc shape breaks concentricity even before color is reviewed.
- Never pass `style` explicitly at a call site except the documented `SolidSurfaceStyle` opt-out.

## Decision Gates

| Situation | Action |
|-----------|--------|
| Screen needs a button/toggle/chip/badge/card/row/field that already exists in `core/ui` | Reuse it |
| No existing `core/ui` component fits | Build a private composable + KDoc why; flag it for promotion on second use |
| Element is nav/dock chrome, a sheet, or a selected/active state | Apply glass via the matching `SurfaceRole` |
| Element is a dense list row, body text, or an amount/metric block | Keep the ambient `surface`/`surfaceVariant` token fill — no glass |
| About to nest glass inside glass | Flatten the inner surface to a solid token fill instead |

## Execution Steps

1. Read the reference screen (AGENTS.md Design Reference / `DesignSync`) before writing anything.
2. Glob `core/ui` and `core/ui-glass` for a component or `SurfaceRole` that already covers each element on the screen.
3. Compose the screen from those components; write new Compose code only where step 2 found nothing.
4. For anything new, resolve its fill through `LocalSurfaceStyle.current` and its shape through `BiyuyoTheme.shapes` — never a hardcoded background.
5. Before committing, check the second-use rule: does another screen already need this new element? If yes, move it into `core/ui` now instead of shipping a duplicate.

## Output Contract

When building or restyling a screen: list which `core/ui` / `core/ui-glass` components were reused, and justify (with KDoc) any new composable.
When reviewing: flag any hand-rolled control that duplicates an existing `core/ui` component, or any glass usage that violates a Decision Gate.

## References

- `biyuyo-design-tokens` skill — token API, `SurfaceStyle` mechanics, forbidden list.
- `core/ui/src/commonMain/kotlin/com/myfinances/ui/` — the component kit.
- `core/ui-glass/src/commonMain/kotlin/com/myfinances/uiglass/` — `SurfaceRole`, `GlassSurfaceStyle`, the degradation ladder.
- `core/designsystem/src/commonMain/kotlin/com/myfinances/designsystem/surface/SurfaceStyle.kt` — `SurfaceRole` definition.
