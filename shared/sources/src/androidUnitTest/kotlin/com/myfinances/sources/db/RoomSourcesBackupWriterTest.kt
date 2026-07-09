package com.myfinances.sources.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.myfinances.sources.domain.IncomeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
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
 * Integration tests for [RoomSourcesBackupWriter] against an in-memory Room database.
 *
 * Restoring a backup must fully replace this module's data: every existing income source
 * is wiped before the backup's sources are inserted, ids are preserved exactly, and
 * archived sources are restored as archived rather than resurrected.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomSourcesBackupWriterTest {

    private lateinit var database: SourcesDatabase
    private lateinit var writer: RoomSourcesBackupWriter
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
        writer = RoomSourcesBackupWriter(database.incomeSourceWriteDao())
        repository = RoomIncomeSourceRepository(database.incomeSourceDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubSource(
        id: String,
        archivedAt: Instant? = null,
    ) = IncomeSource(
        id = id,
        name = "Source $id",
        archivedAt = archivedAt,
    )

    @Test
    fun `replaceAll wipes pre-existing income sources`() = runTest {
        repository.create(stubSource("src-old"))

        writer.replaceAll(sources = emptyList())

        assertTrue(repository.getAll().first().isEmpty())
    }

    @Test
    fun `replaceAll inserts the given income sources with their original ids preserved`() = runTest {
        repository.create(stubSource("src-old"))

        writer.replaceAll(sources = listOf(stubSource("src-new")))

        assertNull(repository.getById("src-old"))
        assertEquals(stubSource("src-new"), repository.getById("src-new"))
    }

    @Test
    fun `replaceAll restores archived income sources as archived, not resurrected`() = runTest {
        val archivedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)

        writer.replaceAll(sources = listOf(stubSource("src-archived", archivedAt = archivedAt)))

        val restored = repository.getById("src-archived")
        assertEquals(archivedAt, restored?.archivedAt)
        assertTrue(repository.getActive().first().none { it.id == "src-archived" })
    }

    @Test
    fun `replaceAll wipes and inserts within a single transaction so a failure leaves no partial write`() = runTest {
        repository.create(stubSource("src-old"))

        val duplicateIdSources = listOf(
            stubSource("src-dup"),
            stubSource("src-dup"),
        )

        var threw = false
        try {
            writer.replaceAll(sources = duplicateIdSources)
        } catch (e: Exception) {
            threw = true
        }

        assertTrue(threw, "Expected the duplicate income source id insert to throw")
        // one transaction: the wipe of "src-old" that ran before the failing insert must
        // also be rolled back — it must still be there, untouched
        assertEquals(stubSource("src-old"), repository.getById("src-old"))
    }
}
