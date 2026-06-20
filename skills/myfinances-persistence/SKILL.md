---
name: myfinances-persistence
description: "Trigger: Room entities, DAOs, database setup, repository implementation, migrations. Room-as-adapter persistence rules for my-finances."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root, shared]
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
- Use SOFT DELETE (set `archivedAt`) for Accounts, Categories, IncomeSources, RecurringTemplates — never hard-delete a record that any `LedgerEntry` or `Posting` references (R7).
- All dependency versions come from `gradle/libs.versions.toml` (version catalog). Never hardcode a version string in `build.gradle.kts`.
- `AppDatabase` is declared in `commonMain` with `@ConstructedBy(AppDatabase.Companion::class)` and `RoomDatabaseConstructor`. Platform wiring uses `BundledSQLiteDriver`.
- Remove `SchemaVersionEntity` bootstrap placeholder before wiring real `@Database` entities (planned in PR-2b).

## Decision Gates

| Situation | Action |
|-----------|--------|
| Domain entity needs persistence | Create a `*Entity` mapping type with Room annotations; map to/from domain in the repo |
| Transfer (2 postings) needs saving | Wrap in `@Transaction` function in the DAO or repository |
| Need to "delete" a referenced entity | Set `archivedAt = Clock.System.now()` — never `DELETE FROM` |
| New Room dependency needed | Add to `gradle/libs.versions.toml` first, then reference `libs.*` in `build.gradle.kts` |
| Balance caching strategy | Cache is acceptable if reproducible from postings (R2); the cache is NEVER the source of truth |

## Mapping Pattern

```kotlin
// domain/Account.kt — zero Room annotations
data class Account(val id: String, val name: String, val currency: CurrencyCode, ...)

// data/AccountEntity.kt — Room adapter type
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val currencyCode: String,
    val archivedAt: Long?,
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
- **Domain design R7 (soft delete)**: engram topic `sdd/finance-tracker-v1/design` §2
- **Apply progress (PR-0 Room wiring)**: engram topic `sdd/finance-tracker-v1/apply-progress`
- **Version catalog**: `gradle/libs.versions.toml`
