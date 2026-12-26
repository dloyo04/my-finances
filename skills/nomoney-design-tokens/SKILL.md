---
name: nomoney-design-tokens
description: "Trigger: Writing or reviewing Compose UI, choosing NoMoneyTheme tokens, typography, spacing, colors or surfaces."
license: Apache-2.0
metadata:
  author: my-finances
  version: "2.0"
  scope: [root]
  auto_invoke:
    - "Writing a Compose composable"
    - "Choosing a color, spacing, radius, or text style"
    - "Reviewing UI code for hardcoded values"
    - "Adding a component to core/ui"
---

## Activation Contract

Read before writing or reviewing Compose UI, including new shared controls.

## Hard Rules

- Read NoMoneyTheme and the nearest shipped screen. The Kotlin implementation is authoritative; external designs are optional.
- Use colors, semanticColors, categoryPalette and navigationAccents by role. Income, expense and transfer are not success, failure and warning. Pair color with text, sign or icon.
- Use typography, spacing, shapes, radii, surfaceStyle and motion. No Material3, literal colors or duplicate dp/sp values.
- A missing non-color calibration may be a private named constant with KDoc explaining why. Promote it on second use.

## Decision Gates

| Need | Use |
| --- | --- |
| Screen edge / row gap / icon gap | spacing.lg / sm–md / xs |
| Control padding | Existing component defaults |
| New visual role | Extend the shared tokens in both themes, not a screen palette |

## Execution Steps

1. Check core/designsystem and core/ui for the role, including icon sizes, borders and opacity.
2. Preserve privacy masking, text scaling and legibility on actual painted backgrounds.
3. Check light and dark contrast (4.5:1 for normal text, 3:1 for large text and meaningful UI graphics). Review changed screenshots visually.

## Output Contract

Report tokens reused, any new calibration with rationale and checks actually run.

## References

- [Theme](../../core/designsystem/src/commonMain/kotlin/com/nomoney/designsystem/NoMoneyTheme.kt)
- [Design rules](../../AGENTS.md#design-tokens)
