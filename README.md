# my-finances

Personal finance tracking app. Single-user, local-first, offline-first.

Track income and expenses across multiple income sources (salary, freelance, side
businesses, trading), with hierarchical categories, multi-currency support, accounts
and transfers, reconciliation, and recurring transactions — built to surface money
bottlenecks and leaks.

## Stack

- **Kotlin Multiplatform** (Android-first; iOS-ready domain)
- **Compose Multiplatform** — UI. `core/designsystem` is the first CMP module; `androidApp`
  still boots a placeholder screen on androidx Compose until the shell lands (see
  `docs/frontend-prd.md` §7)
- **Room KMP** over SQLite (`commonMain` `@Database` + `BundledSQLiteDriver`)
- **Hexagonal / screaming architecture** — domain core in pure Kotlin, no framework
  dependencies; persistence and UI are adapters

No backend in v1: business rules, entities, and masters live in the `commonMain`
domain layer on-device. A remote backend is a future adapter (v2 bank sync), not a
rewrite.

## Module map (screaming architecture)

| Module | Capability |
| --- | --- |
| `shared:ledger` | Accounts, transactions, transfers, postings, balances, reconciliation |
| `shared:categorization` | Hierarchical categories (parent > child > sub-child) |
| `shared:sources` | Income sources (hybrid: common pool + separable contexts) |
| `shared:recurring` | Recurring templates and occurrence confirmation |
| `shared:reporting` | Dashboard, search/filters, CSV export, quick-entry defaults |
| `shared:onboarding` | First-run wizard + default seeding |
| `shared:security` | PIN + biometric app lock |
| `androidApp` | Android app shell + Room wiring. UI is a placeholder; the real one is being built in `core/*` and `feature/*` |

## Build

```bash
./gradlew projects        # list modules
./gradlew check           # run all tests
```

Requires JDK 21 and an Android SDK (path configured in `local.properties`).

## Roadmap

- **v1**: accounts + transfers + reconciliation, transactions, hierarchical
  categories, income sources, multi-currency, recurring transactions, search,
  CSV export, dashboard, onboarding, PIN/biometric.
- **v1.1**: envelope budgets + alerts, full YNAB available-to-budget, tags.
- **v1.2**: savings goals, debts + credit-card logic, split transactions, net worth.
- **v2**: bank connections, AI/agent data access. The v1 data model already reserves
  the fields these need (external ids, reconciliation status, source-of-entry).

Base reporting currency: **USD** (secondary currencies recorded with per-transaction
historical exchange rates).
