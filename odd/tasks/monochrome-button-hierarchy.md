# NoMoney — hierarchy of text buttons (Monocromo 02)

Decision after device review: **remove the Dot Flow perimeter**. Keep the capsule, existing typography, approved pixel chips and currency/account/category selectors. The primary pill is light gray in dark theme, charcoal in light theme, with exactly two small red dots. No outline, grid, or multiplying perimeter dots.

## Integrate on the local shared-UI consolidation, not into old screens

The original PR #133 changed both kit and screens. Daniel has since unified buttons independently in local branch `refactor/nomoney-shared-ui` (observed HEAD `56b622a`, with additional uncommitted UI changes). **This revision intentionally removes the old screen hunks from the PR's final diff.** It preserves the existing local calls, including `CompactActionButton` (introduced in `bdad73d`) and the locally added `TonalButton(leadingIcon = ...)`. No local code is published, overwritten, or merged. The PR remains based on remote #130 because the local branch has not been published. Do not cherry-pick the historical screen migration or follow its reversal commit individually. Integrate the final **core/ui/button** implementation (and tests) into the current unified local code, reconciling only the shared component; preserve all screen callbacks and new PixelCurrencyChoice usage.

## Rules

| Intent | Existing API / new explicit emphasis | Paint and visual size |
|---|---|---|
| Primary of a decision group | FilledButton | inverse theme surface, contrasting label, two 5dp red dots; 48dp |
| Final form step and onboarding | PrimaryCtaButton | same paint, 52dp |
| Header create/add | HeaderCreatePill | same paint, 40dp visual and 48dp touch |
| Ordinary inline action | CompactActionButton (default Secondary) | gray neutral capsule, no dots, 40dp visual; optional semantic icon/label tint only if contrast stays readable |
| Primary inline action | CompactActionButton(role = CompactActionRole.Primary) | same monochrome signal as primary, compact |
| Irreversible inline action, if a filled action is truly needed | CompactActionButton(role = CompactActionRole.Destructive) | solid Signal Red, pale label, no dots; prefer a confirmation dialog for deletion |
| Alternative action | TonalButton; OutlinedButton remains a compatibility alias | gray neutral capsule, no dots or border; optional leading icon; default 48dp |
| Confirm destruction | DestructiveButton | solid Signal Red, pale label, no dots |
| Tertiary / inline danger entry point | TextButton | no fill, optional semantic red ink with clear label |
| Disabled | every role | neutral surface/ink, no signal or press; preserve layout and callback gating |

**Sizes and motion:** Compact 40dp visible, Standard 48dp, Prominent 52dp; all reserve at least 48dp touch unless constrained by caller. Reserve content space to avoid overlap with the LEDs. Content may grow with font scale. Click does not wait for animation, which contracts 1.8% and changes fill tone by 8%, reverses on cancellation/release; dots remain fixed. No custom per-screen drawing. Financial amount/status colors (income, expense, transfer) are not button fill semantics. Keep red for destructive confirmation and semantic warning ink, not every expense or utility. Legacy style/tint parameters remain source-compatible; ordinary action surfaces are role-driven for consistent contrast. Compact semantic ink is contrast-checked in both states; unsafe tint falls back to neutral.

## Actual local caller audit (read-only, December 26)

Use these mappings in the local consolidation; **this PR no longer edits these feature files**. In every case preserve current labels, enabled predicates, loading/error states, callbacks, and data behavior.

| Current role / call | Decision |
|---|---|
| AccountsScreen and AccountDetailScreen: Transferir, Ajustar, Ordenar, Ajustar saldo | CompactActionButton default secondary; final transfer/reconcile save = prominent primary. |
| GoalsScreen: + Aportar | CompactActionButton(role = Primary) only when it is the primary contextual action. |
| GoalsScreen: Archivar, EDITAR / VER HISTORIAL | CompactActionButton secondary; reversible archive uses caution confirmation, not destructive fill. |
| RecurringScreen: Pausar / Reanudar | CompactActionButton secondary; Cancelar recurring template may retain semantic red ink via tint (does not automatically make the whole control red); if actually destroying data, confirm with DestructiveButton. |
| DebtPositionScreen: Registrar entrega | CompactActionButton(role = Primary) if primary of the group; creation, register payment/collection and commit forms use the normal primary API. |
| QuickEntryScreen: + AGREGAR, PARTES IGUALES | CompactActionButton secondary; final save/confirm = primary. Tall icon-only keypad check is a distinct control; use `primaryActionFill(colors)` inverse fill regardless of expense/income/transfer, gray while saving. |
| ConverterScreen: COPIAR / COMPARTIR | Both compact secondary, icons retained; ANOTAR ESTE MONTO and save profile are primary. |
| ShoppingListScreen: Precio | CompactActionButton secondary; save item/complete list primary; delete actual list red confirmation. |
| SettingsScreen: MINT/REC/PRINT/CLIP/VAULT/JAM/TERMINAL/HOLD/METER/TROPHY/ALARM | All 11 CompactActionButton calls neutral; no importance difference between previews. PIN/preset save primary. |
| LocalIntelligenceSettings: probe, disable, cancel, import local model | Secondary; model activation/download primary within each card; license/details tertiary, remove re-downloadable weights danger text. |
| PendingDraftsScreen/StatementImportPanel | Annotate/confirm and add drafts primary; inline discard red ink; choose file and cancel neutral. |
| Budgets/Goals/Recurring and edit forms | Prominent final save; neutral auxiliary actions; header create compact primary. |
| Backup / passphrase | Export (especially encrypted) primary, other export alternatives secondary where paired; restore/decrypt-and-restore which replaces ledger red. Preserve all original warnings/validation. |
| FilledIconButton / IconActionButton / dock, UI navigation | Icon-only action tiles use neutral fill by default with explicit caller tint available; no change to dock, status dots, switches, tabs, currency choices, action chips, PixelSelectionList or widgets. |

## Applying the patch on the laptop

The shared files are `NoMoneyButton.kt` and `MonochromeButtonPaint.kt` in `core/ui/src/commonMain/kotlin/com/nomoney/ui/button/`. The existing local `CompactActionButton(label, onClick, modifier, icon, enabled, tint)` call shape is maintained; `role` is appended with a default. The local new `TonalButton` positional signature with leadingIcon before modifier is retained. Unify the legacy Dot Flow helpers with the new painter when incorporating the patch, after checking no other live call sites reference them. Do not replace the user's local AGENTS.md or skills with the remote versions. Instead revise their Dot Flow references to say “monochrome action hierarchy + CompactActionButton.” Preserve the currency selectors and the agent's other refactors.

## Verification

- [x] Eight JVM tests passed: roles, compact API routing, semantic tint contrast, disabled state, light/dark, and pressed contrast.
- [x] Shared Compose button and icon compile against real Compose Desktop 1.11.1 APIs with a compile-only font resource shim, not an Android build.

- [ ] Full Android build, host behavior tests and screenshot refresh; not verified in cloud workspace because Gradle 9.6.1 download is blocked.
- [ ] Device: dark/light, normal/pressed/disabled, large font/narrow pairs, 11 Glyph preview buttons, compact transfer/copy/share and destructive confirmations. Review new goldens rather than accepting old Dot Flow screenshots.
- Verify that applying the final shared-component patch to the local branch does not revert any caller, currency, selector, Glyph, navigation, or data behavior.

Conceptual preview previously shared in chat, not compiled device rendering. No change to ledger schema, model runtime or data handling.
