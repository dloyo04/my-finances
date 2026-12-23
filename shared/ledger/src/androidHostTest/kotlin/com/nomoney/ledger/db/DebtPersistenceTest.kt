package com.nomoney.ledger.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.ledger.domain.cashEntryFor
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DebtPersistenceTest {
    private lateinit var db: AppDatabase
    private val usd = CurrencyCode("USD")
    private val money = Money(BigDecimal.parseString("10.25"), usd)
    private val commitment = DebtCommitment("debt", DebtDirection.OWE, "Alex", money)
    private val movement = DebtMovement("move", "debt", "entry", DebtMovementKind.DELIVERY, money, money)
    private val time = Instant.fromEpochMilliseconds(1000)

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .setDriver(AndroidSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
    }

    @After
    fun close() { if (::db.isInitialized) db.close() }

    @Test
    fun commitmentDoesNotCreateCashEntry() = runTest {
        db.profileDao().insert(ProfileEntity("profile", "Personal"))
        val dao = db.ledgerWriteDao()
        dao.insertDebtCommitment(DebtCommitmentEntity("debt", "profile", "OWE", "Alex", "10.25", "USD", 0))
        assertNotNull(dao.debtCommitment("profile", "debt"))
        assertNull(db.ledgerEntryDao().getById("entry"))
    }

    @Test
    fun foreignKeysRejectOrphanMovement() = runTest {
        assertFailsWith<Exception> {
            db.ledgerWriteDao().insertDebtMovement(DebtMovementEntity("move", "debt", "entry", "DELIVERY", "10.25", "USD", "10.25", "USD", null, null, null, 0))
        }
        assertNull(db.ledgerEntryDao().getById("entry"))
    }

    private suspend fun seed(profile: String = "profile") {
        db.profileDao().insert(ProfileEntity("profile", "Personal"))
        db.profileDao().insert(ProfileEntity("other", "Other"))
        db.accountDao().insert(AccountEntity("account", "Cash", "CHECKING", "USD", "0", "USD", "2024-01-01", null, null, null, profileId = profile))
        db.ledgerWriteDao().insertDebtCommitment(DebtCommitmentEntity("debt", "profile", "OWE", "Alex", "10.25", "USD", 0))
    }

    @Test
    fun movementWritesAndEditsAtomically() = runTest {
        seed()
        val dao = db.ledgerWriteDao()
        val entry = commitment.cashEntryFor(movement, "account", "posting", time, time)
        dao.saveDebtMovement("profile", 0, movement, entry)
        assertEquals("entry", dao.debtMovement("move")?.ledgerEntryId)
        assertEquals("10.25", db.postingDao().getByEntry("entry").single().amount)
        val revisedMoney = Money(BigDecimal.parseString("6.75"), usd)
        val revised = movement.copy(actualAmount = revisedMoney, commitmentAmount = revisedMoney)
        val revisedEntry = commitment.cashEntryFor(revised, "account", "posting", time, time)
        dao.editDebtMovement("profile", 0, 0, revised, revisedEntry)
        assertEquals(1L, dao.debtMovement("move")?.revision)
        assertEquals("6.75", db.postingDao().getByEntry("entry").single().amount)
        assertFailsWith<IllegalArgumentException> { dao.editDebtMovement("profile", 0, 0, movement, entry) }
        assertEquals("6.75", db.postingDao().getByEntry("entry").single().amount)
        assertEquals(1L, dao.debtMovement("move")?.revision)
    }

    @Test
    fun wrongProfileAndDuplicateLeaveNoPartialWrites() = runTest {
        seed("other")
        val dao = db.ledgerWriteDao()
        val entry = commitment.cashEntryFor(movement, "account", "posting", time, time)
        assertFailsWith<IllegalArgumentException> { dao.saveDebtMovement("profile", 0, movement, entry) }
        assertNull(dao.debtMovement("move"))
        assertNull(db.ledgerEntryDao().getById("entry"))
        assertTrue(db.postingDao().getByEntry("entry").isEmpty())
    }

    @Test
    fun wrongSignAndStaleCommitmentAreRejected() = runTest {
        seed()
        val dao = db.ledgerWriteDao()
        val entry = commitment.cashEntryFor(movement, "account", "posting", time, time)
        val wrong = entry.copy(postings = listOf(entry.postings.single().copy(amount = money.amount.negate())))
        assertFailsWith<IllegalArgumentException> { dao.saveDebtMovement("profile", 0, movement, wrong) }
        assertFailsWith<IllegalArgumentException> { dao.saveDebtMovement("profile", 1, movement, entry) }
        assertNull(dao.debtMovement("move"))
        assertNull(db.ledgerEntryDao().getById("entry"))
    }

    @Test
    fun duplicateAndArchiveCannotRewriteHistory() = runTest {
        seed()
        val dao = db.ledgerWriteDao()
        val entry = commitment.cashEntryFor(movement, "account", "posting", time, time)
        dao.saveDebtMovement("profile", 0, movement, entry)
        val duplicate = movement.copy(ledgerEntryId = "other-entry")
        val duplicateEntry = commitment.cashEntryFor(duplicate, "account", "other-posting", time, time)
        assertFailsWith<IllegalArgumentException> { dao.saveDebtMovement("profile", 0, duplicate, duplicateEntry) }
        assertNull(db.ledgerEntryDao().getById("other-entry"))
        assertFailsWith<IllegalArgumentException> { dao.updateEntryWithPostings(entry.toEntity(), entry.postings.map { it.toEntity() }) }
        assertFailsWith<IllegalArgumentException> { dao.archiveOrdinaryEntry("entry", 3000) }
        dao.archiveDebtMovement("profile", "move", 0, 3000)
        assertEquals(3000L, db.ledgerEntryDao().getById("entry")?.archivedAt)
        assertEquals(1L, dao.debtMovement("move")?.revision)
        assertFailsWith<IllegalArgumentException> { dao.editDebtMovement("profile", 0, 1, movement, entry) }
        assertEquals(3000L, db.ledgerEntryDao().getById("entry")?.archivedAt)
        val row = dao.observeDebts("profile").first().single()
        assertEquals("account", row.accountId)
        assertEquals(1000L, row.occurredAt)
        assertEquals(3000L, row.archivedAt)
        assertEquals("move", row.movement?.id)
        assertTrue(dao.observeDebts("other").first().isEmpty())
        assertTrue(dao.hasDebtCommitments())
    }

    @Test
    fun commitmentEditAndArchivePreserveCashAndRejectInvalidWrites() = runTest {
        seed()
        val entryRepo = RoomLedgerEntryRepository(db.ledgerEntryDao(), db.postingDao(), db.ledgerWriteDao(), db.categoryAllocationDao(), corruptionReporter = { error("corrupt: $it") })
        val repo = RoomDebtRepository(db.ledgerWriteDao(), entryRepo, object : kotlin.time.Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(5000)
        })
        repo.saveMovement("profile", movement, "account", time)
        val oldEntry = db.ledgerEntryDao().getById("entry")
        val oldPostings = db.postingDao().getByEntry("entry")
        assertFailsWith<IllegalArgumentException> { repo.editCommitment("other", "debt", 0, "New", money) }
        assertFailsWith<IllegalArgumentException> { repo.editCommitment("profile", "debt", 0, "New", Money(BigDecimal.parseString("10.24"), usd)) }
        assertFailsWith<IllegalArgumentException> { repo.editCommitment("profile", "debt", 0, "New", Money(BigDecimal.parseString("20"), CurrencyCode("EUR"))) }
        assertFailsWith<IllegalArgumentException> { repo.editCommitment("profile", "debt", 0, " ", money) }
        assertEquals(0L, repo.observe("profile").first().single().revision)
        repo.editCommitment("profile", "debt", 0, "New", Money(BigDecimal.parseString("20"), usd))
        assertFailsWith<IllegalArgumentException> { repo.archiveCommitment("profile", "debt", 0) }
        val edited = repo.observe("profile").first().single()
        assertEquals(1L, edited.revision)
        assertEquals("New", edited.commitment.counterpartyName)
        assertEquals(0, edited.commitment.promised.amount.compareTo(BigDecimal.parseString("20")))
        repo.archiveCommitment("profile", "debt", 1)
        val archived = repo.observe("profile").first().single()
        assertEquals(2L, archived.revision)
        assertEquals(Instant.fromEpochMilliseconds(5000), archived.archivedAt)
        assertEquals(listOf("move"), archived.links.map { it.movement.id })
        assertFailsWith<IllegalArgumentException> { repo.archiveCommitment("profile", "debt", 2) }
        assertFailsWith<IllegalArgumentException> { repo.editCommitment("profile", "debt", 2, "Again", money) }
        assertFailsWith<IllegalArgumentException> { repo.saveMovement("profile", movement.copy(id = "new", ledgerEntryId = "new-entry"), "account", time) }
        assertEquals(oldEntry, db.ledgerEntryDao().getById("entry"))
        assertEquals(oldPostings, db.postingDao().getByEntry("entry"))
        assertEquals(2L, repo.readAllForBackup().first.single().revision)
    }

    @Test
    fun cashEntryUsesLinkedIdAndConfirmedAmount() {
        val entry = commitment.cashEntryFor(movement, "account", "posting", time, time)
        assertEquals("entry", entry.id)
        assertEquals("account", entry.postings.single().accountId)
        assertEquals(0, entry.postings.single().amount.abs().compareTo(money.amount))
        assertTrue(entry.postings.single().amount > BigDecimal.ZERO)
    }

    @Test
    fun repositoryArchivesLinkedEntryAtomicallyAndIgnoresOrdinaryEntries() = runTest {
        seed()
        val entryRepo = RoomLedgerEntryRepository(
            ledgerEntryDao = db.ledgerEntryDao(),
            postingDao = db.postingDao(),
            ledgerWriteDao = db.ledgerWriteDao(),
            categoryAllocationDao = db.categoryAllocationDao(),
            corruptionReporter = { error("unexpected corruption: $it") },
        )
        val debtRepo = RoomDebtRepository(db.ledgerWriteDao(), entryRepo, object : kotlin.time.Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(5000)
        })
        debtRepo.saveMovement("profile", movement, "account", time, expectedRevision = null)
        assertEquals(1, debtRepo.observe("profile").first().single().links.size)

        assertTrue(!debtRepo.archiveByLedgerEntryId("unknown-ordinary-entry"))
        assertTrue(debtRepo.archiveByLedgerEntryId("entry"))

        assertTrue(debtRepo.observe("profile").first().single().links.isEmpty())
        assertEquals(5000L, db.ledgerEntryDao().getById("entry")?.archivedAt)
        val (storedCommitments, storedMovements) = debtRepo.readAllForBackup()
        assertEquals(listOf("debt"), storedCommitments.map { it.commitment.id })
        assertEquals(listOf("move"), storedMovements.map { it.id })
    }

    @Test
    fun backupReplaceAllSwapsCommitmentsAndCrossCurrencyMovementsAtomically() = runTest {
        seed()
        val entryRepo = RoomLedgerEntryRepository(
            ledgerEntryDao = db.ledgerEntryDao(),
            postingDao = db.postingDao(),
            ledgerWriteDao = db.ledgerWriteDao(),
            categoryAllocationDao = db.categoryAllocationDao(),
            corruptionReporter = { error("unexpected corruption: $it") },
        )
        val debtRepo = RoomDebtRepository(db.ledgerWriteDao(), entryRepo)
        debtRepo.saveMovement("profile", movement, "account", time, expectedRevision = null)

        val ves = CurrencyCode("VES")
        val vesAccount = com.nomoney.ledger.domain.Account(
            id = "acc-ves",
            name = "Banco VES",
            accountType = com.nomoney.ledger.domain.AccountType.BANK,
            currency = ves,
            openingBalance = Money.zero(ves),
            openingDate = kotlinx.datetime.LocalDate(2024, 1, 1),
            profileId = "profile",
        )
        val restoredCommitment = DebtCommitment(
            id = "debt-restored",
            direction = DebtDirection.OWE,
            counterpartyName = "Gabriela",
            promised = Money(BigDecimal.parseString("50.00"), usd),
        )
        val rate = com.nomoney.ledger.domain.ConfirmedDebtRate(
            baseCurrency = ves,
            quoteCurrency = usd,
            rate = BigDecimal.parseString("0.02"),
        )
        val restoredMovement = DebtMovement(
            id = "move-restored",
            commitmentId = "debt-restored",
            ledgerEntryId = "entry-restored",
            kind = DebtMovementKind.DELIVERY,
            actualAmount = Money(BigDecimal.parseString("1000.00"), ves),
            commitmentAmount = Money(BigDecimal.parseString("20.00"), usd),
            confirmedRate = rate,
        )
        val restoredCash = restoredCommitment.cashEntryFor(
            restoredMovement,
            accountId = "acc-ves",
            postingId = "post-restored",
            occurredAt = time,
            recordedAt = time,
        )

        val writer = RoomLedgerBackupWriter(db.ledgerWriteDao())
        writer.replaceAll(
            accounts = listOf(vesAccount),
            entries = listOf(restoredCash),
            debtCommitments = listOf(com.nomoney.ledger.repository.StoredDebtCommitment("profile", restoredCommitment)),
            debtMovements = listOf(restoredMovement),
        )

        assertNull(db.ledgerWriteDao().debtCommitment("profile", "debt"))
        val observed = debtRepo.observe("profile").first().single()
        assertEquals("debt-restored", observed.commitment.id)
        assertEquals(Money(BigDecimal.parseString("20.00"), usd), observed.commitment.position(observed.links.map { it.movement }).outstanding)
    }
}
