---
name: myfinances-testing
description: "Trigger: Writing tests, adding test coverage, TDD cycle, test naming. KMP test-first patterns for my-finances using kotlin.test."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Writing a test"
    - "Adding test coverage for a domain entity"
    - "TDD red-green-refactor cycle"
    - "Naming a test function"
---

## Activation Contract

Load this skill when:
- Writing any test file.
- Implementing a domain entity (write the test first).
- Deciding what to test in a given layer.
- Naming a test function.

## Hard Rules

- Test FIRST: write the failing test (RED) before writing any production code. GREEN means pass with the simplest correct implementation. REFACTOR only when tests are green.
- All shared domain tests live in `commonTest` using `kotlin.test` — NEVER `JUnit` or Android-specific APIs in `commonTest`.
- Test names describe BEHAVIOR and SCENARIO in plain language: `fun `transfer must have exactly 2 postings`()`. Avoid names like `test1`, `testCreate`, or any reference to task identifiers.
- One behavior per test. If a test needs multiple `assertEquals`, split it or use a focused fixture.
- Domain tests (entities, services, value types) have ZERO framework dependencies — no Room, no Hilt, no Coroutines test scheduler unless the domain class is async.
- Test invariants that the `init {}` block enforces by expecting thrown exceptions. Use `assertFailsWith<IllegalArgumentException>`.
- Pure domain layer tests run first and fastest — they are the primary safety net. Integration and UI tests come later.
- A KMP module only compiles and runs `androidHostTest` if its build file opts in with `withHostTestBuilder {}` inside `kotlin { android { } }`. Without it the module reports BUILD SUCCESSFUL while running zero tests. When a new module's tests pass suspiciously fast, confirm the run count before believing it.

## What to Test Per Layer

| Layer | What | How |
|-------|------|-----|
| Domain entities (`domain/`) | `init {}` invariants (valid + invalid construction), derived properties, value equality | `kotlin.test`, no deps |
| Domain services (`domain/`) | All behaviors, edge cases, error paths, happy paths | `kotlin.test`, pure objects |
| Data / Room adapters | Mapping between domain and entity types, DAO queries | Android instrumented or Robolectric |
| Use cases | Orchestration with stub/fake ports (not mocks) | `kotlin.test` or coroutines-test |
| UI / Compose | State transitions, ViewModel outputs | `commonTest` for logic, screenshot tests for layout |

## Test Structure Pattern

```kotlin
class LedgerEntryTest {
    @Test
    fun `transfer must have exactly 2 postings`() {
        assertFailsWith<IllegalArgumentException> {
            LedgerEntry(
                id = "e1",
                entryType = EntryType.TRANSFER,
                postings = listOf(stubPosting()),
                occurredAt = Instant.DISTANT_PAST,
                recordedAt = Instant.DISTANT_PAST,
            )
        }
    }

    @Test
    fun `income entry is an economic event`() {
        val entry = LedgerEntry(
            id = "e2",
            entryType = EntryType.INCOME,
            postings = listOf(stubPosting()),
            occurredAt = Instant.DISTANT_PAST,
            recordedAt = Instant.DISTANT_PAST,
        )
        assertTrue(entry.isEconomicEvent)
    }
}
```

## Decision Gates

| Situation | Action |
|-----------|--------|
| Tempted to use `Double` in a test amount | Use `BigDecimal.fromDouble(...)` or `BigDecimal.parseString("51.20")` |
| Comparing `Money` amounts | Use `money.amount.compareTo(other)` — never string equality |
| Need a shared fixture | Extract a `fun stubPosting(...)` or `fun stubEntry(...)` helper in the same test file or a `TestFixtures.kt` in `commonTest` |
| Test is getting long | Split into focused tests per invariant or behavior |
| Writing a use-case test that needs a port | Use a hand-written fake (a simple in-memory implementation), not a mocking framework |

## Execution Steps

1. Write the failing test first (RED): name it in plain language describing the behavior and scenario.
2. Implement the smallest correct production code that makes it pass (GREEN) — no speculative logic.
3. Refactor only when tests are green; re-run after each change to stay green.
4. Keep all domain tests in `commonTest` using `kotlin.test` — no JUnit or Android test APIs.
5. Run `./gradlew :<module>:testAndroidHostTest` before committing to confirm no regressions.

## Commands

```bash
# One module — the everyday TDD loop
./gradlew :shared:money:testAndroidHostTest
./gradlew :shared:ledger:testAndroidHostTest

# One module, every KMP target, aggregated report
./gradlew :shared:money:allTests

# Everything
./gradlew check
```

This is an AGP 9 KMP layout: there is no `testDebugUnitTest` and no bare `test` task.
Verify any task name with `./gradlew :<module>:tasks --all` before trusting it.

## Output Contract

When reviewing: flag tests with framework dependencies in `commonTest`, vague test names, and missing invariant coverage.
When writing: return the test class with behavior-named functions and the corresponding production code.

## References

- **LedgerEntry invariants**: `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/LedgerEntry.kt`
- **Money invariants**: `shared/money/src/commonMain/kotlin/com/myfinances/money/Money.kt`
- **Domain design invariants**: engram topic `sdd/finance-tracker-v1/design` §2
