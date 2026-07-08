---
name: myfinances-architecture
description: "Trigger: Architecture decisions, new modules, dependency wiring, layer violations. Hexagonal + screaming architecture rules for my-finances."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Creating or moving a module"
    - "Adding a dependency between modules"
    - "Placing a new class in a package"
    - "Architecture or layer decision"
---

## Activation Contract

Load this skill when:
- Creating a new Gradle module or package.
- Deciding where a class belongs.
- Adding a `project(...)` dependency in any `build.gradle.kts`.
- Reviewing whether a dependency direction is correct.

## Hard Rules

- Module names MUST match a domain capability, never a technical layer: `:shared:ledger`, `:shared:money`, `:shared:exchange` — NOT `:shared:repository` or `:shared:service`.
- `:shared:money` is the foundation kernel. It has ZERO outgoing dependencies on any capability module. Everything else may depend on it.
- Dependency direction is strictly downward per the capability stack: `Reporting → Categorization / Sources / Recurring → Ledger → Money`. No capability module may import a sibling at the same level or above it.
- NO cross-capability imports (`:shared:ledger` must NEVER import `:shared:exchange`, `:shared:reporting`, etc.).
- `:shared` (the aggregator) re-exports capability modules via `api(project(...))` only. It contains no domain logic.
- Domain entities live in `commonMain` with ZERO framework imports (no Room, no Hilt, no Android, no Compose).
- Room `@Entity` classes are persistence adapters — separate mapping types in `data/` or `db/` packages, NEVER the domain entity annotated directly.
- Repository interfaces (ports) live in `commonMain` domain. Room DAOs and Room-backed implementations are adapters and live in platform or `data/` packages.
- `androidApp` and `composeApp` are UI adapters. They may import `:shared` (the aggregator) only — never individual `:shared:*` submodules directly.

## Decision Gates

| Situation | Action |
|-----------|--------|
| New domain concept (e.g. budgets) | Create a new capability module `:shared:<concept>` depending only on modules below it in the stack |
| Need persistence for a capability | Add Room entities/DAOs in that module's `data/` package; never in `domain/` |
| UI needs domain data | UI imports `:shared` aggregator → uses domain ports/use-cases; NEVER reaches into `:shared:ledger` directly |
| Cross-capability communication needed | Route through a use-case or port in the higher-level module that owns the concern |
| Unsure which module owns a concept | Ask: "which capability verb owns this?" — the answer is the module name |

## Execution Steps

1. Identify the domain capability the new concept belongs to (e.g. "recurring" not "scheduler").
2. Check the Module Map to confirm no existing module already owns it before creating a new one.
3. Verify the dependency direction: the new module may only import modules below it in the stack.
4. Place domain types in `commonMain/domain/`, adapters in `data/` or `db/`, Koin wiring in `di/`.
5. Confirm UI code (`androidApp`) imports only the `:shared` aggregator, never a specific submodule.

## Module Map

```
:shared:money          — Money value type, CurrencyCode, CurrencyDefinition, rounding (FOUNDATION — no deps)
:shared:exchange       — ExchangeRateSource, ExchangeRateQuote, ExchangeRateService (depends: :shared:money)
:shared:ledger         — Account, LedgerEntry, Posting, BalanceService, ReconciliationService (depends: :shared:money)
:shared:categorization — Category hierarchy (depends: :shared:ledger)
:shared:sources        — IncomeSource, separate-context lenses (depends: :shared:ledger)
:shared:recurring      — RecurringTemplate, RecurringOccurrence (depends: :shared:ledger, :shared:categorization, :shared:sources)
:shared:reporting      — Dashboard, P&L, cash-flow, export, net worth (depends: :shared:ledger, :shared:categorization, :shared:sources, :shared:exchange)
:shared:budgets        — Budget, AvailableToBudgetService (YNAB rollover) (depends: :shared:money, :shared:ledger, :shared:categorization, :shared:reporting)
:shared:security       — PIN/biometric gate (cross-cutting, depends: :shared:money)
:shared:onboarding     — First-run wizard (depends: :shared:ledger, :shared:categorization, :shared:sources)
:shared               — Aggregator: re-exports all capability modules via api(project(...))
:androidApp            — UI layer: Compose Multiplatform, ViewModels, Room wiring (depends: :shared only)
```

## Output Contract

When reviewing: list each violation with the rule broken and the corrected direction.
When creating a module: return the `build.gradle.kts` dependency block and the correct package path.

## References

- **Domain design**: engram topic `sdd/finance-tracker-v1/design`
- **Apply progress**: engram topic `sdd/finance-tracker-v1/apply-progress`
- **Money kernel**: `shared/money/src/commonMain/kotlin/com/myfinances/money/Money.kt`
- **Ledger domain**: `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/`
