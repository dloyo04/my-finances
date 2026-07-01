# androidApp — Agent Guide

Compose Multiplatform UI layer. This module is a pure adapter — it renders domain state and routes user actions to use cases. Zero business logic lives here.

---

## Prime Directive

**No business logic in the UI layer.** If you are writing an `if` that checks `entryType`, calculates a balance, or formats a `BigDecimal` for math, you are in the wrong layer. Delegate to a use case or a domain service.

---

## Architecture Contract

- `androidApp` depends on `:shared` (the aggregator) only. Never import a specific `:shared:ledger`, `:shared:money`, or any other submodule directly.
- ViewModels (or equivalent state holders) own UI state. Composables are stateless functions that render state and emit events.
- No `Double` or `Float` for displaying monetary amounts — use `Money.toDisplayString()` or `Money.roundToDisplay()`.

## Compose Patterns

- **State hoisting**: state lives in the ViewModel; Composables receive state + callbacks as parameters.
- **Single source of truth**: the ViewModel exposes one `UiState` sealed class or data class per screen.
- **Side effects**: use `LaunchedEffect`, `rememberCoroutineScope`, or `SideEffect` — never launch coroutines directly inside composables without `remember`.
- **Navigation**: navigation decisions live in the ViewModel or a navigator; Composables call `onNavigate(...)` callbacks.

## ViewModel Rules

- ViewModels call use cases (ports in `:shared`). They do NOT call repositories directly.
- Map domain exceptions to UI-friendly error states inside the ViewModel — never expose `NoRateAvailableException` or `CurrencyMismatchException` raw to the UI.
- Use `StateFlow<UiState>` for screen state. Use `SharedFlow<UiEvent>` for one-shot events (navigation, snackbars).

## Display Formatting

```kotlin
// Correct
Text(money.toDisplayString())          // "USD 51.20"

// Wrong
Text("%.2f".format(money.amount.toDouble()))   // loses precision, wrong type
Text(money.amount.toString())                  // no currency, no rounding control
```

## What Does NOT Belong Here

| Thing | Where it belongs |
|-------|-----------------|
| Balance calculation | `BalanceService` in `:shared:ledger` |
| FX conversion | `ExchangeRateService` in `:shared:exchange` |
| Entry validation | `LedgerEntry.init {}` in `:shared:ledger` |
| Soft-delete logic | Repository use case in `:shared` |
| Category hierarchy traversal | Domain service in `:shared:categorization` |

### Auto-invoke Skills

When performing these actions, ALWAYS invoke the corresponding skill FIRST:

| Action | Skill |
|--------|-------|
| Architecture or layer decision | `myfinances-architecture` |
| Collecting a Flow / writing a suspend boundary | `myfinances-coroutines` |
| Formatting money for display | `myfinances-money` |
| Implementing a ViewModel | `myfinances-coroutines` |
| Implementing FX conversion or exchange rate logic | `myfinances-money` |
| Placing a new class in a package | `myfinances-architecture` |
| Writing or reading a monetary amount | `myfinances-money` |

---

## Key Patterns

- Screen = `@Composable` function + a ViewModel.
- The ViewModel is injected via Koin (`koinViewModel()`).
- Preview composables use hardcoded `UiState` instances — no ViewModels in previews.
- Module-level Koin definitions live in `androidApp/src/main/kotlin/.../di/`.

## Build

```bash
# Compile androidApp
./gradlew :androidApp:compileDebugKotlin

# Run androidApp on a connected device
./gradlew :androidApp:installDebug
```
