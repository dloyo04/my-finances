package com.myfinances.reporting.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.EntryForm
import com.myfinances.reporting.domain.FakeAccountRepository
import com.myfinances.reporting.domain.FakeCategoryRepository
import com.myfinances.reporting.domain.FakeIncomeSourceRepository
import com.myfinances.reporting.domain.FakeLedgerEntryRepository
import com.myfinances.sources.domain.IncomeSource
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class GetEntryFormUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val archivedAt = Instant.parse("2026-01-06T00:00:00Z")
    private val occurredAt = Instant.parse("2026-01-05T00:00:00Z")

    private fun decimal(value: String) = BigDecimal.parseString(value)

    private fun account(
        id: String,
        name: String,
        currency: CurrencyCode = usd,
        opening: String = "0",
        archived: Boolean = false,
    ) = Account(
        id = id,
        name = name,
        accountType = AccountType.BANK,
        currency = currency,
        openingBalance = Money(decimal(opening), currency),
        openingDate = LocalDate(2025, 1, 1),
        archivedAt = if (archived) archivedAt else null,
    )

    private fun category(
        id: String,
        name: String,
        parentId: String? = null,
        kind: CategoryKind = CategoryKind.EXPENSE,
        archived: Boolean = false,
    ) = Category(
        id = id,
        name = name,
        parentId = parentId,
        kind = kind,
        icon = "icon-$id",
        color = "#112233",
        archivedAt = if (archived) archivedAt else null,
    )

    private fun source(
        id: String,
        name: String,
        separate: Boolean = false,
        archived: Boolean = false,
    ) = IncomeSource(
        id = id,
        name = name,
        isSeparateContext = separate,
        archivedAt = if (archived) archivedAt else null,
    )

    private fun expense(
        id: String,
        accountId: String,
        amount: String = "-20",
        categoryId: String? = null,
        incomeSourceId: String? = null,
        allocations: List<CategoryAllocation> = emptyList(),
        archived: Boolean = false,
        debtInfo: DebtInfo? = null,
    ) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        categoryId = categoryId,
        incomeSourceId = incomeSourceId,
        categoryAllocations = allocations,
        postings = listOf(
            Posting(id = "$id-p", ledgerEntryId = id, accountId = accountId, amount = decimal(amount), currency = usd),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
        archivedAt = if (archived) archivedAt else null,
        debtInfo = debtInfo,
    )

    private fun transfer(id: String, fromId: String, toId: String) = LedgerEntry(
        id = id,
        entryType = EntryType.TRANSFER,
        postings = listOf(
            Posting(id = "$id-out", ledgerEntryId = id, accountId = fromId, amount = decimal("-50"), currency = usd),
            Posting(id = "$id-in", ledgerEntryId = id, accountId = toId, amount = decimal("50"), currency = usd),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
    )

    private fun useCase(
        accounts: List<Account> = emptyList(),
        categories: List<Category> = emptyList(),
        sources: List<IncomeSource> = emptyList(),
        entries: List<LedgerEntry> = emptyList(),
    ) = GetEntryFormUseCase(
        ledgerEntryRepository = FakeLedgerEntryRepository(entries),
        accountRepository = FakeAccountRepository(accounts),
        categoryRepository = FakeCategoryRepository(categories),
        incomeSourceRepository = FakeIncomeSourceRepository(sources),
    )

    private suspend fun GetEntryFormUseCase.create(): EntryForm {
        val form = this(null)
        assertNotNull(form)
        return form
    }

    private suspend fun GetEntryFormUseCase.edit(entryId: String): EntryForm {
        val form = this(entryId)
        assertNotNull(form)
        return form
    }

    // --- create mode ---

    @Test
    fun `a new entry form carries no entry`() = runTest {
        val form = useCase(accounts = listOf(account("a1", "Zinli"))).create()

        assertNull(form.entry)
    }

    @Test
    fun `a new entry form offers only active accounts categories and sources`() = runTest {
        val form = useCase(
            accounts = listOf(account("a1", "Zinli"), account("a2", "Vieja", archived = true)),
            categories = listOf(category("c1", "Comida"), category("c2", "Vieja", archived = true)),
            sources = listOf(source("s1", "Negocio"), source("s2", "Vieja", archived = true)),
        ).create()

        assertEquals(listOf("a1"), form.accounts.map { it.id })
        assertEquals(listOf("c1"), form.categories.map { it.id })
        assertEquals(listOf("s1"), form.sources.map { it.id })
    }

    @Test
    fun `a new entry form is still returned when nothing exists yet`() = runTest {
        val form = useCase().create()

        assertTrue(form.accounts.isEmpty())
        assertTrue(form.categories.isEmpty())
        assertTrue(form.sources.isEmpty())
    }

    // --- balances ---

    @Test
    fun `an account option carries its currency and derived balance`() = runTest {
        val form = useCase(
            accounts = listOf(account("a1", "Efectivo", opening = "100", currency = usd)),
            entries = listOf(expense("e1", "a1", amount = "-20")),
        ).create()

        val option = form.accounts.single()
        assertEquals(usd, option.currency)
        assertEquals(usd, option.balance.currency)
        assertEquals(0, decimal("80").compareTo(option.balance.amount))
    }

    @Test
    fun `balances are computed per account in their own currency`() = runTest {
        val form = useCase(
            accounts = listOf(
                account("a1", "Efectivo", opening = "100", currency = usd),
                account("a2", "Mercantil", opening = "5000", currency = ves),
            ),
            entries = listOf(expense("e1", "a1", amount = "-20")),
        ).create()

        val byId = form.accounts.associateBy { it.id }
        assertEquals(0, decimal("80").compareTo(byId.getValue("a1").balance.amount))
        assertEquals(0, decimal("5000").compareTo(byId.getValue("a2").balance.amount))
        assertEquals(ves, byId.getValue("a2").balance.currency)
    }

    @Test
    fun `a deleted entry does not count towards the balance`() = runTest {
        val form = useCase(
            accounts = listOf(account("a1", "Efectivo", opening = "100")),
            entries = listOf(
                expense("e1", "a1", amount = "-20"),
                expense("e2", "a1", amount = "-30", archived = true),
            ),
        ).create()

        assertEquals(0, decimal("80").compareTo(form.accounts.single().balance.amount))
    }

    @Test
    fun `a debt entry still counts towards the balance because the money really moved`() = runTest {
        val debt = DebtInfo(DebtDirection.OWE, "Maria", DebtStatus.OPEN, settledAt = null)
        val form = useCase(
            accounts = listOf(account("a1", "Efectivo", opening = "100")),
            entries = listOf(expense("e1", "a1", amount = "-40", debtInfo = debt)),
        ).create()

        assertEquals(0, decimal("60").compareTo(form.accounts.single().balance.amount))
    }

    @Test
    fun `a transfer moves the balance of both its accounts`() = runTest {
        val form = useCase(
            accounts = listOf(
                account("a1", "Efectivo", opening = "320"),
                account("a2", "Zinli", opening = "10"),
            ),
            entries = listOf(transfer("t1", fromId = "a1", toId = "a2")),
        ).create()

        val byId = form.accounts.associateBy { it.id }
        assertEquals(0, decimal("270").compareTo(byId.getValue("a1").balance.amount))
        assertEquals(0, decimal("60").compareTo(byId.getValue("a2").balance.amount))
    }

    // --- option mapping ---

    @Test
    fun `a subcategory option carries its parent name`() = runTest {
        val form = useCase(
            categories = listOf(
                category("c1", "Alimentacion"),
                category("c2", "Supermercado", parentId = "c1"),
            ),
        ).create()

        val byId = form.categories.associateBy { it.id }
        assertNull(byId.getValue("c1").parentName)
        assertEquals("Alimentacion", byId.getValue("c2").parentName)
    }

    @Test
    fun `a subcategory still shows its parent name when the parent was archived`() = runTest {
        val form = useCase(
            categories = listOf(
                category("c1", "Alimentacion", archived = true),
                category("c2", "Supermercado", parentId = "c1"),
            ),
        ).create()

        val option = form.categories.single()
        assertEquals("c2", option.id)
        assertEquals("Alimentacion", option.parentName)
    }

    @Test
    fun `a category option carries its kind icon and colour`() = runTest {
        val form = useCase(
            categories = listOf(category("c1", "Sueldo", kind = CategoryKind.INCOME)),
        ).create()

        val option = form.categories.single()
        assertEquals(CategoryKind.INCOME, option.kind)
        assertEquals("icon-c1", option.icon)
        assertEquals("#112233", option.color)
        assertFalse(option.isArchived)
    }

    @Test
    fun `a source option says whether it is a separate context`() = runTest {
        val form = useCase(
            sources = listOf(source("s1", "Empleo"), source("s2", "Negocio de ropa", separate = true)),
        ).create()

        val byId = form.sources.associateBy { it.id }
        assertFalse(byId.getValue("s1").isSeparateContext)
        assertTrue(byId.getValue("s2").isSeparateContext)
        assertEquals("Negocio de ropa", byId.getValue("s2").name)
    }

    // --- edit mode ---

    @Test
    fun `an unknown entry id returns null`() = runTest {
        val form = useCase(accounts = listOf(account("a1", "Zinli"))).invoke("does-not-exist")

        assertNull(form)
    }

    @Test
    fun `a known entry id returns the raw entry unmodified`() = runTest {
        val entry = expense("e1", "a1", categoryId = "c1")
        val form = useCase(
            accounts = listOf(account("a1", "Zinli")),
            categories = listOf(category("c1", "Comida")),
            entries = listOf(entry),
        ).edit("e1")

        assertEquals(entry, form.entry)
    }

    @Test
    fun `an edited entry keeps its own archived account in the list`() = runTest {
        val form = useCase(
            accounts = listOf(account("a1", "Zinli"), account("a-old", "Cerrada", archived = true)),
            entries = listOf(expense("e1", "a-old")),
        ).edit("e1")

        val own = form.accounts.single { it.id == "a-old" }
        assertTrue(own.isArchived)
        assertEquals("a1", form.accounts.first().id)
    }

    @Test
    fun `an edited transfer keeps both of its archived accounts in the list`() = runTest {
        val form = useCase(
            accounts = listOf(
                account("a-from", "Origen", archived = true),
                account("a-to", "Destino", archived = true),
            ),
            entries = listOf(transfer("t1", fromId = "a-from", toId = "a-to")),
        ).edit("t1")

        assertEquals(setOf("a-from", "a-to"), form.accounts.map { it.id }.toSet())
    }

    @Test
    fun `an edited entry keeps its own archived category in the list`() = runTest {
        val form = useCase(
            accounts = listOf(account("a1", "Zinli")),
            categories = listOf(category("c-old", "Descontinuada", archived = true)),
            entries = listOf(expense("e1", "a1", categoryId = "c-old")),
        ).edit("e1")

        assertTrue(form.categories.single { it.id == "c-old" }.isArchived)
    }

    @Test
    fun `an edited split keeps every archived category it uses`() = runTest {
        val split = listOf(
            CategoryAllocation("c-old-1", Money(decimal("12"), usd)),
            CategoryAllocation("c-old-2", Money(decimal("8"), usd)),
        )
        val form = useCase(
            accounts = listOf(account("a1", "Zinli")),
            categories = listOf(
                category("c-old-1", "Vieja uno", archived = true),
                category("c-old-2", "Vieja dos", archived = true),
                category("c-other", "Otra vieja", archived = true),
            ),
            entries = listOf(expense("e1", "a1", allocations = split)),
        ).edit("e1")

        assertEquals(setOf("c-old-1", "c-old-2"), form.categories.map { it.id }.toSet())
    }

    @Test
    fun `an edited entry keeps its own archived income source in the list`() = runTest {
        val form = useCase(
            accounts = listOf(account("a1", "Zinli")),
            sources = listOf(source("s-old", "Cerrado", archived = true)),
            entries = listOf(expense("e1", "a1", incomeSourceId = "s-old")),
        ).edit("e1")

        assertTrue(form.sources.single { it.id == "s-old" }.isArchived)
    }

    @Test
    fun `an edited entry does not pull in archived rows it does not use`() = runTest {
        val form = useCase(
            accounts = listOf(
                account("a1", "Zinli"),
                account("a-other", "Otra cerrada", archived = true),
            ),
            categories = listOf(
                category("c1", "Comida"),
                category("c-other", "Otra vieja", archived = true),
            ),
            sources = listOf(
                source("s1", "Empleo"),
                source("s-other", "Otro cerrado", archived = true),
            ),
            entries = listOf(expense("e1", "a1", categoryId = "c1", incomeSourceId = "s1")),
        ).edit("e1")

        assertNull(form.accounts.find { it.id == "a-other" })
        assertNull(form.categories.find { it.id == "c-other" })
        assertNull(form.sources.find { it.id == "s-other" })
    }

    @Test
    fun `an edited entry does not duplicate an own account that is already active`() = runTest {
        val form = useCase(
            accounts = listOf(account("a1", "Zinli")),
            entries = listOf(expense("e1", "a1")),
        ).edit("e1")

        assertEquals(listOf("a1"), form.accounts.map { it.id })
    }
}
