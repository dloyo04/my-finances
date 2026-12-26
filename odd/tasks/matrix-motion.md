# Matrix motion

## Scope

Use the existing NoMoney palette, dot typography and motion tokens. No intentional wait, fake progress or looping decoration on ready screens.

| Surface | Motion | Trigger |
| --- | --- | --- |
| Startup | Coin logo + NO MONEY reveal together, followed by matrix pulse below | Real startup loading; removed as soon as ready |
| Dashboard / transactions | Matrix pulse, one-time matrix arrival | Initial data load, not ordinary updates |
| Navigation | Short fade and vertical movement | Route changes; reverse on back |
| PDF / capture imports | Matrix scanner | Reading a document locally |
| CSV / draft preparation | Matrix pulse | Actual operation |
| Model download | Matrix progress | Actual transfer percentage and verification |
| Local model probe / category suggestions | Matrix pulse | Inference in progress |
| Backup / restore | Matrix pulse | Existing busy state |
| Exchange rates | Matrix orbit | Rate synchronization |
| Quick entry | Matrix pulse | Saving transaction |
| Global feedback | Animated check or X, no visible message | Existing result publisher; retain text for accessibility, sound and haptics |

Only actual operations drive loading and result animations. Goals and recurring operations publish success only after successful persistence; invalid or missing data continues to produce an error. Existing inline validation remains. No changes to ledger schema, calculation or import storage. Dock exploration and the pending-review page redesign are not in this change.

## Verification

- [x] Eight pure JVM matrix pulse/scan tests and one feedback pixel-path test passed (Kotlin 2.3.10).
- [x] Shared design system, matrix loading/arrival/progress/scanner, startup logo/reveal and feedback composables compiled against real Compose 1.11.1 desktop APIs, with compile-only font and feedback message type substitutes.
- [ ] Full Android build, state-driven Compose feedback and view-model regression tests, and actual Android rendering. Gradle distribution download failed due to network restriction in the current environment.
- [ ] Device QA: cold/warm launch without artificial delay, system reduced motion, slow/fast load, cancel/failed import, progress and verification, repeated feedback, long-running model inference, navigation performance, light/dark theme.

This work is stacked on Dot Flow and pixel controls (PR #130). Integrate the controls first. The preview is a design reference, not a recording of the compiled Android application.
