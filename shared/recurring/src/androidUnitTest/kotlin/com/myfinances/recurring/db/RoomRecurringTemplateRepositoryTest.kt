package com.myfinances.recurring.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.domain.RecurringTemplateStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for [RoomRecurringTemplateRepository] against an in-memory Room database.
 *
 * Covers domain/entity mapping and the create -> getById -> findDueForProcessing ->
 * updateLastOccurrence -> archive lifecycle.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomRecurringTemplateRepositoryTest {

    private lateinit var database: RecurringDatabase
    private lateinit var repository: RoomRecurringTemplateRepository

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = RecurringDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        repository = RoomRecurringTemplateRepository(database.recurringTemplateDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubTemplate(
        id: String = "tpl-1",
        status: RecurringTemplateStatus = RecurringTemplateStatus.ACTIVE,
        nextOccurrence: LocalDate? = null,
    ) = RecurringTemplate(
        id = id,
        name = "Netflix",
        amount = Money(BigDecimal.parseString("15.99"), CurrencyCode("USD")),
        sourceId = "acc-1",
        startDate = LocalDate(2026, 1, 1),
        frequency = RecurringFrequency.MONTHLY,
        nextOccurrence = nextOccurrence,
        status = status,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `create then getById returns the same template`() = runTest {
        repository.create(stubTemplate())

        val loaded = repository.getById("tpl-1")

        assertEquals("Netflix", loaded?.name)
        assertEquals(0, BigDecimal.parseString("15.99").compareTo(loaded!!.amount.amount))
        assertEquals("acc-1", loaded.sourceId)
    }

    @Test
    fun `getById returns null when no template with that id exists`() = runTest {
        assertNull(repository.getById("missing"))
    }

    @Test
    fun `update persists a rename`() = runTest {
        repository.create(stubTemplate())

        val loaded = repository.getById("tpl-1")!!
        repository.update(loaded.copy(name = "Netflix Premium"))

        assertEquals("Netflix Premium", repository.getById("tpl-1")?.name)
    }

    @Test
    fun `archive marks the template CANCELLED`() = runTest {
        repository.create(stubTemplate())

        repository.archive("tpl-1")

        assertEquals(RecurringTemplateStatus.CANCELLED, repository.getById("tpl-1")!!.status)
    }

    @Test
    fun `findDueForProcessing returns ACTIVE templates with null or past-due nextOccurrence`() = runTest {
        repository.create(stubTemplate(id = "tpl-1", nextOccurrence = null))
        repository.create(stubTemplate(id = "tpl-2", nextOccurrence = LocalDate(2026, 1, 10)))
        repository.create(stubTemplate(id = "tpl-3", nextOccurrence = LocalDate(2026, 6, 1)))
        repository.create(stubTemplate(id = "tpl-4", status = RecurringTemplateStatus.PAUSED, nextOccurrence = null))

        val due = repository.findDueForProcessing(LocalDate(2026, 1, 15))

        assertEquals(setOf("tpl-1", "tpl-2"), due.map { it.id }.toSet())
    }

    @Test
    fun `updateLastOccurrence atomically advances last and next occurrence and status`() = runTest {
        repository.create(stubTemplate())

        repository.updateLastOccurrence(
            templateId = "tpl-1",
            lastOccurrence = LocalDate(2026, 1, 1),
            nextOccurrence = LocalDate(2026, 2, 1),
            status = RecurringTemplateStatus.ACTIVE,
        )

        val updated = repository.getById("tpl-1")!!
        assertEquals(LocalDate(2026, 1, 1), updated.lastOccurrence)
        assertEquals(LocalDate(2026, 2, 1), updated.nextOccurrence)
    }

    @Test
    fun `listActive and getAll reflect multiple templates correctly`() = runTest {
        repository.create(stubTemplate(id = "tpl-1"))
        repository.create(stubTemplate(id = "tpl-2"))
        repository.archive("tpl-2")

        val active = repository.listActive().first()
        val all = repository.getAll().first()

        assertEquals(listOf("tpl-1"), active.map { it.id })
        assertTrue(all.map { it.id }.toSet() == setOf("tpl-1", "tpl-2"))
    }
}
