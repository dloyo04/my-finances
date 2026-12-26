---
name: nomoney-motion
description: "Trigger: Animating Compose interactions, Matrix loading, startup, navigation or feedback with NoMoneyTheme.motion."
license: Apache-2.0
metadata:
  author: my-finances
  version: "2.0"
  scope: [root]
  auto_invoke:
    - "Writing a Compose composable"
    - "Building or restyling a screen"
    - "Adding interactive UI feedback"
    - "Choosing a duration, easing, or spring"
---

## Activation Contract

Apply when changing interactive Compose controls, loading, navigation, transitions or feedback.

## Hard Rules

- Use NoMoneyTheme.motion. Do not invent durations, springs or easing at call sites. Keep one focal animation.
- Animate visible user-triggered changes from the current value, including interruption, release and cancellation. Never delay startup to play an animation.
- Use actual loading and persistence state. Stop work when inactive; never signal success before a write succeeds. Preserve accessible explanations, sound and haptics.

## Decision Gates

| State | Pattern |
| --- | --- |
| Button press | Reuse Dot Flow through the button API. For custom press scaling use motion.press |
| Toggle or navigation | motion.quick or motion.standard with motion.enter on entry and motion.exit on exit |
| Loading | MatrixLoading or MatrixPulse; MatrixScanner for scanning, MatrixProgress for measured progress, MatrixOrbit for indeterminate activity |
| Initial content | rememberMatrixArrival; do not replay on every recomposition |
| Confirmation or error | App-level NoMoneyFeedbackBanner, not a new overlay per screen |

## Execution Steps

1. Read NoMoneyMotion and a matching interaction in the current app.
2. Tie transitions to state and cancel stale effects. Avoid animating unrelated background refreshes.
3. Check rapid toggles, press cancellation, disabled input, loading completion and failure with appropriate behavior tests.

## Output Contract

Report the shared component, motion tokens, state transitions and tests or remaining device checks.

## References

- [Motion tokens](../../core/designsystem/src/commonMain/kotlin/com/nomoney/designsystem/motion/NoMoneyMotion.kt)
- [Matrix components](../../core/ui/src/commonMain/kotlin/com/nomoney/ui/loading)
- [Feedback](../../androidApp/src/main/kotlin/com/nomoney/android/feedback/NoMoneyFeedbackBanner.kt)
