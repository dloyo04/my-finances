package com.myfinances.categorization.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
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
 * Integration tests for [RoomCategorizationBackupWriter] against an in-memory Room database.
 *
 * Restoring a backup must fully replace this module's data: every existing category is
 * wiped before the backup's categories are inserted, ids are preserved exactly, and
 * archived categories are restored as archived rather than resurrected.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomCategorizationBackupWriterTest {

    private lateinit var database: CategorizationDatabase
    private lateinit var writer: RoomCategorizationBackupWriter
    private lateinit var repository: RoomCategoryRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = CategorizationDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        writer = RoomCategorizationBackupWriter(database.categoryWriteDao())
        repository = RoomCategoryRepository(database.categoryDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubCategory(
        id: String,
        parentId: String? = null,
        archivedAt: Instant? = null,
    ) = Category(
        id = id,
        name = "Category $id",
        parentId = parentId,
        kind = CategoryKind.EXPENSE,
        archivedAt = archivedAt,
    )

    @Test
    fun `replaceAll wipes pre-existing categories`() = runTest {
        repository.create(stubCategory("cat-old"))

        writer.replaceAll(categories = emptyList())

        assertTrue(repository.getAll().first().isEmpty())
    }

    @Test
    fun `replaceAll inserts the given categories with their original ids preserved`() = runTest {
        repository.create(stubCategory("cat-old"))

        writer.replaceAll(categories = listOf(stubCategory("cat-new")))

        assertNull(repository.getById("cat-old"))
        assertEquals(stubCategory("cat-new"), repository.getById("cat-new"))
    }

    @Test
    fun `replaceAll restores archived categories as archived, not resurrected`() = runTest {
        val archivedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)

        writer.replaceAll(categories = listOf(stubCategory("cat-archived", archivedAt = archivedAt)))

        val restored = repository.getById("cat-archived")
        assertEquals(archivedAt, restored?.archivedAt)
        assertTrue(repository.getActive().first().none { it.id == "cat-archived" })
    }

    @Test
    fun `replaceAll wipes and inserts within a single transaction so a failure leaves no partial write`() = runTest {
        repository.create(stubCategory("cat-old"))

        val duplicateIdCategories = listOf(
            stubCategory("cat-dup"),
            stubCategory("cat-dup"),
        )

        var threw = false
        try {
            writer.replaceAll(categories = duplicateIdCategories)
        } catch (e: Exception) {
            threw = true
        }

        assertTrue(threw, "Expected the duplicate category id insert to throw")
        // one transaction: the wipe of "cat-old" that ran before the failing insert must
        // also be rolled back — it must still be there, untouched
        assertEquals(stubCategory("cat-old"), repository.getById("cat-old"))
    }
}
