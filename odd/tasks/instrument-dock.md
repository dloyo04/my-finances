# Instrument panel dock

## Approved visual

Keep the four original outline navigation icons. Red is reserved for the current destination; the larger central registration button is a neutral circular dot matrix with a dotted plus, not a fifth destination. The smoky capsule has two muted rails of discrete points, without a continuous perimeter border. One red point above and below the selected route moves as a pair. No moving circle, touch cursor, bouncing icon, or additional gesture decoration.

## Interaction

- A tap selects a destination immediately; tapping the existing tab retains the previous callback. The independent center button opens registration.
- After real horizontal touch slop, scrub continuously by finger position, using measured destination centers (including RTL). The two red points move continuously, even across the central button. No navigation while dragging.
- Release snaps to the nearest real destination; registration is never a candidate. Vertical or multitouch, cancellation, competing gestures and external route changes do not navigate. Ordinary taps and accessibility actions remain supported.
- Route transitions animate icon color and the two points with the existing 260 ms standard token; navigation itself is not delayed.
- Preserve tap-target sizing, tab selection semantics, the separate center action and existing shell routing. No ledger mutation, microphone, or data handling changes.

## Evidence

- [x] Five JVM geometry and touch-slop tests passed in isolation with Kotlin 2.3.10.
- [x] Shared dock and real design-system/Compose 1.11.1 desktop APIs compiled (compile-only font-family substitute). This is not an Android build.
- [ ] Android host regression tests for taps, drag release, cancellation, center and RTL. Full Gradle build and Nothing Phone QA not verified in this environment (distribution download previously unavailable).
- [ ] Visual check on narrow/wide screens, light/dark, animations disabled, rapid tab changes and system gesture interruption.
- Design reference: animated preview shown in conversation, not an Android recording.
