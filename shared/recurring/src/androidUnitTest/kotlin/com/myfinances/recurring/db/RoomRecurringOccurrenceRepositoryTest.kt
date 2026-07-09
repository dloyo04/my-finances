package com.myfinances.recurring.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.domain.RecurringOccurrenceStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Integration tests for [RoomRecurringOccurrenceRepository] against an in-memory Room database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomRecurringOccurrenceRepositoryTest {

    private lateinit var database: RecurringDatabase
    private lateinit var repository: RoomRecurringOccurrenceRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = RecurringDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        repository = RoomRecurringOccurrenceRepository(database.recurringOccurrenceDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubOccurrence(
        id: String = "occ-1",
        templateId: String = "tpl-1",
        status: RecurringOccurrenceStatus = RecurringOccurrenceStatus.GENERATED,
    ) = RecurringOccurrence(
        id = id,
        templateId = templateId,
        scheduledDate = LocalDate(2026, 1, 1),
        status = status,
        generatedEntryId = "entry-1",
    )

    @Test
    fun `save then getById returns the same occurrence`() = runTest {
        repository.save(stubOccurrence())

        val loaded = repository.getById("occ-1")

        assertEquals(RecurringOccurrenceStatus.GENERATED, loaded?.status)
        assertEquals("entry-1", loaded?.generatedEntryId)
    }

    @Test
    fun `getById returns null when no occurrence with that id exists`() = runTest {
        assertNull(repository.getById("missing"))
    }

    @Test
    fun `update persists a status change`() = runTest {
        repository.save(stubOccurrence(status = RecurringOccurrenceStatus.PENDING))

        val loaded = repository.getById("occ-1")!!
        repository.update(loaded.copy(status = RecurringOccurrenceStatus.SKIPPED, notes = "manual skip"))

        val updated = repository.getById("occ-1")!!
        assertEquals(RecurringOccurrenceStatus.SKIPPED, updated.status)
        assertEquals("manual skip", updated.notes)
    }

    @Test
    fun `getByTemplate returns only occurrences for that template`() = runTest {
        repository.save(stubOccurrence(id = "occ-1", templateId = "tpl-1"))
        repository.save(stubOccurrence(id = "occ-2", templateId = "tpl-1"))
        repository.save(stubOccurrence(id = "occ-3", templateId = "tpl-2"))

        val forTpl1 = repository.getByTemplate("tpl-1").first()

        assertEquals(setOf("occ-1", "occ-2"), forTpl1.map { it.id }.toSet())
    }

    @Test
    fun `getAll returns every occurrence across all templates`() = runTest {
        repository.save(stubOccurrence(id = "occ-1", templateId = "tpl-1"))
        repository.save(stubOccurrence(id = "occ-2", templateId = "tpl-2"))
        repository.save(stubOccurrence(id = "occ-3", templateId = "tpl-3"))

        val all = repository.getAll().first()

        assertEquals(setOf("occ-1", "occ-2", "occ-3"), all.map { it.id }.toSet())
    }
}
