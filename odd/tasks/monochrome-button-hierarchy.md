# NoMoney — hierarchy of text buttons (Monocromo 02)

Decision after device review: **remove the Dot Flow perimeter**. Keep the existing capsule shape, typography, approved pixel chips and flat account/category selectors. The large primary control is a light gray capsule in dark theme, with exactly two fixed Signal Red dots at the ends. In light theme the capsule inverts to charcoal and the signal is brighter for contrast. No outlined/patterned button, gradients, or particle duplication.

## Rules to carry into the local consolidation

| Role | Actual APIs in the published code | Paint and size | Use |
|---|---|---|---|
| Primary | FilledButton | inverse theme foreground pill, contrast label, two 5dp red dots; 48dp | default action of a view/card: retry, create in empty state, activate/download a model, add contribution |
| Prominent primary | PrimaryCtaButton | same paint, 52dp | final action in a form/onboarding step: save budget, goal, recurrence, account, transaction, commitment, shopping item, CSV drafts |
| Header primary | HeaderCreatePill | same paint, 40dp drawn, 48dp touch | create/add in header or annotate pending movement; avoid duplicating another primary in the same interaction |
| Secondary | TonalButton; OutlinedButton is now a compatibility alias | surfaceVariant, neutral onSurface label; no dots, no border; 48dp (40dp when Compact) | cancel/back, alternative import, date picker, test model, preview glyph, close, copy/share |
| Destructive confirmation | DestructiveButton | solid Signal Red, pale label, no dots; 48dp | actual loss (delete entity/movement, discard changes, replace ledger in restore); don't use red merely because a transaction is an expense |
| Inline/tertiary | TextButton | no fill or dots; neutral label; optional semantic destructive ink | view license/details, skip, page navigation, inline discard/delete; small destructive entry points may stay text red. Archiving without deleting data is caution, not irreversible destruction |
| Disabled | any role | theme surfaceVariant and onSurface3; no dots and no active press | retain label, dimensions and validation; disabled text action has no fill |

**Sizing and motion:** Compact 40dp visual, Standard 48dp, Prominent 52dp; all clickable targets reserve at least 48×48dp unless a caller imposes tighter constraints. Text can wrap/grow with font scale. Use width by content; full width only when appropriate for a form or a standalone action. Primary dots have 15dp inset and reserved 27dp content padding so no overlap. Normal → pressed: 1.8% scale compression + 8% fill tonal change, then return on release/cancel; no delayed click. Disabled preserves padding, no signal/scale. One primary per decision group, not one red or white CTA for every row.

## Audit of published callers and decisions

The base is remote PR #130 (`e7389b213a58bdc7036b9cdf65314a17c56a9a2f`); not Daniel's unpushed laptop code. Audit searched shared wrappers and manually painted red/gray pills; changes preserve callbacks, labels, enabled predicates and selection semantics.

| Surface / source | Decision and code |
|---|---|
| SettingsScreen | Widget preset and PIN save → prominent primary; 11 MINT/REC/PRINT/CLIP/VAULT/JAM/TERMINAL/HOLD/METER/TROPHY/ALARM previews → **neutral compact** (no hierarchy among test actions). Native tone selection remains a selection control. |
| LocalIntelligenceSettings | Activate/Download → standard primary within each model card; fictitious inference test → neutral secondary; deactivate/cancel/import file → neutral; model/license → text; remove downloaded weights → inline destructive ink (re-downloadable). |
| QuickEntryScreen | Tall icon-only confirm → inverse monochrome for expense/income/transfer, disabled gray while saving; no dots in narrow keypad key. Category create, choose date/time next, confirm, apply/remove draft debt, split confirmation → shared primary; back/date picker → neutral. Pixel action rail and filters unchanged. C/backspace/keypad remain separate. |
| AccountsScreen | NothingPrimaryCta (create/save/transfer/reconcile) uses prominent primary. DiscreetActionPill (Transferir/Ajustar/Ordenar) remains compact neutral utility row, no white fill. Account rows/favorite/selection use their existing semantics. |
| DashboardScreen, TransactionsListScreen | Profile create → prominent; existing empty state, retry, manage navigation → shared primary. QuickHomeActionPill remains neutral tile. Pagination and statuses untouched. |
| EditTransactionScreen | Save → prominent; discard confirmation → destructive red; cancel/inline links neutral. Top-bar icon controls keep their icon language. |
| PendingDraftsScreen, StatementImportPanel | Annotate → compact primary; discard → red inline text; choose PDF/CSV or cancel import → neutral or text; add drafts → prominent. No changes to import workflow, extraction or page architecture. |
| BudgetsScreen, GoalsScreen, RecurringScreen | Header create/empty-state primary; final save/create/limits/contribution → prominent; close/secondary neutral. ActionPill pause/resume stays neutral; cancelling recurrence keeps red semantic ink, not a filled destructive CTA in a row. |
| DebtPositionScreen, DebtFormScreens | Create/register payment/collection → compact or prominent; save/edit → primary; reversible archive without deleting amounts uses caution (neutral confirm); actual deletion retains destructive confirmation and inline danger label. |
| BackupScreen, BackupPassphraseSheet | Export JSON/encrypted → primary; CSV export is primary of its own card; export plain alternative → neutral; restore (replaces ledger) and decrypt-and-restore → red. Existing native metadata-warning dialog unchanged; no change to restore logic. |
| ConverterScreen | Record calculated amount and save Pago Móvil profile → primary; copy/share → equal compact neutral actions. Rate/currency selection, calculator keys and refresh icons unchanged. |
| OnboardingScreen, ShoppingListScreen, CategoriesScreen, SourcesScreen | Existing primary/tertiary wrappers inherit roles. Category/source archiving is caution; shopping deletion uses existing destructive dialog. FormTopBar and RowAction icon-only controls stay icons; state/tint is their affordance. |
| FilledIconButton, IconActionButton, NoMoneyDock | Icon-only circle now neutral by default, explicit caller tint still supported; dock and separate PR #132 unchanged. Red dots denote selected destinations, not destructive actions. |
| Chips, toggles, segmented tabs, account/category dropdown rows, status badges, currency selector, PIN/keypad, widgets/Glance | Not text CTAs; retain their own selection/checked/semantic color and dimensions; do not mechanically replace colors.primary in the repository. These are not button hierarchy migration targets. |

### Integration note

Use `core/ui/.../button/MonochromeButtonPaint.kt` and `NoMoneyButton.kt` as the reference for the unified implementation, translating the role to the local API rather than copying conflicting screen functions blindly. Existing `style`, `tint` and OutlinedButton wrappers are compatibility shims: CTA color is now role-driven and opaque irrespective of surface tier; only TextButton honors explicit semantic ink. Preserve explicit validation/callbacks on the local branch, and keep #130 selector work, #131 animations and #132 dock. Do not reintroduce DotFlow.kt or DotFlowGeometry.kt.

## Verification

- [x] Six JVM palette/role/contrast tests passed with Kotlin 2.3.10 and real Compose graphics, including enabled and pressed contrast in both themes, disabled paint, and transaction tint invariance.
- [x] Shared button compiled against Compose Desktop 1.11.1 with a compile-only font resource shim. This tests API compatibility, not Android rendering.
- [ ] Android host tests including compact touch target, disabled click, preserved callbacks and screenshot review. Wrapper Gradle 9.6.1 download blocked by network; no new APK.
- [ ] Device: dark/light, normal/pressed/disabled, long labels and large font, taps/drag cancellation, narrow paired buttons, no wrapping/clipping on Glyph grid, account and transaction forms, backup warning and destructive confirmation. Re-record changed goldens only after device/design review.

The visual comparison is a conceptual reference previously shared in chat; it is not a screenshot of a compiled Android build. No changes to ledger schema, data handling, model runtime, or navigation.
