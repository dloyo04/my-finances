# my-finances — Agent Guide

Personal finance tracker. Android-first, offline, single-user. Built with Kotlin Multiplatform + Compose Multiplatform.

---

## Architecture

**Hexagonal + Screaming Architecture.** Modules are named by domain capability, not by technical layer. Dependencies point strictly downward.

```
:shared:money          — Foundation kernel (BigDecimal Money, CurrencyCode, CurrencyDefinition). Zero deps on other :shared:* modules; depends only on bignum and kotlinx.coroutines.flow (StateFlow for BaseCurrencyConfig).
:shared:exchange       — ExchangeRateSource, ExchangeRateQuote, ExchangeRateService. Depends: :shared:money
:shared:ledger         — Account, LedgerEntry, Posting, BalanceService, ReconciliationService, tags (LedgerEntry.tags, contains-filter), balance alerts (Account.minimumBalance/alertEnabled/warningThresholdRatio, BalanceAlertService, AlertLevel), debt mode (DebtInfo, LedgerEntry.debtInfo, DebtFilter). Depends: :shared:money
:shared:categorization — Category hierarchy. Depends: :shared:ledger
:shared:sources        — IncomeSource, separate-context lenses. Depends: :shared:ledger
:shared:recurring      — RecurringTemplate, RecurringOccurrence. Depends: :shared:ledger, :shared:categorization, :shared:sources
:shared:reporting      — Dashboard, P&L, cash-flow, export, net worth. `NetWorthService` and `ProfitAndLossService` accept a `DebtFilter` (default `EXCLUDE_DEBT`) to include/exclude debt-marked ledger entries; `DashboardService` always passes an explicit `DebtFilter.ALL` so dashboard totals never silently change when an entry is tagged as debt. Depends: :shared:ledger, :shared:categorization, :shared:sources, :shared:exchange (net worth consolidates account balances into base currency; exchange quotes are supplied as pure inputs, reporting never queries exchange's persistence layer)
:shared:budgets        — Budget, AvailableToBudgetService (YNAB rollover). Depends: :shared:money, :shared:ledger (account balances), :shared:categorization, :shared:reporting (category spend via ProfitAndLossService; split entries flow through automatically)
:shared:security       — NOT IMPLEMENTED. Empty placeholder module: build script only, no source, no dependencies, not re-exported by :shared. Intended to become a PIN/biometric gate. The app has no PIN or biometric protection today — see shared/security/README.md
:shared:onboarding     — First-run wizard. `api` on :shared:money, `implementation` on :shared:ledger, :shared:categorization, :shared:sources — and it stays `implementation` because onboarding owns its own `FirstAccountType` rather than re-exporting the ledger's, translating at the single point where the two meet (a sanctioned first-run coordinator — composes the ledger/categorization/sources/money public use-cases and ports to seed categories, create the first account, persist the base currency, and optionally create a first income source; owns its own Room-backed state store, never imports back). Public use cases: `SetupUseCase` (runs the fixed-order setup sequence), `HasCompletedSetupUseCase` (first-run-complete read), `HydrateBaseCurrencyUseCase` (applies the persisted base currency to `BaseCurrencyConfig` — `SetupUseCase` persists that choice but never applies it, so hydration is the only thing that closes the gap). Wired via `OnboardingModule`/`OnboardingAndroidModule` (Koin), registered in `MyFinancesApplication`; the last two are CALLED by `androidApp`'s `StartupViewModel`, which is the first-run gate.
:shared:goals          — SavingsGoal, GoalContribution, GoalAnalyticsService. Depends: :shared:money, :shared:ledger (linked-goal balance)
:shared:backup         — Backup export/restore DTOs and pure services (full-replace, no encryption in v1). Depends: :shared:money, :shared:ledger, :shared:categorization, :shared:sources, :shared:recurring, :shared:budgets, :shared:goals (a deliberate broad exception — composing one portable bundle needs every in-scope capability's domain types; see shared/AGENTS.md for the carve-out)
:shared               — Aggregator: re-exports all modules via api(project(...)). No domain logic.
:core:designsystem     — Design tokens, BiyuyoTheme, vendored fonts, the SurfaceStyle contract, mesh gradient. NO components. The first Compose Multiplatform module in the repo (org.jetbrains.compose + the kotlin.plugin.compose compiler); takes compose.ui/foundation/runtime/components.resources and deliberately NOT compose.material3. Depends: nothing — no :shared:* of any kind. Declares iosArm64/iosSimulatorArm64 per PRD D1.
:core:ui               — The dumb component kit. Every component resolves its fill from the AMBIENT SurfaceStyle by default, so a screen declares its tier once. Depends: :core:designsystem — never :core:ui-glass, never any :shared:*.
:core:ui-glass         — The real liquid-glass SurfaceStyle and its degradation ladder. Only the app selects it. Depends: :core:designsystem + backdrop.
:feature:onboarding    — The first-run wizard: `OnboardingScreen` (dumb), `OnboardingViewModel` (state), `OnboardingRoute` (the container that resolves the ViewModel), and `onboardingFeatureModule` (its own Koin bindings). Depends: :core:designsystem, :core:ui (implementation) + :shared:onboarding, :shared:money (api — both appear in this module's public signatures, so a consumer that only got them as `implementation` would fail to resolve types it is handed). NOT :shared:ledger: onboarding owns its own `FirstAccountType` and translates at the boundary, so the ledger's vocabulary never reaches a feature. A feature module depends on its SPECIFIC capability, not on the :shared aggregator — that is what stops it reaching into another capability.
:androidApp            — Composition root: Koin startup, surface tier, and the first-run gate that decides between :feature:onboarding and the shell. Depends: :shared (aggregator only, never a specific :shared:* submodule) plus core/* and each feature it hosts. The dev component catalog still lives under the last dock tab as the palette/tier workbench.
```

The UI layer (`core/*`, `feature/*`) is specified in `docs/frontend-prd.md` — read §6 for the target module map and §8 for the decisions behind it. Slices land in roadmap order (§7); slices 0 through 4 have landed, so the remaining `feature/*` modules from that map do not exist yet.

Golden rule for the UI layer: **`core/ui` must never depend on `core/ui-glass`.** The arrow points the other way — components are dumb, style is injected through `SurfaceStyle`.

## Golden Rules

1. **No `Double`/`Float` in financial math** — all monetary values are `Money(BigDecimal, CurrencyCode)`.
2. **Domain entities have zero framework imports** — no Room, no Hilt, no Compose in `commonMain/domain/`.
3. **Room is an adapter** — `*Entity` mapping types only; never annotate domain classes.
4. **Test first** — RED → GREEN → REFACTOR; tests ship in the same commit as the code they verify.
5. **Exchange rates are frozen per transaction** — no retroactive recalculation; `convert()` throws on missing rate.
6. **Soft delete, never hard delete** — `archivedAt` for any entity referenced by history. Sanctioned exception: restoring a backup is a full replace by design (never a merge) — it may hard-delete existing rows as part of one atomic transaction that replaces the entire local data set with the backup's content. This exception applies ONLY to backup-restore writers; ordinary user-facing deletion stays soft-delete everywhere else.
7. **No cross-capability imports** — `:shared:ledger` must not import `:shared:exchange` or any sibling.
8. **One slice = one PR** — the USER merges; the orchestrator only raises.
9. **Conventional commits, no AI attribution** — `feat(ledger): ...`, no `Co-Authored-By`.
10. **Never bypass the GGA commit guardian** — bypassing the `gga` pre-commit audit (e.g. `git commit --no-verify`, disabling/removing the hook, or editing `.gga` to dodge a review) is EXPLICITLY PROHIBITED without prior authorization from the repo owner. If the guardian blocks a commit, fix the finding or ask — do not route around it.
11. **Every visual value comes from a token, or says why not** — see Design Tokens below.
12. **Read the reference screen before building or restyling one** — see Design Reference below. Skipping it once already shipped an onboarding wizard that matched none of its own design.
13. **Reuse the existing `core/ui`/`core/ui-glass` component before hand-rolling one** — a button, toggle, card or badge built from scratch when one already exists in the kit is a defect, same class as a hardcoded color. See `biyuyo-component-reuse`.

## Design Reference

The 29 reference screens live in the Claude Design project `MyFinances`
(`3cb60293-b719-486e-8960-aac4dbac21cb`), read with the `DesignSync` tool — NOT in
this repo. Before building or restyling any screen, open its reference file
(`<Screen>.dc.html`) and build from it: copy, layout, flow, and what state each
step needs — not necessarily its literal color hex values, which stay tokens
(see Design Tokens below).

**The screen wins over the token sheet when they disagree** (PRD D6).

Brand: `BiyuyoEmotes.dc.html` — Biyuyito's reactions.

This rule exists because it was skipped once: the first onboarding wizard was
built from the PRD's prose alone and shipped looking nothing like
`Onboarding.dc.html` — a six-step flow with a mascot, a currency shortlist, and
a dedicated error step collapsed into one plain form. The fix cost a full
redesign; reading the reference first costs one tool call.

## Design Tokens

Applies to every Compose file in `core/*`, `feature/*` and `androidApp`.

1. **If a token exists for the value, USE IT.** A hardcoded `Color`, `dp` or `sp` that duplicates a `BiyuyoTheme.{colors, semanticColors, spacing, radii, shapes, typography, motion}` entry is a defect, not a shortcut.
2. **A value with no token may be a private, named, file-level constant** carrying a KDoc that says why it is a calibration rather than a token. Sanctioned examples in the kit today: `iconTileSize`, `pressGrowth`, `badgeLetterSpacing`, `progressBarHeight`.
3. **The moment a SECOND call site wants the same value, promote it to a token.** Two copies of one number is a token nobody has named yet. This clause has already fired twice — the icon-tile radius and `typography.caption` were each four private constants before they became one token.
4. **Spacing is picked by role, not by feel** — screen edge padding, item gaps and icon/label gaps are different roles. See `biyuyo-design-tokens` §5 for the role table; nothing on record said which token belongs to which role before this rule existed.
5. **A surface's own internal padding is not forced onto the 6-step scale** — measure it from the reference screen. If it lands off-scale, it is a calibrated constant with a KDoc, same precedent as `BiyuyoRadii.card` (26, not the token sheet's 20–26 range). Dashboard's hero balance card pads at `20px` — neither `lg` nor `xl` — and stays `20` when built, not rounded.
6. **A user-triggered state change animates, it does not snap.** Press, toggle, expand/collapse, step and error transitions route through `BiyuyoTheme.motion`, never a raw `tween`/spring value invented at the call site. See `biyuyo-motion`.

Never import `material3`. Never hardcode a color literal in a component: clause 2 does not apply to color, because a color that is not in the palette cannot be theme-correct in both modes.

> This section is the ENFORCED copy. `skills/biyuyo-design-tokens` documents the same rules with the full token API, but the commit guardian reads only this file (`RULES_FILE=AGENTS.md`, loaded with a plain `cat` — no includes, no globs), so a rule that lives only in a skill is a rule the guardian cannot apply.

## Test Integrity

Tests are IN the guardian's review scope (`EXCLUDE_PATTERNS=""`). They were excluded once, and every defect found in one recent slice lived in a file that exclusion hid — while the suite reported green throughout. A test that asserts the wrong thing is worse than a missing one, because it also reports safety.

1. **A test is not done until it has been seen to FAIL.** Delete the behaviour it names, or invert it, and watch the test die. Green on first run proves nothing. Three tests in one slice passed with the code they named deleted.
2. **Assert the outcome, not the mechanism.** A test naming one of two overlapping implementation details is not falsifiable — deleting that detail leaves the other covering for it. Measure the result instead: back-stack depth, not `launchSingleTop`.
3. **An interaction that cannot land proves nothing.** A tap on a node below the fold never reaches it, so the test passes whatever the control does. Use `performScrollTo()` on a scrolling surface — and NOT on one that does not scroll, where it fails outright.
4. **`assertIsDisplayed()`, not `assertExists()`, for anything the user must read.** A message rendered off-screen exists and is invisible. That exact difference caught a failure banner the user could never see.
5. **A screenshot test must capture a frame that can show the failure.** Paint the theme background — `BiyuyoTheme` provides colours but paints nothing, so a dark-theme capture on an unpainted root is light-on-light and proves nothing. Size the frame to a viewport, not to its own content, or anything below the fold is silently "visible".
6. **A comparison test must compare two DIFFERENT things.** Verify the two arms actually differ before trusting the golden — `BiyuyoTheme.surfaceStyle` IS `LocalSurfaceStyle.current`, so passing it against a defaulted parameter renders one component twice.
7. **Re-recorded goldens are reviewed as images, never blessed unseen.** A golden nobody looked at is worth as much as one nobody compared.
8. **No `(`, `)` or `,` in a backticked test name.** Kotlin/Native rejects them, so the test never compiles — let alone runs — on iOS, and the JVM run stays green and hides it. No task identifiers either, per the comment rules.

## Build & Test Commands

```bash
# Build (check compilation)
./gradlew :shared:compileAndroidMain :androidApp:compileDebugKotlin

# Test a single module
./gradlew :shared:money:testAndroidHostTest
./gradlew :shared:ledger:testAndroidHostTest
./gradlew :shared:exchange:testAndroidHostTest

# Test one module across every KMP target, aggregated report
./gradlew :shared:money:allTests

# Full test run
./gradlew check
```

Every `:shared:*`, `:core:*` and `:feature:*` module is an AGP 9 KMP layout: there is no
`testDebugUnitTest`, no bare `test`, and no `compileDebugKotlinAndroid` in any of them.
Their tasks are `testAndroidHostTest`, `compileAndroidMain`, `compileKotlinIosArm64`.

`:androidApp` is the exception, and the only one — it is an `com.android.application`
module, so it DOES have `testDebugUnitTest`, `compileDebugKotlin` and `assembleDebug`:

```bash
./gradlew :feature:onboarding:testAndroidHostTest    # KMP module
./gradlew :androidApp:testDebugUnitTest              # application module
```

Verify a task exists with `./gradlew :<module>:tasks --all` before putting it in a doc —
a task name that does not exist fails loudly, but a test suite that never runs passes
silently.

## Commit Convention

```
feat(money): add CurrencyMismatchException for cross-currency add
fix(ledger): enforce transfer posting cardinality in LedgerEntry.init
test(exchange): add rateOn edge cases for missing quotes
chore(build): pin kotlinx-datetime to 0.6.1 in version catalog
```

- No `Co-Authored-By`. No AI attribution. No task identifiers in messages.
- Tests committed alongside the behavior they verify — never in a separate commit.

## PR Workflow

- One slice = one PR (`feat(ledger): add Account domain entity and tests`).
- The USER reviews, approves, and merges every PR. The orchestrator only runs `gh pr create`.
- Budget: ≤ 400 changed lines per PR. Record `size:exception` in the PR body if unavoidable.
- Stacked branches: branch B off A when B depends on unmerged A.

## Available Skills

| Skill                     | What it covers                                                          |
| ------------------------- | ----------------------------------------------------------------------- |
| `myfinances-architecture` | Module map, dependency direction, layer boundaries                      |
| `myfinances-money`        | `Money` type, BigDecimal rules, FX freeze, no silent zero               |
| `myfinances-testing`      | TDD cycle, `kotlin.test`, behavior naming, layer test strategy          |
| `myfinances-persistence`  | Room-as-adapter, `*Entity` mapping, soft delete, atomic transfers       |
| `myfinances-prs`          | Slice boundaries, PR body format, stacked/chained PRs, user-merges rule |
| `myfinances-commits`      | Conventional commits, work-unit granularity, no AI attribution          |
| `myfinances-coroutines`   | Suspend/Flow, dispatcher injection, ViewModel state, KMP async          |
| `myfinances-comments`     | Inline-comment rules (why-not-what, no task IDs) + collaboration tone   |
| `biyuyo-design-tokens`    | BiyuyoTheme tokens: colors, spacing, radii, shapes, typography          |
| `biyuyo-component-reuse`  | Reuse `core/ui`/`core/ui-glass` components before hand-rolling UI; glass `SurfaceRole` rules |
| `biyuyo-motion`           | Animate user-triggered state changes via `BiyuyoTheme.motion`; duration/easing/spring rules |

### Auto-invoke Skills

When performing these actions, ALWAYS invoke the corresponding skill FIRST:

| Action                                                         | Skill                                        |
| -------------------------------------------------------------- | -------------------------------------------- |
| Adding a currency field to a domain entity                     | `myfinances-money`                           |
| Adding a database migration                                    | `myfinances-persistence`                     |
| Adding a component to core/ui                                  | `biyuyo-design-tokens` + `biyuyo-component-reuse` |
| Adding interactive UI feedback                                 | `biyuyo-motion`                              |
| Adding a dependency between modules                            | `myfinances-architecture`                    |
| Adding test coverage for a domain entity                       | `myfinances-testing`                         |
| After creating/modifying a skill                               | `skill-sync`                                 |
| Exposing async data from a repository                          | `myfinances-coroutines`                      |
| Implementing a ViewModel                                       | `myfinances-coroutines`                      |
| Injecting or choosing a CoroutineDispatcher                    | `myfinances-coroutines`                      |
| Writing a suspend function or Flow                             | `myfinances-coroutines`                      |
| Architecture or layer decision                                 | `myfinances-architecture`                    |
| Building or restyling a screen                                 | `biyuyo-component-reuse` + `biyuyo-motion`   |
| Choosing a color, spacing, radius, or text style               | `biyuyo-design-tokens`                       |
| Choosing whether to apply a glass surface                      | `biyuyo-component-reuse`                     |
| Choosing a duration, easing, or spring                         | `biyuyo-motion`                              |
| Committing code                                                | `myfinances-commits`                         |
| Creating a pull request                                        | `myfinances-prs`                             |
| Creating new skills                                            | `skill-creator`                              |
| Creating or moving a module                                    | `myfinances-architecture`                    |
| Deciding a slice boundary                                      | `myfinances-prs`                             |
| Formatting money for display                                   | `myfinances-money`                           |
| Implementing a repository                                      | `myfinances-persistence`                     |
| Implementing a Room entity or DAO                              | `myfinances-persistence`                     |
| Implementing FX conversion or exchange rate logic              | `myfinances-money`                           |
| Naming a test function                                         | `myfinances-testing`                         |
| Persisting a domain entity with Room                           | `myfinances-persistence`                     |
| Placing a new class in a package                               | `myfinances-architecture`                    |
| Regenerate AGENTS.md Auto-invoke tables                        | `skill-sync`                                 |
| Reviewing UI code for hardcoded values                         | `biyuyo-design-tokens`                       |
| Splitting a change into work-unit commits                      | `myfinances-commits`                         |
| Stacking branches for dependent slices                         | `myfinances-prs`                             |
| TDD red-green-refactor cycle                                   | `myfinances-testing`                         |
| Troubleshoot why a skill is missing from AGENTS.md auto-invoke | `skill-sync`                                 |
| Writing any human-facing text (no internal IDs anywhere)       | `myfinances-comments`                        |
| Writing an inline code comment or KDoc                         | `myfinances-comments`                        |
| Writing an issue title or description                          | `myfinances-comments`                        |
| Replying in a review or thread                                 | `myfinances-comments`                        |
| Writing a Compose composable                                   | `biyuyo-design-tokens` + `biyuyo-component-reuse` + `biyuyo-motion` |
| Writing a commit message                                       | `myfinances-commits` + `myfinances-comments` |
| Writing a PR title or description                              | `myfinances-prs` + `myfinances-comments`     |
| Writing a test                                                 | `myfinances-testing`                         |
| Writing or reading a monetary amount                           | `myfinances-money`                           |

---

## Setup

Install these skills into your AI assistant(s). The setup script symlinks `skills/`
into each assistant's skill directory and derives its config from this AGENTS.md
(AGENTS.md stays canonical):

```bash
./skills/setup.sh            # interactive: pick assistants
./skills/setup.sh --all      # configure all assistants
./skills/setup.sh --claude   # only Claude Code
```

On Windows PowerShell: `./skills/setup.ps1` (same flags).

## Key References

- Architecture decisions: engram `sdd/finance-tracker-v1/design`
- Tech stack: engram `architecture/tech-stack`
- PR workflow: engram `infra/pr-workflow`
- Implementation progress: engram `sdd/finance-tracker-v1/apply-progress`
- Android UI layer rules: `androidApp/AGENTS.md`
- Shared KMP domain rules: `shared/AGENTS.md`

### Auto-invoke Skills

When performing these actions, ALWAYS invoke the corresponding skill FIRST:

| Action | Skill |
|--------|-------|
| Adding a component to core/ui | `biyuyo-component-reuse` |
| Adding a component to core/ui | `biyuyo-design-tokens` |
| Adding a currency field to a domain entity | `myfinances-money` |
| Adding a database migration | `myfinances-persistence` |
| Adding a dependency between modules | `myfinances-architecture` |
| Adding test coverage for a domain entity | `myfinances-testing` |
| After creating/modifying a skill | `skill-sync` |
| Architecture or layer decision | `myfinances-architecture` |
| Building or restyling a screen | `biyuyo-component-reuse` |
| Choosing a color, spacing, radius, or text style | `biyuyo-design-tokens` |
| Choosing whether to apply a glass surface | `biyuyo-component-reuse` |
| Committing code | `myfinances-commits` |
| Creating a pull request | `myfinances-prs` |
| Creating new skills | `skill-creator` |
| Creating or moving a module | `myfinances-architecture` |
| Deciding a slice boundary | `myfinances-prs` |
| Exposing async data from a repository | `myfinances-coroutines` |
| Formatting money for display | `myfinances-money` |
| Implementing a repository | `myfinances-persistence` |
| Implementing a Room entity or DAO | `myfinances-persistence` |
| Implementing a ViewModel | `myfinances-coroutines` |
| Implementing FX conversion or exchange rate logic | `myfinances-money` |
| Injecting or choosing a CoroutineDispatcher | `myfinances-coroutines` |
| Naming a test function | `myfinances-testing` |
| Persisting a domain entity with Room | `myfinances-persistence` |
| Placing a new class in a package | `myfinances-architecture` |
| Regenerate AGENTS.md Auto-invoke tables | `skill-sync` |
| Replying in a review or thread | `myfinances-comments` |
| Reviewing UI code for hardcoded values | `biyuyo-design-tokens` |
| Splitting a change into work-unit commits | `myfinances-commits` |
| Stacking branches for dependent slices | `myfinances-prs` |
| TDD red-green-refactor cycle | `myfinances-testing` |
| Troubleshoot why a skill is missing from AGENTS.md auto-invoke | `skill-sync` |
| Writing a commit message | `myfinances-comments` |
| Writing a commit message | `myfinances-commits` |
| Writing a Compose composable | `biyuyo-component-reuse` |
| Writing a Compose composable | `biyuyo-design-tokens` |
| Writing a PR title or description | `myfinances-comments` |
| Writing a PR title or description | `myfinances-prs` |
| Writing a suspend function or Flow | `myfinances-coroutines` |
| Writing a test | `myfinances-testing` |
| Writing an inline code comment or KDoc | `myfinances-comments` |
| Writing an issue title or description | `myfinances-comments` |
| Writing or reading a monetary amount | `myfinances-money` |

### Auto-invoke Skills

When performing these actions, ALWAYS invoke the corresponding skill FIRST:

| Action | Skill |
|--------|-------|
| Adding a component to core/ui | `biyuyo-component-reuse` |
| Adding a component to core/ui | `biyuyo-design-tokens` |
| Adding a currency field to a domain entity | `myfinances-money` |
| Adding a database migration | `myfinances-persistence` |
| Adding a dependency between modules | `myfinances-architecture` |
| Adding interactive UI feedback | `biyuyo-motion` |
| Adding test coverage for a domain entity | `myfinances-testing` |
| After creating/modifying a skill | `skill-sync` |
| Architecture or layer decision | `myfinances-architecture` |
| Building or restyling a screen | `biyuyo-component-reuse` |
| Building or restyling a screen | `biyuyo-motion` |
| Choosing a color, spacing, radius, or text style | `biyuyo-design-tokens` |
| Choosing a duration, easing, or spring | `biyuyo-motion` |
| Choosing whether to apply a glass surface | `biyuyo-component-reuse` |
| Committing code | `myfinances-commits` |
| Creating a pull request | `myfinances-prs` |
| Creating new skills | `skill-creator` |
| Creating or moving a module | `myfinances-architecture` |
| Deciding a slice boundary | `myfinances-prs` |
| Exposing async data from a repository | `myfinances-coroutines` |
| Formatting money for display | `myfinances-money` |
| Implementing a repository | `myfinances-persistence` |
| Implementing a Room entity or DAO | `myfinances-persistence` |
| Implementing a ViewModel | `myfinances-coroutines` |
| Implementing FX conversion or exchange rate logic | `myfinances-money` |
| Injecting or choosing a CoroutineDispatcher | `myfinances-coroutines` |
| Naming a test function | `myfinances-testing` |
| Persisting a domain entity with Room | `myfinances-persistence` |
| Placing a new class in a package | `myfinances-architecture` |
| Regenerate AGENTS.md Auto-invoke tables | `skill-sync` |
| Replying in a review or thread | `myfinances-comments` |
| Reviewing UI code for hardcoded values | `biyuyo-design-tokens` |
| Splitting a change into work-unit commits | `myfinances-commits` |
| Stacking branches for dependent slices | `myfinances-prs` |
| TDD red-green-refactor cycle | `myfinances-testing` |
| Troubleshoot why a skill is missing from AGENTS.md auto-invoke | `skill-sync` |
| Writing a commit message | `myfinances-comments` |
| Writing a commit message | `myfinances-commits` |
| Writing a Compose composable | `biyuyo-component-reuse` |
| Writing a Compose composable | `biyuyo-design-tokens` |
| Writing a Compose composable | `biyuyo-motion` |
| Writing a PR title or description | `myfinances-comments` |
| Writing a PR title or description | `myfinances-prs` |
| Writing a suspend function or Flow | `myfinances-coroutines` |
| Writing a test | `myfinances-testing` |
| Writing an inline code comment or KDoc | `myfinances-comments` |
| Writing an issue title or description | `myfinances-comments` |
| Writing or reading a monetary amount | `myfinances-money` |
