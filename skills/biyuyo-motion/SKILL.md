---
name: biyuyo-motion
description: "Trigger: Writing or reviewing an interactive Compose composable, a control's state visibly changing (press, toggle, expand, step, dropdown, error), choosing a duration/easing/spring. Animate user-triggered state changes via BiyuyoTheme.motion instead of snapping."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Writing a Compose composable"
    - "Building or restyling a screen"
    - "Adding interactive UI feedback"
    - "Choosing a duration, easing, or spring"
---

## Activation Contract

Load this skill when:
- Writing or reviewing a composable whose state changes on user interaction (press, toggle, expand/collapse, step, dropdown, error).
- Deciding a duration, easing curve, or spring for any transition.

## Hard Rules

- A visible property that changes because of direct user interaction MUST animate through `BiyuyoTheme.motion`. A snap (an instant `if`/`when` swap with no `AnimationSpec`) is a defect, same class as a hardcoded color.
- Never invent a new duration, easing, or spring at a call site. Use `BiyuyoTheme.motion.{quick, standard, enter, exit, press}`. The moment a second call site needs a genuinely different value, promote it into `BiyuyoMotion` (same rule as every other token).
- Entrances use `motion.enter`, exits use `motion.exit`. The same easing on both directions of one transition is the anti-pattern this pair exists to prevent.
- Press/long-press feedback uses `motion.press` (a spring) via `animateFloatAsState`, never a `tween`. A spring is for overshoot-and-settle; a `tween` is for a scripted move with a known end.
- One focal point: two elements never animate prominently at the same instant. Stagger them or drop the less important one.
- An animation the user re-triggers mid-flight (rapid toggle, repeated press) must restart cleanly from its current value — `animateFloatAsState`/`Animatable`, never a fire-and-forget `LaunchedEffect` chain that cannot be interrupted.
- A background/automated state change nobody was looking at usually gets no animation, or a very quiet one. Motion is functional, not decorative — see `biyuyo-component-reuse` on glass motion.

## Decision Gates

| Situation | Action |
|-----------|--------|
| A control's property changes from direct user interaction | Animate it via `BiyuyoTheme.motion`; a snap is a defect |
| Content appears/disappears (dropdown, sheet, step, error) | `AnimatedVisibility`/`AnimatedContent`, `enter`/`exit` easing, `quick` or `standard` duration |
| A press/long-press affordance | `animateFloatAsState` + `motion.press` |
| Two elements would animate prominently at the same instant | Stagger them, or drop the less important one |
| A genuinely new duration/easing/spring is needed a second time | Promote it into `BiyuyoMotion` |
| No direct user action caused the change | Usually no animation — don't animate what nobody triggered |

## Execution Steps

1. For each state a composable owns (press, toggle, expand, appear, error), check whether it currently snaps. If it does, add motion.
2. Pick duration by proximity to the action: `quick` for a small flourish, `standard` for a content/step transition.
3. Pick easing by direction: `enter` for arriving content, `exit` for leaving — never the same value both ways.
4. For press/long-press, use `press` (spring), not a duration-based `tween`.
5. Before adding any new motion value, check `BiyuyoMotion` first — reuse over invent.

## Output Contract

When writing UI: list which state changes got animated and the token used for each.
When reviewing: flag any user-triggered change that snaps, and any animation using a raw or duplicate value instead of `BiyuyoTheme.motion`.

## References

- `core/designsystem/src/commonMain/kotlin/com/myfinances/designsystem/motion/BiyuyoMotion.kt` — the token source.
- `core/ui/src/commonMain/kotlin/com/myfinances/ui/button/BiyuyoButton.kt` — the press-feedback exemplar `motion.press` was seeded from.
- `biyuyo-component-reuse` skill — glass surfaces move functionally, never decoratively.
