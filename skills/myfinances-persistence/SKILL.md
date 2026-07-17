---
name: myfinances-persistence
description: "Trigger: Room entities, DAOs, database setup, repository implementation, migrations. Room-as-adapter persistence rules for my-finances."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Implementing a Room entity or DAO"
    - "Adding a database migration"
    - "Implementing a repository"
    - "Persisting a domain entity with Room"
---

## Activation Contract

Load this skill when:
- Creating a Room `@Entity` class.
- Writing a `@Dao` interface or a Room `@Database`.
- Implementing a repository that talks to Room.
- Adding or changing a database migration.

## Hard Rules

- Room is an ADAPTER — it lives in the `data/` or `db/` package, NEVER in `domain/`. Domain entities have zero Room annotations.
- Create SEPARATE mapping types for Room: `AccountEntity`, `LedgerEntryEntity`, `PostingEntity`. Map to/from domain in the repository implementation.
- Repository INTERFACES (ports) live in `commonMain/domain/`. Room-backed implementations live in `data/` or a platform-specific source set.
- Transfers are persisted ATOMICALLY: `LedgerEntry` + both `Posting` rows in a single `@Transaction`. Never persist half a transfer.
- Use SOFT DELETE (set `archivedAt`) for Accounts, Categories, IncomeSources, RecurringTemplates — never hard-delete a record that any `LedgerEntry` or `Posting` references.
- Column names are `snake_case`. Apply `@ColumnInfo(name = "…")` on every property whose name is not already all-lowercase (single lowercase words like `id`, `name`, `amount` need no annotation). Keep raw-SQL column references in `@Query`/`@Index` in `snake_case` too. This matches the CSV export column contract and decouples column names from Kotlin property renames.
- All dependency versions come from `gradle/libs.versions.toml` (version catalog). Never hardcode a version string in `build.gradle.kts`.
- `AppDatabase` is declared in `commonMain` with `@ConstructedBy(AppDatabase.Companion::class)` and `RoomDatabaseConstructor`. Platform wiring uses `BundledSQLiteDriver`.
- Remove `SchemaVersionEntity` bootstrap placeholder before wiring the first real `@Database` entity.

## Decision Gates

| Situation | Action |
|-----------|--------|
| Domain entity needs persistence | Create a `*Entity` mapping type with Room annotations; map to/from domain in the repo |
| Transfer (2 postings) needs saving | Wrap in `@Transaction` function in the DAO or repository |
| Need to "delete" a referenced entity | Set `archivedAt = Clock.System.now()` — never `DELETE FROM` |
| Naming a Room column | `snake_case` via `@ColumnInfo(name = "…")` unless the property is already a single lowercase word |
| Read that the UI observes (lists that change) | Expose `Flow<List<…>>`, not a one-shot `suspend` list; use `.first()` where a snapshot is needed |
| New Room dependency needed | Add to `gradle/libs.versions.toml` first, then reference `libs.*` in `build.gradle.kts` |
| Balance caching strategy | Cache is acceptable if reproducible from postings; the cache is NEVER the source of truth |

## Execution Steps

1. Create a `*Entity` class in `data/` with Room annotations — never annotate the domain entity directly.
2. Write mapper functions (`toDomain()` / `toEntity()`) in the same `data/` package to convert between layers.
3. Implement the repository in `data/` against the port interface defined in `domain/`.
4. Wrap multi-row writes (e.g. LedgerEntry + Postings) in a `@Transaction` DAO function.
5. Add or update the Room schema migration in `AppDatabase` and verify with `./gradlew :<module>:testAndroidHostTest`.

## BigDecimal Storage

`com.ionspin.kotlin.bignum.decimal.BigDecimal` (the domain type) cannot be stored in a Room column directly. Persist it as a `String` using `toStringExpanded()` and restore it with `BigDecimal.parseString(...)` in the mapper. Never round or truncate — store the full-precision string.

## Mapping Pattern

```kotlin
// domain/Account.kt — zero Room annotations
data class Account(val id: String, val name: String, val currency: CurrencyCode, ...)

// data/AccountEntity.kt — Room adapter type
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
)

// data/AccountMapper.kt
fun AccountEntity.toDomain(): Account = Account(id = id, name = name, currency = CurrencyCode(currencyCode), ...)
fun Account.toEntity(): AccountEntity = AccountEntity(id = id, name = name, currencyCode = currency.value, archivedAt = archivedAt?.toEpochMilliseconds())
```

## Output Contract

When reviewing: flag domain entities with Room annotations, missing `@Transaction` on transfer writes, and hardcoded version strings.
When writing: return the `*Entity`, the mapper, and the repository implementation separately from the domain type.

## References

- **AppDatabase (bootstrap)**: `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/db/AppDatabase.kt`
- **Domain entities**: `shared/ledger/src/commonMain/kotlin/com/myfinances/ledger/domain/`
- **Domain design — soft delete rule**: engram topic `sdd/finance-tracker-v1/design` §2
- **Apply progress — Room wiring**: engram topic `sdd/finance-tracker-v1/apply-progress`
- **Version catalog**: `gradle/libs.versions.toml`
