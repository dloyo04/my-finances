package com.nomoney.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.*
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.reporting.usecase.GetDashboardHomeUseCase
import com.nomoney.reporting.usecase.CalculateNetWorthUseCase
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.exchange.domain.ExchangeRateQuote
import com.nomoney.ledger.repository.DebtRecord
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LinkedDebtMovement
import kotlinx.coroutines.flow.flowOf
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.test.runTest
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class DebtReportingIntegrationTest {
    private val usd = CurrencyCode("USD")
    private val date = LocalDate(2026, 1, 1)
    private fun money(value: String) = Money(BigDecimal.parseString(value), usd)
    private fun commitment(id: String, direction: DebtDirection) = DebtCommitment(id, direction, "Person", money("100"))
    private fun movement(id: String, commitment: String, kind: DebtMovementKind, value: String) =
        DebtMovement(id, commitment, id, kind, money(value), money(value))
    private fun entry(id: String, value: String) = LedgerEntry(
        id = id, entryType = if (value.startsWith("-")) EntryType.EXPENSE else EntryType.INCOME,
        postings = listOf(Posting("$id-p", id, "a", BigDecimal.parseString(value), usd)),
        occurredAt = Instant.parse("2026-01-01T00:00:00Z"), recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
    )
    private val account = Account("a", "Cash", AccountType.BANK, usd, money("0"), LocalDate(2025, 1, 1))
    private fun amount(expected: String, actual: Money) = assertEquals(0, actual.amount.compareTo(BigDecimal.parseString(expected)))

    @Test fun `linked principal is not ordinary income or expense but remains cash`() {
        val entries = listOf(entry("delivery", "40"), entry("repayment", "-10"), entry("salary", "20"))
        val links = setOf("delivery", "repayment")
        val dashboard = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository())
            .summarize(listOf(account), entries, date, date, usd, linkedEntryIds = links)
        val pnl = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
            .summarize(entries, emptyList(), date, date, usd, linkedEntryIds = links)
        amount("20", dashboard.totalIncome); amount("0", dashboard.totalExpenses)
        amount("50", dashboard.totalBalance); amount("50", dashboard.cashFlow)
        amount("20", pnl.totalIncome); amount("0", pnl.totalExpenses)
    }

    @Test fun `positions distinguish both directions and overpayment without converting`() {
        val owe = commitment("owe", DebtDirection.OWE)
        val owed = commitment("owed", DebtDirection.OWED_TO_ME)
        val movements = listOf(movement("a1", "owe", DebtMovementKind.DELIVERY, "40"),
            movement("a2", "owe", DebtMovementKind.REPAYMENT, "10"),
            movement("b1", "owed", DebtMovementKind.DELIVERY, "40"),
            movement("b2", "owed", DebtMovementKind.REPAYMENT, "50"))
        val result = DebtPositionService().summarize(listOf(owe, owed), movements)
        amount("30", result.getValue(usd).payables)
        amount("0", result.getValue(usd).receivables)
        amount("10", result.getValue(usd).payableCredits)
        amount("0", result.getValue(usd).receivableCredits)
    }

    @Test fun `net worth keeps cash and offsets delivered debt only once`() {
        val entries = listOf(entry("delivery", "40"), entry("repayment", "-10"))
        val movements = listOf(movement("delivery", "owe", DebtMovementKind.DELIVERY, "40"), movement("repayment", "owe", DebtMovementKind.REPAYMENT, "10"))
        val result = NetWorthService().compute(listOf(account), entries, emptyList(), "source", date,
            commitments = listOf(commitment("owe", DebtDirection.OWE)), movements = movements)
        amount("30", result.cashTotal)
        amount("0", result.total)
        amount("30", result.debtPositions.getValue(usd).payables)
    }

    @Test fun `archived linked movements do not affect position or cash`() {
        val entries = listOf(entry("delivery", "40").copy(archivedAt = Instant.parse("2026-01-02T00:00:00Z")))
        val movements = listOf(movement("delivery", "owe", DebtMovementKind.DELIVERY, "40"))
        val result = NetWorthService().compute(listOf(account), entries, emptyList(), "source", date,
            commitments = listOf(commitment("owe", DebtDirection.OWE)), movements = movements)
        amount("0", result.cashTotal); amount("0", result.total)
        amount("0", result.debtPositions.getValue(usd).payables)
    }

    @Test fun `opposite credit direction is receivable and foreign positions remain separate`() {
        val eur = CurrencyCode("EUR")
        val foreign = DebtCommitment("foreign", DebtDirection.OWED_TO_ME, "Person", Money(BigDecimal.parseString("100"), eur))
        val events = listOf(movement("a", "owe", DebtMovementKind.DELIVERY, "40"), movement("b", "owe", DebtMovementKind.REPAYMENT, "50"),
            DebtMovement("c", "foreign", "c", DebtMovementKind.DELIVERY, Money(BigDecimal.parseString("20"), eur), Money(BigDecimal.parseString("20"), eur)))
        val totals = DebtPositionService().summarize(listOf(commitment("owe", DebtDirection.OWE), foreign), events)
        amount("10", totals.getValue(usd).receivableCredits)
        amount("20", totals.getValue(eur).receivables)
    }

    @Test fun `legacy debt markers retain default reporting behavior`() {
        val debt = entry("legacy", "40").copy(debtInfo = DebtInfo(DebtDirection.OWE, "Person", DebtStatus.OPEN, null))
        val dashboard = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository()).summarize(listOf(account), listOf(debt), date, date, usd)
        val pnl = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository()).summarize(listOf(debt), emptyList(), date, date, usd)
        val net = NetWorthService().compute(listOf(account), listOf(debt), emptyList(), "source", date)
        amount("40", dashboard.totalIncome); amount("0", pnl.totalIncome); amount("0", net.total)
    }

    @Test fun `public reporting wrappers propagate explicit links`() = runTest {
        val entries = listOf(entry("delivery", "40"), entry("ordinary", "20"))
        val dashboard = DashboardService(FakeAccountRepository(listOf(account)), FakeLedgerEntryRepository(entries))
            .getDashboardSummary(date, date, usd, setOf("delivery"))
        val pnl = ProfitAndLossService(FakeLedgerEntryRepository(entries), FakeCategoryRepository())
            .getProfitAndLoss(date, date, usd, setOf("delivery"))
        amount("20", dashboard.totalIncome); amount("60", dashboard.totalBalance)
        amount("20", pnl.totalIncome)
    }

    @Test fun `home and net worth wrappers forward supplied links`() = runTest {
        val entries = listOf(entry("delivery", "40"))
        val accounts = FakeAccountRepository(listOf(account))
        val ledger = FakeLedgerEntryRepository(entries)
        val categories = FakeCategoryRepository()
        val home = GetDashboardHomeUseCase(accounts, ledger, categories, BaseCurrencyConfig(usd),
            DashboardService(accounts, ledger), ProfitAndLossService(ledger, categories))
            .invoke(date, date, setOf("delivery"))
        amount("0", home.summary.totalIncome); amount("40", home.summary.totalBalance)
        val quotes = object : ExchangeRateQuoteRepository {
            override suspend fun upsert(quote: ExchangeRateQuote) = error("not used")
            override fun getQuotesForSource(sourceId: String) = flowOf(emptyList<ExchangeRateQuote>())
            override fun getAllQuotes() = flowOf(emptyList<ExchangeRateQuote>())
        }
        val result = CalculateNetWorthUseCase(accounts, ledger, quotes)("source", date,
            commitments = listOf(commitment("owe", DebtDirection.OWE)),
            movements = listOf(movement("delivery", "owe", DebtMovementKind.DELIVERY, "40")))
        amount("40", result.cashTotal); amount("0", result.total)
    }

    @Test fun `net worth leaves foreign positions separate without conversion`() {
        val eur = CurrencyCode("EUR")
        val foreign = DebtCommitment("foreign", DebtDirection.OWED_TO_ME, "Person", Money(BigDecimal.parseString("100"), eur))
        val movement = DebtMovement("foreign-m", "foreign", "foreign-entry", DebtMovementKind.DELIVERY,
            Money(BigDecimal.parseString("20"), eur), Money(BigDecimal.parseString("20"), eur))
        val linked = entry("foreign-entry", "-20").copy(postings = listOf(Posting("p", "foreign-entry", "foreign-account", BigDecimal.parseString("-20"), eur)))
        val result = NetWorthService().compute(listOf(account), listOf(linked), emptyList(), "source", date,
            commitments = listOf(foreign), movements = listOf(movement))
        amount("0", result.total); amount("20", result.debtPositions.getValue(eur).receivables)
    }

    @Test fun `missing linked entry is rejected`() {
        val events = listOf(movement("missing", "owe", DebtMovementKind.DELIVERY, "40"))
        assertFailsWith<IllegalArgumentException> {
            NetWorthService().compute(listOf(account), emptyList(), emptyList(), "source", date,
                commitments = listOf(commitment("owe", DebtDirection.OWE)), movements = events)
        }
    }

    @Test fun `future linked entries do not affect current positions or cash`() {
        val future = entry("delivery", "40").copy(occurredAt = Instant.parse("2026-02-01T00:00:00Z"))
        val events = listOf(movement("delivery", "owe", DebtMovementKind.DELIVERY, "40"))
        val result = NetWorthService().compute(listOf(account), listOf(future), emptyList(), "source", date,
            commitments = listOf(commitment("owe", DebtDirection.OWE)), movements = events)
        amount("0", result.cashTotal); amount("0", result.total); amount("0", result.debtPositions.getValue(usd).payables)
    }

    @Test fun `promise alone does not change cash or create a debt position`() {
        val result = DebtPositionService().summarize(listOf(commitment("a", DebtDirection.OWE)), emptyList())
        amount("0", result.getValue(usd).payables)
        val dashboard = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository())
            .summarize(listOf(account), emptyList(), date, date, usd)
        amount("0", dashboard.totalBalance)
    }

    @Test fun `home and net worth resolve live debt repository without explicit parameters`() = runTest {
        val entries = listOf(entry("delivery", "40"), entry("ordinary", "20"))
        val accounts = FakeAccountRepository(listOf(account))
        val ledger = FakeLedgerEntryRepository(entries)
        val categories = FakeCategoryRepository()
        val liveDebts = object : DebtRepository {
            override fun observe(profileId: String?) = flowOf(
                listOf(
                    DebtRecord(
                        profileId = account.profileId,
                        commitment = commitment("owe", DebtDirection.OWE),
                        links = listOf(
                            LinkedDebtMovement(
                                movement = movement("delivery", "owe", DebtMovementKind.DELIVERY, "40"),
                                accountId = account.id,
                                occurredAt = Instant.parse("2026-01-01T00:00:00Z"),
                                revision = 1L,
                            ),
                        ),
                    ),
                ),
            )
            override suspend fun hasCommitments() = true
            override suspend fun create(profileId: String, commitment: DebtCommitment) = error("not used")
            override suspend fun saveMovement(
                profileId: String,
                movement: DebtMovement,
                accountId: String,
                occurredAt: Instant,
                expectedRevision: Long?,
            ) = error("not used")
        }
        val home = GetDashboardHomeUseCase(
            accountRepository = accounts,
            ledgerEntryRepository = ledger,
            categoryRepository = categories,
            baseCurrencyConfig = BaseCurrencyConfig(usd),
            dashboardService = DashboardService(accounts, ledger),
            profitAndLossService = ProfitAndLossService(ledger, categories),
            debtRepository = liveDebts,
        ).invoke(date, date)
        amount("20", home.summary.totalIncome)
        amount("60", home.summary.totalBalance)

        val quotes = object : ExchangeRateQuoteRepository {
            override suspend fun upsert(quote: ExchangeRateQuote) = error("not used")
            override fun getQuotesForSource(sourceId: String) = flowOf(emptyList<ExchangeRateQuote>())
            override fun getAllQuotes() = flowOf(emptyList<ExchangeRateQuote>())
        }
        val netWorth = CalculateNetWorthUseCase(
            accountRepository = accounts,
            ledgerEntryRepository = ledger,
            exchangeRateQuoteRepository = quotes,
            debtRepository = liveDebts,
        ).invoke("source", date)
        amount("60", netWorth.cashTotal)
        amount("20", netWorth.total)
        amount("40", netWorth.debtPositions.getValue(usd).payables)
    }
}
