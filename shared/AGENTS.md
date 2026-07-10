# shared — Agent Guide

Pure Kotlin Multiplatform domain. Every file under `shared/` targets `commonMain` unless explicitly platform-specific. No framework imports in domain classes.

---

## Prime Directive

**Domain code in `shared/` is framework-free.** If you are about to add `import androidx.*`, `import io.insert-koin.*`, or any Room annotation into a file under `domain/`, stop — you are in the wrong layer.

---

## Module Structure

Each subdirectory under `shared/` is a Gradle module with its own `build.gradle.kts`. The layout within each module follows:

```
shared/<module>/src/
  commonMain/kotlin/com/myfinances/<module>/
    domain/          — domain entities, value types, service interfaces, ports
    data/            — Room entities, DAOs, repository implementations (adapters)
    di/              — Koin module declarations (wires adapters to ports)
  commonTest/kotlin/com/myfinances/<module>/
    domain/          — unit tests for domain layer (kotlin.test only)
```

## Domain Entities

- All domain entities are `data class` with invariants enforced in `init {}`.
- Invariants use `require(condition) { "message" }` — they throw `IllegalArgumentException`.
- Monetary amounts are `Money(amount: BigDecimal, currency: CurrencyCode)` — never `Double`, `Long`, or `Int` for amounts.
- Timestamps are `kotlinx.datetime.Instant`. Dates (day granularity) are `kotlinx.datetime.LocalDate`.
- Soft-deletable entities have `val archivedAt: Instant? = null`. Null means active.
- `isEconomicEvent`, `isLiquid`, and similar derived properties are computed properties (`val x get() = ...`), not stored fields.

## Value Types

- `Money` — `shared/money/src/commonMain/kotlin/com/myfinances/money/Money.kt`
- `CurrencyCode` — value class wrapping an ISO-4217 string
- `CurrencyDefinition` — static descriptor (symbol, decimal places, display name)

## Invariant Pattern

```kotlin
data class Posting(
    val id: String,
    val ledgerEntryId: String,
    val accountId: String,
    val amount: BigDecimal,
    val currency: CurrencyCode,
) {
    init {
        require(amount.compareTo(BigDecimal.ZERO) != 0) {
            "Posting amount must not be zero"
        }
    }
}
```

Write a plain-language reason in the `require` message that explains the domain invariant, not a code reference (e.g. `"Posting amount must not be zero"`, `"Account name must not be blank"`).

## Testing Rules

- Tests live in `commonTest` and use `kotlin.test` only — no JUnit, no Robolectric, no Android test runner in `commonTest`.
- Test names describe behavior: `` `transfer must have exactly 2 postings` ``.
- Write the failing test BEFORE the production code (TDD).
- Use `assertFailsWith<IllegalArgumentException> { ... }` to verify `init {}` invariants.
- Use `compareTo()` for `BigDecimal` / `Money` numeric equality — never string equality.

## Dependency Rules

- `domain/` packages: zero imports from `data/`, `db/`, `di/`, or any framework.
- `data/` packages: may import `domain/` and Room. Must map to/from domain types — never expose Room entities outside the module.
- `di/` packages: wire `data/` implementations to `domain/` interfaces via Koin. Do not import UI.
- No module imports a sibling at the same stack level or above (see root `AGENTS.md` for the full dependency graph).
- `:shared:reporting` is the one exception allowed to reach across capabilities: as the consolidation/aggregation layer, it depends on `:shared:exchange` for net-worth currency conversion. The PURE domain service (`NetWorthService`) only ever receives exchange rate quotes as function inputs and never touches `:shared:exchange`'s persistence layer itself. Its I/O wrapper use case (`CalculateNetWorthUseCase`, in `usecase/`) IS allowed to depend on and call `:shared:exchange`'s `ExchangeRateQuoteRepository` port to fetch those quotes — the same fetch-then-delegate shape `ConvertMoneyUseCase` already uses inside `:shared:exchange` itself.
- `:shared:budgets` depends on `:shared:reporting` for the same reason: its "available to budget" calculation needs actual category spend, and `ProfitAndLossService.buildCategoryBreakdown` is the one place that already attributes split-entry amounts to categories correctly. The PURE domain service (`AvailableToBudgetService`) only ever receives assigned/spent maps and account balances as function inputs — it never calls `ProfitAndLossService` itself. Its I/O wrapper use case (`CalculateAvailableToBudgetUseCase`, in `usecase/`) fetches spend via `ProfitAndLossService` and account balances via `:shared:ledger`'s `BalanceService`/`AccountRepository`/`LedgerEntryRepository` (a direct, declared dependency — same pattern `:shared:categorization`, `:shared:sources`, and `:shared:recurring` already use), then delegates to the pure service.
- `:shared:backup` is a top-tier consolidation module, allowed to depend on all six in-scope capabilities (`:shared:ledger`, `:shared:categorization`, `:shared:sources`, `:shared:recurring`, `:shared:budgets`, `:shared:goals`) solely to compose one portable, atomic backup bundle. Its PURE services (export, validation) only ever take already-loaded domain objects in and yield a serializable structure out — they never touch a repository port themselves. Its I/O-wrapper use cases (in `usecase/`) are the only place that call each module's repository/backup-writer ports to read domain objects for export or apply a validated restore. No capability module ever imports `:shared:backup` back — the dependency is strictly one-directional, so this carve-out introduces no cycle.
- `:shared:onboarding` is a thin first-run coordinator, allowed to depend on `:shared:money` (`api`) and `:shared:ledger`, `:shared:categorization`, `:shared:sources` (`implementation`) solely to orchestrate a brand-new install's setup: seed default categories, create the first account, validate and persist the base currency, and optionally create a first income source. It introduces no new domain rules for any of those capabilities — it only composes their existing PUBLIC use-cases/ports (category seeding, account creation, income-source creation) and owns exactly two things with no other home: the persisted base currency and the first-run-complete flag, in its own Room store (`RoomOnboardingStateRepository`). Its own public use cases are `SetupUseCase` (the orchestration entry point), `HasCompletedSetupUseCase` (side-effect-free completion query), and `HydrateBaseCurrencyUseCase` (applies the persisted base currency to `BaseCurrencyConfig` via its existing public API, never modifying `:shared:money`). Wired via `di/OnboardingModule.kt` (commonMain) and `di/OnboardingAndroidModule.kt` (Room database provider) — the same `di/` pattern every other module in this section uses. No capability module ever imports `:shared:onboarding` back — the dependency is strictly one-directional, so this carve-out introduces no cycle.

### Auto-invoke Skills

When performing these actions, ALWAYS invoke the corresponding skill FIRST:

| Action | Skill |
|--------|-------|
| Adding a currency field to a domain entity | `myfinances-money` |
| Adding a database migration | `myfinances-persistence` |
| Adding a dependency between modules | `myfinances-architecture` |
| Adding test coverage for a domain entity | `myfinances-testing` |
| Architecture or layer decision | `myfinances-architecture` |
| Creating or moving a module | `myfinances-architecture` |
| Formatting money for display | `myfinances-money` |
| Implementing a repository | `myfinances-persistence` |
| Implementing a Room entity or DAO | `myfinances-persistence` |
| Implementing FX conversion or exchange rate logic | `myfinances-money` |
| Naming a test function | `myfinances-testing` |
| Persisting a domain entity with Room | `myfinances-persistence` |
| Placing a new class in a package | `myfinances-architecture` |
| TDD red-green-refactor cycle | `myfinances-testing` |
| Writing a test | `myfinances-testing` |
| Writing or reading a monetary amount | `myfinances-money` |

---

## Key Files

- `shared/money/src/commonMain/kotlin/com/myfinances/money/Money.kt` — canonical Money type
- `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/LedgerEntry.kt` — unified economic record, `init {}` invariants
- `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/Posting.kt` — signed amount posting
- `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/BalanceService.kt` — derived balance formula
- `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/BalanceAlertService.kt` — pure classifier `(account, currentBalance) -> AlertLevel?`, short-circuits when `alertEnabled == false` or `minimumBalance == null`; WARNING band width is the account's own `warningThresholdRatio` (default `1.20`), not a hardcoded constant
- `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/DebtInfo.kt` — `DebtInfo(direction, counterpartyName, status, settledAt)`, `init {}` enforces `settledAt` null iff `status == OPEN`; reopening a settled debt clears `settledAt`
- `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/DebtFilter.kt` — `DebtFilter { EXCLUDE_DEBT, ONLY_DEBT, ALL }` and `LedgerEntry.matchesDebtFilter(mode)`; an entry with `debtInfo == null` is always included except under `ONLY_DEBT`
