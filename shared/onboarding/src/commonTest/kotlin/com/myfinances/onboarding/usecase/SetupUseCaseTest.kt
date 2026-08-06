package com.myfinances.onboarding.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.CategoryTreeSeeder
import com.myfinances.ledger.usecase.CreateAccountUseCase
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.onboarding.domain.FirstAccountInput
import com.myfinances.onboarding.domain.FirstAccountType
import com.myfinances.onboarding.domain.toLedgerType
import com.myfinances.onboarding.domain.FirstIncomeSourceInput
import com.myfinances.onboarding.domain.SetupInput
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests for [SetupUseCase], extended incrementally as its steps are implemented — one
 * growing suite rather than a new file per step.
 */
class SetupUseCaseTest {

    private val account = FirstAccountInput(
        id = "account-1",
        name = "Checking",
        accountType = FirstAccountType.BANK,
        currency = CurrencyCode("USD"),
        openingBalance = Money(BigDecimal.ZERO, CurrencyCode("USD")),
        openingDate = LocalDate(2026, 1, 1),
    )

    private fun buildUseCase(
        categoryRepository: FakeCategoryRepository = FakeCategoryRepository(),
        accountRepository: FakeAccountRepository = FakeAccountRepository(),
        incomeSourceRepository: FakeIncomeSourceRepository = FakeIncomeSourceRepository(),
        onboardingStateRepository: FakeOnboardingStateRepository = FakeOnboardingStateRepository(),
    ): SetupUseCase = SetupUseCase(
        categoryTreeSeeder = CategoryTreeSeeder(categoryRepository),
        createAccountUseCase = CreateAccountUseCase(accountRepository),
        accountRepository = accountRepository,
        createIncomeSourceUseCase = CreateIncomeSourceUseCase(incomeSourceRepository),
        incomeSourceRepository = incomeSourceRepository,
        onboardingStateRepository = onboardingStateRepository,
    )

    @Test
    fun `invoke seeds default categories when none exist yet`() = runTest {
        val categoryRepository = FakeCategoryRepository()
        val useCase = buildUseCase(categoryRepository = categoryRepository)

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(1, categoryRepository.createAllCallCount)
    }

    @Test
    fun `invoke does not reseed categories when they already exist`() = runTest {
        val categoryRepository = FakeCategoryRepository(
            initialCategories = listOf(
                com.myfinances.categorization.domain.Category(
                    id = "cat-1",
                    name = "Existing",
                    kind = com.myfinances.categorization.domain.CategoryKind.EXPENSE,
                ),
            ),
        )
        val useCase = buildUseCase(categoryRepository = categoryRepository)

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(0, categoryRepository.createAllCallCount)
    }

    @Test
    fun `invoke creates the first account when it does not exist yet`() = runTest {
        val accountRepository = FakeAccountRepository()
        val useCase = buildUseCase(accountRepository = accountRepository)

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(1, accountRepository.createCallCount)
        assertTrue(accountRepository.getById(account.id) != null)
    }

    @Test
    fun `invoke does not recreate the account on a re-run with the same id`() = runTest {
        val accountRepository = FakeAccountRepository(
            initialAccounts = listOf(
                com.myfinances.ledger.domain.Account(
                    id = account.id,
                    name = account.name,
                    accountType = account.accountType.toLedgerType(),
                    currency = account.currency,
                    openingBalance = account.openingBalance,
                    openingDate = account.openingDate,
                ),
            ),
        )
        val useCase = buildUseCase(accountRepository = accountRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(0, accountRepository.createCallCount)
        assertEquals(SetupResult.Success, result)
    }

    @Test
    fun `invoke persists the base currency when it is valid`() = runTest {
        val onboardingStateRepository = FakeOnboardingStateRepository()
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("EUR")))

        assertEquals(SetupResult.Success, result)
        assertEquals(CurrencyCode("EUR"), onboardingStateRepository.getBaseCurrency())
    }

    @Test
    fun `invoke overwrites a previously persisted base currency on re-run`() = runTest {
        val onboardingStateRepository = FakeOnboardingStateRepository(
            initialBaseCurrency = CurrencyCode("USD"),
        )
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("EUR")))

        assertEquals(CurrencyCode("EUR"), onboardingStateRepository.getBaseCurrency())
    }

    @Test
    fun `invoke fails at BASE_CURRENCY step when the currency is unsupported and persists nothing`() = runTest {
        val onboardingStateRepository = FakeOnboardingStateRepository()
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("XXX")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY), result)
        assertNull(onboardingStateRepository.getBaseCurrency())
        assertFalse(onboardingStateRepository.isSetupComplete())
    }

    @Test
    fun `invoke creates the optional income source when it does not exist yet`() = runTest {
        val incomeSourceRepository = FakeIncomeSourceRepository()
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)
        val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")

        val result = useCase(
            SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
        )

        assertEquals(SetupResult.Success, result)
        assertEquals(1, incomeSourceRepository.createCallCount)
        assertTrue(incomeSourceRepository.getById(incomeSource.id) != null)
    }

    @Test
    fun `invoke does not create an income source when none is provided`() = runTest {
        val incomeSourceRepository = FakeIncomeSourceRepository()
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.Success, result)
        assertEquals(0, incomeSourceRepository.createCallCount)
    }

    @Test
    fun `invoke does not recreate the income source on a re-run with the same id`() = runTest {
        val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")
        val incomeSourceRepository = FakeIncomeSourceRepository(
            initialSources = listOf(
                com.myfinances.sources.domain.IncomeSource(
                    id = incomeSource.id,
                    name = incomeSource.name,
                ),
            ),
        )
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)

        val result = useCase(
            SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
        )

        assertEquals(0, incomeSourceRepository.createCallCount)
        assertEquals(1, incomeSourceRepository.getAll().first().size)
        assertEquals(SetupResult.Success, result)
    }

    @Test
    fun `invoke marks first-run complete only after every prior step succeeds`() = runTest {
        val onboardingStateRepository = FakeOnboardingStateRepository()
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.Success, result)
        assertTrue(onboardingStateRepository.isSetupComplete())
    }

    @Test
    fun `invoke resumes an interrupted run without duplicating prior steps and marks complete exactly once`() =
        runTest {
            val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")
            val categoryRepository = FakeCategoryRepository(
                initialCategories = listOf(
                    com.myfinances.categorization.domain.Category(
                        id = "cat-1",
                        name = "Existing",
                        kind = com.myfinances.categorization.domain.CategoryKind.EXPENSE,
                    ),
                ),
            )
            val accountRepository = FakeAccountRepository(
                initialAccounts = listOf(
                    com.myfinances.ledger.domain.Account(
                        id = account.id,
                        name = account.name,
                        accountType = account.accountType.toLedgerType(),
                        currency = account.currency,
                        openingBalance = account.openingBalance,
                        openingDate = account.openingDate,
                    ),
                ),
            )
            val onboardingStateRepository = FakeOnboardingStateRepository(
                initialBaseCurrency = CurrencyCode("USD"),
                initialSetupComplete = false,
            )
            val incomeSourceRepository = FakeIncomeSourceRepository()
            val useCase = buildUseCase(
                categoryRepository = categoryRepository,
                accountRepository = accountRepository,
                incomeSourceRepository = incomeSourceRepository,
                onboardingStateRepository = onboardingStateRepository,
            )

            val result = useCase(
                SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
            )

            assertEquals(SetupResult.Success, result)
            assertEquals(0, categoryRepository.createAllCallCount)
            assertEquals(0, accountRepository.createCallCount)
            assertEquals(1, incomeSourceRepository.createCallCount)
            assertTrue(onboardingStateRepository.isSetupComplete())
        }

    @Test
    fun `invoke fails at CATEGORY_SEED step and carries the thrown cause when seeding throws`() = runTest {
        val failure = IllegalStateException("category seed boom")
        val categoryRepository = FakeCategoryRepository(throwOnCreateAll = failure)
        val useCase = buildUseCase(categoryRepository = categoryRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.CATEGORY_SEED, failure), result)
    }

    @Test
    fun `invoke fails at ACCOUNT step and carries the thrown cause when account creation throws`() = runTest {
        val failure = IllegalStateException("account create boom")
        val accountRepository = FakeAccountRepository(throwOnCreate = failure)
        val useCase = buildUseCase(accountRepository = accountRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.ACCOUNT, failure), result)
    }

    @Test
    fun `invoke fails at BASE_CURRENCY step and carries the thrown cause when persisting throws`() = runTest {
        val failure = IllegalStateException("persist boom")
        val onboardingStateRepository = FakeOnboardingStateRepository(throwOnPersistBaseCurrency = failure)
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY, failure), result)
    }

    @Test
    fun `invoke fails at INCOME_SOURCE step and carries the thrown cause when income source creation throws`() =
        runTest {
            val failure = IllegalStateException("income source create boom")
            val incomeSourceRepository = FakeIncomeSourceRepository(throwOnCreate = failure)
            val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)
            val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")

            val result = useCase(
                SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
            )

            assertEquals(SetupResult.FailedAt(SetupResult.Step.INCOME_SOURCE, failure), result)
        }

    @Test
    fun `invoke re-run after setup already complete remains idempotent across every step`() = runTest {
        val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")
        val categoryRepository = FakeCategoryRepository(
            initialCategories = listOf(
                com.myfinances.categorization.domain.Category(
                    id = "cat-1",
                    name = "Existing",
                    kind = com.myfinances.categorization.domain.CategoryKind.EXPENSE,
                ),
            ),
        )
        val accountRepository = FakeAccountRepository(
            initialAccounts = listOf(
                com.myfinances.ledger.domain.Account(
                    id = account.id,
                    name = account.name,
                    accountType = account.accountType.toLedgerType(),
                    currency = account.currency,
                    openingBalance = account.openingBalance,
                    openingDate = account.openingDate,
                ),
            ),
        )
        val incomeSourceRepository = FakeIncomeSourceRepository(
            initialSources = listOf(
                com.myfinances.sources.domain.IncomeSource(
                    id = incomeSource.id,
                    name = incomeSource.name,
                ),
            ),
        )
        val onboardingStateRepository = FakeOnboardingStateRepository(
            initialBaseCurrency = CurrencyCode("USD"),
            initialSetupComplete = true,
        )
        val useCase = buildUseCase(
            categoryRepository = categoryRepository,
            accountRepository = accountRepository,
            incomeSourceRepository = incomeSourceRepository,
            onboardingStateRepository = onboardingStateRepository,
        )

        val result = useCase(
            SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
        )

        assertEquals(SetupResult.Success, result)
        assertEquals(0, categoryRepository.createAllCallCount)
        assertEquals(0, accountRepository.createCallCount)
        assertEquals(0, incomeSourceRepository.createCallCount)
        assertTrue(onboardingStateRepository.isSetupComplete())
    }

    @Test
    fun `a re-run with a corrected name updates the account instead of adding a second one`() = runTest {
        // The defect this pins: the account step recognises a prior attempt's work
        // by id. If it merely SKIPPED when the id was already present, a user who
        // corrected a typo before retrying would land on "all done" over the old
        // value, with nothing telling them the edit went nowhere.
        val accountRepository = FakeAccountRepository()
        val useCase = buildUseCase(accountRepository = accountRepository)
        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        val corrected = account.copy(name = "Cuenta corregida")
        useCase(SetupInput(account = corrected, baseCurrency = CurrencyCode("USD")))

        assertEquals(1, accountRepository.createCallCount, "a retry must not insert a second account")
        assertEquals("Cuenta corregida", accountRepository.getById(account.id)?.name)
        assertEquals(1, accountRepository.getAll().first().size)
    }

    @Test
    fun `a retry renames the income source rather than leaving the old name`() = runTest {
        val incomeSourceRepository = FakeIncomeSourceRepository()
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)
        val source = FirstIncomeSourceInput(id = FirstIncomeSourceInput.idFor(account.id), name = "Sueldo")
        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = source))

        useCase(
            SetupInput(
                account = account,
                baseCurrency = CurrencyCode("USD"),
                incomeSource = source.copy(name = "Sueldo neto"),
            ),
        )

        assertEquals("Sueldo neto", incomeSourceRepository.getById(FirstIncomeSourceInput.idFor(account.id))?.name)
    }

    @Test
    fun `a retry updates the income source's icon color and context flag too`() = runTest {
        // Same defect class as the rename test above, for the three fields
        // `FuenteIngresoEdit.dc.html` added: a name-only comparison would find the
        // row, see nothing to change, and leave the user's edit invisible.
        val incomeSourceRepository = FakeIncomeSourceRepository()
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)
        val source = FirstIncomeSourceInput(
            id = FirstIncomeSourceInput.idFor(account.id),
            name = "Sueldo",
            isSeparateContext = false,
            icon = "money",
            color = "green",
        )
        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = source))

        useCase(
            SetupInput(
                account = account,
                baseCurrency = CurrencyCode("USD"),
                incomeSource = source.copy(isSeparateContext = true, icon = "handshake", color = "blue"),
            ),
        )

        val stored = incomeSourceRepository.getById(FirstIncomeSourceInput.idFor(account.id))
        assertEquals("handshake", stored?.icon)
        assertEquals("blue", stored?.color)
        assertTrue(stored?.isSeparateContext == true)
    }

    @Test
    fun `clearing the income source on a re-run archives the one already created`() = runTest {
        // The third arm of step 4, and the one that misleads: create and rename were
        // covered, removal was not. Without it the user clears the field, submits,
        // and lands on "all done" over an income source they just deleted.
        //
        // Archived, not deleted — the soft-delete rule covers anything history can
        // reference, and an income source is referenced by entries.
        val incomeSourceRepository = FakeIncomeSourceRepository()
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)
        val source = FirstIncomeSourceInput(
            id = FirstIncomeSourceInput.idFor(account.id),
            name = "Sueldo",
        )
        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = source))

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = null))

        assertNull(
            incomeSourceRepository.getActive().first().firstOrNull(),
            "an income source the user cleared must not survive the retry",
        )
        assertNotNull(
            incomeSourceRepository.getById(source.id),
            "it is archived, not erased — history can reference it",
        )
    }

    @Test
    fun `invoke fails at COMPLETION and carries the cause when marking complete throws`() = runTest {
        // The missing fifth failure test, and the reason nobody noticed the missing
        // fifth guard. Unhandled, this write escaped the use case into a bare
        // `viewModelScope.launch` and took the app down on the last screen of
        // first-run setup — with everything the user asked for already saved.
        val boom = IllegalStateException("disk full")
        val useCase = buildUseCase(
            onboardingStateRepository = FakeOnboardingStateRepository(throwOnMarkComplete = boom),
        )

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.COMPLETION, boom), result)
    }

    @Test
    fun `re-adding a cleared income source brings it back rather than leaving it archived`() = runTest {
        // The fourth arm, and the one that shipped broken: the previous test covered
        // archiving and stopped there. `getById` returns archived rows and
        // `copy(name = ...)` preserves `archivedAt`, so re-typing the SAME name found
        // the row, matched on name, changed nothing, and left the user on "all done"
        // over a source that never came back.
        val incomeSourceRepository = FakeIncomeSourceRepository()
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)
        val source = FirstIncomeSourceInput(
            id = FirstIncomeSourceInput.idFor(account.id),
            name = "Sueldo",
        )
        val withSource = SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = source)
        useCase(withSource)
        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = null))

        useCase(withSource)

        assertEquals(
            "Sueldo",
            incomeSourceRepository.getActive().first().singleOrNull()?.name,
            "re-adding must un-archive, not silently leave it hidden",
        )
    }

    @Test
    fun `a re-run preserves the fields the first-run input knows nothing about`() = runTest {
        // The outcome, not the mechanism. The idempotency test above counts
        // `createCallCount == 0`, which is satisfied by an update that quietly
        // rewrites the row — and that is exactly how the defect this pins shipped:
        // the account step rebuilt `Account` from scratch, resetting fields
        // `FirstAccountInput` does not carry. One of them is `archivedAt`, so a
        // re-run UN-ARCHIVED a soft-deleted account.
        //
        // `v2BankInstitutionId` stands in for "a field this input still knows
        // nothing about" — `alertEnabled`/`minimumBalance`/`warningThresholdRatio`
        // used to be in that set too, until `AccountEdit.dc.html` turned out to ask
        // for them at first-run creation as well; they are onboarding-owned fields
        // now; ROUND-TRIPPING them is covered by the balance-alert tests below.
        val archived = Instant.parse("2026-03-01T10:00:00Z")
        val accountRepository = FakeAccountRepository(
            initialAccounts = listOf(
                com.myfinances.ledger.domain.Account(
                    id = account.id,
                    name = account.name,
                    accountType = account.accountType.toLedgerType(),
                    currency = account.currency,
                    openingBalance = account.openingBalance,
                    openingDate = account.openingDate,
                    archivedAt = archived,
                    v2BankInstitutionId = "pre-existing-bank-link",
                ),
            ),
        )
        val useCase = buildUseCase(accountRepository = accountRepository)

        useCase(SetupInput(account = account.copy(name = "Renombrada"), baseCurrency = CurrencyCode("USD")))

        val stored = accountRepository.getById(account.id)
        assertEquals("Renombrada", stored?.name, "the edit still has to land")
        assertEquals(archived, stored?.archivedAt, "a re-run must not resurrect an archived account")
        assertEquals(
            "pre-existing-bank-link",
            stored?.v2BankInstitutionId,
            "a field the wizard never asked about must survive",
        )
    }

    @Test
    fun `balance-alert fields the form sets round-trip through account creation`() = runTest {
        // The other half of the field list above: these three used to be exactly
        // what this file's neighbour test proved DIDN'T round-trip (onboarding never
        // asked, so it never carried them). Now the wizard does ask, and this pins
        // that the answer actually reaches the stored account.
        val accountRepository = FakeAccountRepository()
        val useCase = buildUseCase(accountRepository = accountRepository)

        useCase(
            SetupInput(
                account = account.copy(
                    minimumBalance = Money(BigDecimal.fromInt(50), account.currency),
                    alertEnabled = true,
                    warningThresholdRatio = 1.5,
                ),
                baseCurrency = CurrencyCode("USD"),
            ),
        )

        val stored = accountRepository.getById(account.id)
        assertEquals(Money(BigDecimal.fromInt(50), account.currency), stored?.minimumBalance)
        assertTrue(stored?.alertEnabled == true)
        assertEquals(1.5, stored?.warningThresholdRatio)
    }

    @Test
    fun `an unset warning threshold falls back to the account entity's own default`() = runTest {
        // `FirstAccountInput.warningThresholdRatio` is nullable so a form that never
        // touched the stepper does not have to restate `Account`'s own default —
        // this is what proves the fallback actually fires rather than persisting null
        // or crashing on it.
        val accountRepository = FakeAccountRepository()
        val useCase = buildUseCase(accountRepository = accountRepository)

        useCase(SetupInput(account = account.copy(warningThresholdRatio = null), baseCurrency = CurrencyCode("USD")))

        val stored = accountRepository.getById(account.id)
        assertEquals(com.myfinances.ledger.domain.Account.DEFAULT_WARNING_THRESHOLD_RATIO, stored?.warningThresholdRatio)
    }
}
