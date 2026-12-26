# Dot Flow and pixel controls

> The perimeter button design was rejected after device review. See [Monochrome button hierarchy](monochrome-button-hierarchy.md) for the replacement; the chip and selector decisions remain valid.

## Scope

Preserve the existing rounded control shape. Large primary and secondary buttons use spaced red and neutral dots along the perimeter, with a taller tap target. On a real press, the existing dots travel along the capsule and interleaved dots appear between them; release or cancellation reverses the same interpolation. A disabled button cannot click or animate. Color and sizing follow the theme and motion tokens.

Small selectable chips use three square indicators; the selected option has a subtle neutral capsule. Toolbar actions are not all toggles: they retain icon, label and onClick, and the three red pixels indicate configured data. Removing a tag remains an action.

Account and category pickers use one translucent surface, flat rows with full labels and currency metadata, a selected-row tint and a pixel indicator. Retain search, bounded vertical scroll, and all validation and selection callbacks. Apply the pattern in Quick Entry and forms selecting long account names. Keep the widget's palette-specific layout and generic action chips outside this first migration.

No data model, calculation, persistence, transaction flow, or backend changes. The startup, OCR and global feedback motion changes are a separate work unit.

## Verification

- [x] Pure path-density and palette tests: 7 passing JVM tests using Kotlin 2.3.10 and real Compose graphics dependencies.
- [ ] Android Compose button, pixel controls and Quick Entry selector tests. The Gradle wrapper could not download its distribution in the current workspace. Accessors, shared controls and QuickEntrySelectors compiled against Compose 1.11.1 desktop APIs with a compile-only font-family substitute; this is not an Android build.
- [ ] Review dark/light goldens and validate long text, touch cancellation, disabled state, rapid presses, filters and long account lists on a device.
