---
name: nomoney-component-reuse
description: "Trigger: Building or restyling a screen or adding Compose controls. Reuse core/ui, Dot Flow buttons and Pixel selectors."
license: Apache-2.0
metadata:
  author: my-finances
  version: "2.0"
  scope: [root]
  auto_invoke:
    - "Building or restyling a screen"
    - "Writing a Compose composable"
    - "Adding a component to core/ui"
    - "Choosing whether to apply a glass surface"
---

## Activation Contract

Use when building or reviewing a screen, shared component, selector or surface.

## Hard Rules

- Read the closest implemented screen, then its imports and actual public component signatures. DesignSync is optional.
- Keep core/ui independent of feature, shared domain and core/ui-glass modules. Resolve surfaces from the ambient style. Only the app selects the implementation.
- Follow Nothing OS: keep flat rows in one surface. Do not stack opaque pills, duplicate drawing logic or substitute Material3.
- Preserve labels, roles, enabled state, profile filtering, search, bounded scrolling, callbacks and currency information.

## Decision Gates

| Intent | Reuse |
| --- | --- |
| Button | NoMoneyButton variants with built-in Dot Flow; do not call internal drawing helpers |
| Inline action | CompactActionButton for Dot Flow in a narrow action row; keep icon, tint and enabled state |
| Currency tab or pill | PixelCurrencyChoice with a single selection and three dots below the code. Do not redraw local currency tabs. |
| Account or category choice | PixelSelectionList and PixelSelectionRow; single selection uses radio semantics, multiple uses checkbox semantics. Only the dots turn red; no gray selected fill. |
| Choice vs action | PixelChoiceChip vs PixelActionChip; configured is not selected |
| No exact match | Compose existing primitives before extending the kit; keep business state in the feature |

## Execution Steps

1. Compare the current caller with QuickEntrySelectors and the closest existing form.
2. Check the surface role and reuse its padding. Glass is not the default for new controls.
3. Verify long labels, large lists, selected and disabled states, accessible semantics and one callback per action.

## Output Contract

Name the reference screen, components reused, any API extension and verification limits.

## References

- [UI kit](../../core/ui/src/commonMain/kotlin/com/nomoney/ui)
- [Selectors](../../feature/quickentry/src/commonMain/kotlin/com/nomoney/feature/quickentry/QuickEntrySelectors.kt)
- [Source hierarchy](../../AGENTS.md#design-reference)
