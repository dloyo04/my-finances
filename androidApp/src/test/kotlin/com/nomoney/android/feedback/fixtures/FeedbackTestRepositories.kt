package com.nomoney.android.feedback.fixtures

import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.goals.domain.GoalContribution
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.goals.repository.GoalContributionRepository
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.recurring.domain.RecurringOccurrence
import com.nomoney.recurring.domain.RecurringTemplate
import com.nomoney.recurring.domain.RecurringTemplateStatus
import com.nomoney.recurring.repository.RecurringOccurrenceRepository
import com.nomoney.recurring.repository.RecurringTemplateRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** In-memory fake of [GoalContributionRepository] for goals-module unit tests. */
class FakeGoalContributionRepository(
    initialContributions: List<GoalContribution> = emptyList(),
) : GoalContributionRepository {

    private val contributions = linkedMapOf<String, GoalContribution>().apply {
        initialContributions.forEach { put(it.id, it) }
    }

    override suspend fun create(contribution: GoalContribution) {
        contributions[contribution.id] = contribution
    }

    override suspend fun getById(id: String): GoalContribution? = contributions[id]

    override fun getForGoal(goalId: String): Flow<List<GoalContribution>> =
        flowOf(contributions.values.filter { it.goalId == goalId })

    override fun getAll(): Flow<List<GoalContribution>> = flowOf(contributions.values.toList())
}

/** In-memory fake of [LedgerEntryRepository] for goals-module unit tests. */
class FakeLedgerEntryRepository(
    initialEntries: List<LedgerEntry> = emptyList(),
) : LedgerEntryRepository {

    private val entries = linkedMapOf<String, LedgerEntry>().apply {
        initialEntries.forEach { put(it.id, it) }
    }

    override suspend fun saveEntry(entry: LedgerEntry) {
        entries[entry.id] = entry
    }

    // Mirrors RoomLedgerEntryRepository: update replaces a *stored* entry. An unknown id
    // matches no row and its postings then violate the ledger_entry_id foreign key, so the
    // real write throws and stores nothing. Pinned by RoomLedgerEntryRepositoryTest.
    override suspend fun update(entry: LedgerEntry) {
        check(entries.containsKey(entry.id)) { "cannot update unknown entry ${entry.id}" }
        entries[entry.id] = entry
    }

    override suspend fun softDelete(id: String) {
        val existing = entries[id] ?: return
        entries[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override suspend fun getById(id: String): LedgerEntry? = entries[id]

    override fun getByAccount(accountId: String): Flow<List<LedgerEntry>> =
        flowOf(entries.values.filter { entry -> entry.postings.any { it.accountId == accountId } })

    override fun getAll(): Flow<List<LedgerEntry>> = flowOf(entries.values.toList())

    override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String): Boolean =
        entries.values.any { it.incomeSourceId == incomeSourceId && it.archivedAt == null }
}

/** In-memory fake of [AccountRepository] for goals-module unit tests. */
class FakeAccountRepository(
    initialAccounts: List<Account> = emptyList(),
) : AccountRepository {

    private val accounts = linkedMapOf<String, Account>().apply {
        initialAccounts.forEach { put(it.id, it) }
    }

    override suspend fun create(account: Account) {
        accounts[account.id] = account
    }

    override suspend fun archive(id: String) {
        val existing = accounts[id] ?: return
        accounts[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override fun getActive(): Flow<List<Account>> =
        flowOf(accounts.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<Account>> = flowOf(accounts.values.toList())

    override suspend fun update(account: Account) {
        if (accounts.containsKey(account.id)) {
            accounts[account.id] = account
        }
    }

    override suspend fun getById(id: String): Account? = accounts[id]
}

/** In-memory fake of [SavingsGoalRepository] for goals-module unit tests. */
class FakeSavingsGoalRepository(
    initialGoals: List<SavingsGoal> = emptyList(),
) : SavingsGoalRepository {

    private val goals = linkedMapOf<String, SavingsGoal>().apply {
        initialGoals.forEach { put(it.id, it) }
    }

    override suspend fun create(goal: SavingsGoal) {
        goals[goal.id] = goal
    }

    override suspend fun update(goal: SavingsGoal) {
        goals[goal.id] = goal
    }

    override suspend fun archive(id: String) {
        val existing = goals[id] ?: return
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        goals[id] = existing.copy(archivedAt = today)
    }

    override suspend fun getById(id: String): SavingsGoal? = goals[id]

    override fun getActive(): Flow<List<SavingsGoal>> =
        flowOf(goals.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<SavingsGoal>> = flowOf(goals.values.toList())
}

/**
 * In-memory fake of [RecurringOccurrenceRepository] for use-case unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeRecurringOccurrenceRepository(
    initialOccurrences: List<RecurringOccurrence> = emptyList(),
) : RecurringOccurrenceRepository {

    private val occurrences = linkedMapOf<String, RecurringOccurrence>().apply {
        initialOccurrences.forEach { put(it.id, it) }
    }

    override suspend fun save(occurrence: RecurringOccurrence) {
        occurrences[occurrence.id] = occurrence
    }

    override suspend fun update(occurrence: RecurringOccurrence) {
        occurrences[occurrence.id] = occurrence
    }

    override suspend fun getById(id: String): RecurringOccurrence? = occurrences[id]

    override fun getByTemplate(templateId: String): Flow<List<RecurringOccurrence>> =
        flowOf(occurrences.values.filter { it.templateId == templateId })

    override fun getAll(): Flow<List<RecurringOccurrence>> = flowOf(occurrences.values.toList())

    override suspend fun findByTemplateAndDate(templateId: String, scheduledDate: LocalDate): RecurringOccurrence? =
        occurrences.values.firstOrNull { it.templateId == templateId && it.scheduledDate == scheduledDate }
}

/**
 * In-memory fake of [RecurringTemplateRepository] for use-case unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeRecurringTemplateRepository(
    initialTemplates: List<RecurringTemplate> = emptyList(),
) : RecurringTemplateRepository {

    private val templates = linkedMapOf<String, RecurringTemplate>().apply {
        initialTemplates.forEach { put(it.id, it) }
    }

    override suspend fun create(template: RecurringTemplate) {
        templates[template.id] = template
    }

    override suspend fun update(template: RecurringTemplate) {
        templates[template.id] = template
    }

    override suspend fun getById(id: String): RecurringTemplate? = templates[id]

    override fun listActive(): Flow<List<RecurringTemplate>> =
        flowOf(templates.values.filter { it.status == RecurringTemplateStatus.ACTIVE })

    override fun getAll(): Flow<List<RecurringTemplate>> = flowOf(templates.values.toList())

    override suspend fun archive(id: String) {
        val existing = templates[id] ?: return
        templates[id] = existing.copy(status = RecurringTemplateStatus.CANCELLED)
    }

    override suspend fun findDueForProcessing(asOfDate: LocalDate): List<RecurringTemplate> =
        templates.values.filter { template ->
            template.status == RecurringTemplateStatus.ACTIVE &&
                (template.nextOccurrence == null || template.nextOccurrence <= asOfDate)
        }

    override suspend fun updateLastOccurrence(
        templateId: String,
        lastOccurrence: LocalDate,
        nextOccurrence: LocalDate?,
        status: RecurringTemplateStatus,
    ) {
        val existing = templates[templateId] ?: return
        templates[templateId] = existing.copy(
            lastOccurrence = lastOccurrence,
            nextOccurrence = nextOccurrence,
            status = status,
        )
    }
}

/** In-memory fake of [CategoryRepository] for reporting-service unit tests. */
class FakeCategoryRepository(
    initialCategories: List<Category> = emptyList(),
) : CategoryRepository {

    private val categories = linkedMapOf<String, Category>().apply {
        initialCategories.forEach { put(it.id, it) }
    }

    override suspend fun create(category: Category) {
        categories[category.id] = category
    }

    override suspend fun createAll(categories: List<Category>) {
        categories.forEach { this.categories[it.id] = it }
    }

    override suspend fun update(category: Category) {
        categories[category.id] = category
    }

    override suspend fun archive(id: String) {
        val existing = categories[id] ?: return
        categories[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override suspend fun getById(id: String): Category? = categories[id]

    override fun getActive(): Flow<List<Category>> =
        flowOf(categories.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<Category>> = flowOf(categories.values.toList())
}
