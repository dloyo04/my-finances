package com.nomoney.android.planning

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.feature.recurring.DetectedSubscription
import com.nomoney.feature.recurring.DetectedSubscriptionsLoader
import com.nomoney.goals.repository.GoalContributionRepository
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.recurring.domain.EntryDirection
import com.nomoney.recurring.domain.RecurringFrequency
import com.nomoney.recurring.domain.RecurringTemplateStatus
import com.nomoney.recurring.repository.RecurringTemplateRepository
import com.nomoney.reporting.domain.BalanceForecast
import com.nomoney.reporting.domain.BalanceForecastLoader
import com.nomoney.reporting.domain.ScheduledCashFlow
import com.nomoney.reporting.domain.SubscriptionCountLoader
import com.nomoney.reporting.domain.SubscriptionDetector
import com.nomoney.reporting.domain.forecastBalance
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * Composition-root adapter that computes 7/15/30-day balance forecasts (including
 * scheduled expenses, scheduled income, and funded reserves from budgets & goals)
 * and detects unconfirmed recurring subscriptions for the active profile.
 */
class PlanningInsightsLoader(
    private val activeProfileConfig: ActiveProfileConfig,
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val balanceService: BalanceService,
    private val recurringTemplateRepository: RecurringTemplateRepository,
    private val budgetRepository: BudgetRepository,
    private val savingsGoalRepository: SavingsGoalRepository,
    private val goalContributionRepository: GoalContributionRepository,
) : BalanceForecastLoader, SubscriptionCountLoader, DetectedSubscriptionsLoader {

    override suspend fun invoke(currency: CurrencyCode, today: LocalDate): BalanceForecast? {
        val profileId = activeProfileConfig.activeProfileId
        val allAccounts = accountRepository.getActive().first()
            .filter { account ->
                account.currency == currency &&
                    (profileId == null || account.profileId == profileId)
            }
        if (allAccounts.isEmpty()) return null

        val allEntries = ledgerEntryRepository.getAll().first()
        val postings = allEntries.flatMap { entry ->
            entry.postings.map { posting ->
                PostingWithArchiveFlag(
                    posting = posting,
                    entryIsArchived = entry.archivedAt != null,
                )
            }
        }
        val openingAmount = allAccounts.fold(BigDecimal.ZERO) { acc, account ->
            acc + balanceService.calculateBalance(account, postings).amount
        }
        val opening = Money(openingAmount, currency)

        val horizon = today + DatePeriod(days = 30)
        val pending = mutableListOf<ScheduledCashFlow>()
        val templates = recurringTemplateRepository.getAll().first()
            .filter { it.status == RecurringTemplateStatus.ACTIVE && it.amount.currency == currency }
        for (template in templates) {
            var cursor = template.nextOccurrence ?: template.startDate
            while (cursor < today) {
                cursor = advanceDate(cursor, template.frequency)
            }
            while (cursor <= horizon) {
                val endDate = template.endDate
                if (endDate != null && cursor > endDate) break
                val signedAmount = when (template.direction) {
                    EntryDirection.EXPENSE -> Money(template.amount.amount.negate(), currency)
                    EntryDirection.INCOME -> template.amount
                }
                pending += ScheduledCashFlow(due = cursor, delta = signedAmount)
                cursor = advanceDate(cursor, template.frequency)
            }
        }

        val reserves = mutableMapOf<String, Money>()
        val monthStart = LocalDate(today.year, today.monthNumber, 1)
        val budgets = budgetRepository.getForMonth(monthStart).first()
            .filter { it.limit.currency == currency && it.limit.amount > BigDecimal.ZERO }
        for (budget in budgets) {
            reserves["budget:${budget.id}"] = budget.limit
        }

        val goals = savingsGoalRepository.getActive().first()
            .filter { it.targetAmount.currency == currency }
        for (goal in goals) {
            val contributed = goalContributionRepository.getForGoal(goal.id).first()
                .filter { it.delta.currency == currency }
                .fold(BigDecimal.ZERO) { acc, item -> acc + item.delta.amount }
            if (contributed > BigDecimal.ZERO) {
                reserves["goal:${goal.id}"] = Money(contributed, currency)
            }
        }

        return forecastBalance(
            today = today,
            opening = opening,
            pending = pending,
            reserves = reserves,
        )
    }

    override suspend fun count(): Int = load().size

    override suspend fun load(): List<DetectedSubscription> {
        val profileId = activeProfileConfig.activeProfileId ?: return emptyList()
        val accounts = accountRepository.getActive().first()
        val entries = ledgerEntryRepository.getAll().first()
        val existingNames = recurringTemplateRepository.getAll().first()
            .filter { it.status != RecurringTemplateStatus.CANCELLED }
            .map { it.name.trim().lowercase() }
            .toSet()

        return SubscriptionDetector.detect(
            profileId = profileId,
            accounts = accounts,
            entries = entries,
        ).filterNot { suggestion ->
            suggestion.payee.trim().lowercase() in existingNames
        }.map { suggestion ->
            DetectedSubscription(
                payee = suggestion.payee,
                amount = suggestion.amount,
                entryCount = suggestion.entryIds.size,
            )
        }
    }

    private fun advanceDate(date: LocalDate, frequency: RecurringFrequency): LocalDate = when (frequency) {
        RecurringFrequency.DAILY -> date + DatePeriod(days = 1)
        RecurringFrequency.WEEKLY -> date + DatePeriod(days = 7)
        RecurringFrequency.BIWEEKLY -> date + DatePeriod(days = 14)
        RecurringFrequency.MONTHLY -> date + DatePeriod(months = 1)
        RecurringFrequency.QUARTERLY -> date + DatePeriod(months = 3)
        RecurringFrequency.SEMIANNUAL -> date + DatePeriod(months = 6)
        RecurringFrequency.ANNUAL -> date + DatePeriod(years = 1)
    }
}
