package com.myfinances.sources.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.myfinances.sources.domain.IncomeSource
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for [RoomIncomeSourceRepository] against an in-memory Room database.
 *
 * Covers domain/entity mapping and the create -> get -> archive lifecycle.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomIncomeSourceRepositoryTest {

    private lateinit var database: SourcesDatabase
    private lateinit var repository: RoomIncomeSourceRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = SourcesDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        repository = RoomIncomeSourceRepository(database.incomeSourceDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubSource(id: String = "src-1", isSeparateContext: Boolean = false) = IncomeSource(
        id = id,
        name = "Freelance Client A",
        isSeparateContext = isSeparateContext,
    )

    @Test
    fun `create then getById returns the same source`() = runTest {
        repository.create(stubSource())

        val loaded = repository.getById("src-1")

        assertEquals("Freelance Client A", loaded?.name)
        assertFalse(loaded!!.isSeparateContext)
        assertNull(loaded.archivedAt)
    }

    @Test
    fun `isSeparateContext true round trips through persistence`() = runTest {
        repository.create(stubSource(isSeparateContext = true))

        val loaded = repository.getById("src-1")

        assertTrue(loaded!!.isSeparateContext)
    }

    @Test
    fun `getById returns null when no source with that id exists`() = runTest {
        assertNull(repository.getById("missing"))
    }

    @Test
    fun `update persists a rename`() = runTest {
        repository.create(stubSource())

        val loaded = repository.getById("src-1")!!
        repository.update(loaded.copy(name = "Freelance Client B"))

        assertEquals("Freelance Client B", repository.getById("src-1")?.name)
    }

    @Test
    fun `archive removes the source from getActive but keeps it in getAll`() = runTest {
        repository.create(stubSource())

        repository.archive("src-1")

        val active = repository.getActive().first()
        val all = repository.getAll().first()
        assertTrue(active.none { it.id == "src-1" })
        assertEquals(1, all.size)
        assertTrue(all.first().archivedAt != null)
    }

    @Test
    fun `getActive and getAll reflect multiple sources correctly`() = runTest {
        repository.create(stubSource(id = "src-1"))
        repository.create(stubSource(id = "src-2"))
        repository.archive("src-2")

        val active = repository.getActive().first()
        val all = repository.getAll().first()

        assertEquals(listOf("src-1"), active.map { it.id })
        assertEquals(setOf("src-1", "src-2"), all.map { it.id }.toSet())
    }
}
