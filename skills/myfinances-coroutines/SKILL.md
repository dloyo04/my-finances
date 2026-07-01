---
name: myfinances-coroutines
description: "Trigger: suspend functions, Flow/StateFlow, ViewModels, repository async, dispatcher injection. Kotlin Coroutines rules for my-finances (KMP-aware)."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Writing a suspend function or Flow"
    - "Implementing a ViewModel"
    - "Exposing async data from a repository"
    - "Injecting or choosing a CoroutineDispatcher"
---

## Activation Contract

Load this skill when:
- Writing a `suspend` function or a `Flow`/`StateFlow`.
- Implementing a repository method that does I/O.
- Implementing a ViewModel or any UI state holder.
- Choosing or injecting a `CoroutineDispatcher`.

## Hard Rules

- **Inject dispatchers, never hardcode.** Pass a `CoroutineDispatcher` via constructor. NEVER call `withContext(Dispatchers.IO)` with a hardcoded dispatcher inside a class — it is untestable.
- **Inject `Dispatchers.IO` via DI, never hardcode it in `commonMain`.** `Dispatchers.IO` exists in `commonMain` since kotlinx-coroutines 1.7 (this project uses 1.9.0), but injecting it keeps the class testable. Default to `Dispatchers.Default` in `commonMain` constructors; the Android Koin module supplies `Dispatchers.IO` at runtime.
- **One-shot = `suspend`, stream = `Flow`.** Repository reads that change over time expose `Flow`; single reads/writes expose `suspend`. Make them main-safe with `flowOn(dispatcher)` / `withContext(dispatcher)` inside the implementation.
- **Never expose mutable streams.** Keep `MutableStateFlow`/`MutableSharedFlow` private; expose `StateFlow`/`Flow` via `.asStateFlow()`.
- **ViewModels expose state, not suspend.** The View observes `StateFlow`/`SharedFlow`; the ViewModel launches work in `viewModelScope`. Never expose `suspend` from a ViewModel to the UI.
- **No `GlobalScope`.** If work must outlive a screen, inject an application-scoped `CoroutineScope`.
- **Never swallow `CancellationException`.** In any `catch (e: Throwable)` / `runCatching`, rethrow `CancellationException`. Cancellation must propagate.
- **Cooperative cancellation.** Call `ensureActive()` / `yield()` inside tight loops over large ledgers/quote lists.
- **Money math stays pure.** Domain services (`BalanceService`, `ExchangeRateService`) are synchronous and pure. Coroutines belong in repositories/use-cases/ViewModels — NOT inside pure domain calculations. See `myfinances-architecture`.

## Android collection (androidApp only)

- NEVER collect a flow in `lifecycleScope.launch` directly.
- ALWAYS use `repeatOnLifecycle(Lifecycle.State.STARTED)` (or `collectAsStateWithLifecycle()` in Compose) so collection stops when the screen is not visible.

## Patterns

```kotlin
// Repository: inject dispatcher (commonMain-safe), expose Flow for reactive data
class RoomAccountRepository(
    private val dao: AccountDao,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : AccountRepository {
    override fun observeActive(): Flow<List<Account>> =
        dao.observeActive().map { rows -> rows.map { it.toDomain() } }.flowOn(dispatcher)

    override suspend fun create(account: Account) = withContext(dispatcher) {
        dao.insert(account.toEntity())
    }
}

// ViewModel: private mutable state, public read-only StateFlow
private val _state = MutableStateFlow(AccountsUiState())
val state: StateFlow<AccountsUiState> = _state.asStateFlow()
```

```kotlin
// Test: virtual time, injected test dispatcher
@Test
fun loads_active_accounts() = runTest {
    val repo = RoomAccountRepository(fakeDao, StandardTestDispatcher(testScheduler))
    // ... advanceUntilIdle(); assert
}
```

## Execution Steps

1. Inject `CoroutineDispatcher` via constructor with a default of `Dispatchers.Default` in `commonMain`; the Android DI module supplies `Dispatchers.IO`.
2. Expose reactive data as `Flow`; expose one-shot reads/writes as `suspend` functions; apply `flowOn(dispatcher)` or `withContext(dispatcher)` inside the implementation.
3. In the ViewModel, keep all state in `private val _state: MutableStateFlow<UiState>`; expose via `.asStateFlow()`.
4. Collect flows in `androidApp` using `collectAsStateWithLifecycle()` or `repeatOnLifecycle(STARTED)` — never bare `lifecycleScope.launch`.
5. In tests, inject `StandardTestDispatcher(testScheduler)` and call `advanceUntilIdle()` to drive virtual time.

## Output Contract

When reviewing: flag hardcoded `Dispatchers.*`, `Dispatchers.IO` in commonMain, public `MutableStateFlow`, swallowed `CancellationException`, `GlobalScope`, and `suspend` exposed from a ViewModel.

## References

- **Architecture (where async belongs)**: `skills/myfinances-architecture/SKILL.md`
- **Testing coroutines**: `skills/myfinances-testing/SKILL.md`
