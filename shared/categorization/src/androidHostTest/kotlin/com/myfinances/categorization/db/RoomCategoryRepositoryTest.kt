package com.myfinances.categorization.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for [RoomCategoryRepository] against an in-memory Room database.
 *
 * Covers both the domain/entity mapping and the create -> get -> archive lifecycle.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomCategoryRepositoryTest {

    private lateinit var database: CategorizationDatabase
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
        repository = RoomCategoryRepository(database.categoryDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubCategory(id: String = "cat-1", parentId: String? = null) = Category(
        id = id,
        name = "Groceries",
        parentId = parentId,
        kind = CategoryKind.EXPENSE,
    )

    @Test
    fun `create then getById returns the same category`() = runTest {
        repository.create(stubCategory())

        val loaded = repository.getById("cat-1")

        assertEquals("Groceries", loaded?.name)
        assertEquals(CategoryKind.EXPENSE, loaded?.kind)
        assertNull(loaded?.parentId)
        assertNull(loaded?.archivedAt)
    }

    @Test
    fun `getById returns null when no category with that id exists`() = runTest {
        assertNull(repository.getById("missing"))
    }

    @Test
    fun `update persists a rename`() = runTest {
        repository.create(stubCategory())

        val loaded = repository.getById("cat-1")!!
        repository.update(loaded.copy(name = "Food & Dining"))

        assertEquals("Food & Dining", repository.getById("cat-1")?.name)
    }

    @Test
    fun `archive removes the category from getActive but keeps it in getAll`() = runTest {
        repository.create(stubCategory())

        repository.archive("cat-1")

        val active = repository.getActive().first()
        val all = repository.getAll().first()
        assertTrue(active.none { it.id == "cat-1" })
        assertEquals(1, all.size)
        assertTrue(all.first().archivedAt != null)
    }

    @Test
    fun `getActive and getAll reflect multiple categories correctly`() = runTest {
        repository.create(stubCategory(id = "cat-1"))
        repository.create(stubCategory(id = "cat-2", parentId = "cat-1"))
        repository.archive("cat-2")

        val active = repository.getActive().first()
        val all = repository.getAll().first()

        assertEquals(listOf("cat-1"), active.map { it.id })
        assertEquals(setOf("cat-1", "cat-2"), all.map { it.id }.toSet())
    }
}
