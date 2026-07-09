package com.myfinances.recurring.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.domain.RecurringOccurrenceStatus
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
 * Integration tests for [RoomRecurringBackupWriter] against an in-memory Room database.
 *
 * Restoring a backup must fully replace this module's data: everything already stored is
 * wiped before the backup's templates and occurrences are inserted, and every restored id
 * must match exactly what the backup describes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomRecurringBackupWriterTest {

    private lateinit var database: RecurringDatabase
    private lateinit var writer: RoomRecurringBackupWriter
    private lateinit var templateDao: RecurringTemplateDao
    private lateinit var occurrenceDao: RecurringOccurrenceDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = RecurringDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        writer = RoomRecurringBackupWriter(database.recurringWriteDao())
        templateDao = database.recurringTemplateDao()
        occurrenceDao = database.recurringOccurrenceDao()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubTemplate(id: String) = RecurringTemplate(
        id = id,
        name = "Rent $id",
        amount = Money(BigDecimal.parseString("100.00"), CurrencyCode("USD")),
        sourceId = "acc-checking",
        startDate = LocalDate(2024, 1, 1),
        frequency = RecurringFrequency.MONTHLY,
        status = RecurringTemplateStatus.ACTIVE,
        createdAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        updatedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
    )

    private fun stubOccurrence(id: String, templateId: String) = RecurringOccurrence(
        id = id,
        templateId = templateId,
        scheduledDate = LocalDate(2026, 1, 1),
        status = RecurringOccurrenceStatus.GENERATED,
        generatedEntryId = "entry-$id",
    )

    @Test
    fun `replaceAll wipes pre-existing templates and occurrences`() = runTest {
        templateDao.insert(stubTemplate("tpl-old").toEntity())
        occurrenceDao.insert(stubOccurrence("occ-old", "tpl-old").toEntity())

        writer.replaceAll(templates = emptyList(), occurrences = emptyList())

        assertNull(templateDao.getById("tpl-old"))
        assertNull(occurrenceDao.getById("occ-old"))
        assertTrue(templateDao.getAll().first().isEmpty())
        assertTrue(occurrenceDao.getAll().first().isEmpty())
    }

    @Test
    fun `replaceAll inserts the given templates and occurrences with original ids preserved`() = runTest {
        templateDao.insert(stubTemplate("tpl-old").toEntity())
        occurrenceDao.insert(stubOccurrence("occ-old", "tpl-old").toEntity())

        val newTemplate = stubTemplate("tpl-new")
        val newOccurrence = stubOccurrence("occ-new", "tpl-new")

        writer.replaceAll(templates = listOf(newTemplate), occurrences = listOf(newOccurrence))

        assertNull(templateDao.getById("tpl-old"))
        assertNull(occurrenceDao.getById("occ-old"))
        assertEquals(newTemplate, templateDao.getById("tpl-new")?.toDomain())
        assertEquals(newOccurrence, occurrenceDao.getById("occ-new")?.toDomain())
    }

    @Test
    fun `replaceAll wipes and inserts within a single transaction so a failure leaves no partial write`() = runTest {
        templateDao.insert(stubTemplate("tpl-old").toEntity())

        val duplicateIdTemplates = listOf(stubTemplate("tpl-dup"), stubTemplate("tpl-dup"))

        var threw = false
        try {
            writer.replaceAll(templates = duplicateIdTemplates, occurrences = emptyList())
        } catch (e: Exception) {
            threw = true
        }

        assertTrue(threw, "Expected the duplicate template id insert to throw")
        // the whole write is one transaction: the wipe of "tpl-old" that ran at the start
        // of the same transaction must be rolled back too — it must still be there, untouched
        assertEquals(stubTemplate("tpl-old"), templateDao.getById("tpl-old")?.toDomain())
        assertNull(templateDao.getById("tpl-dup"))
    }
}
