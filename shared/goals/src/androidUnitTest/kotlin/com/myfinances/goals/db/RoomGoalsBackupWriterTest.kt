package com.myfinances.goals.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.ContributionSource
import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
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
 * Integration tests for [RoomGoalsBackupWriter] against an in-memory Room database.
 *
 * Restoring a backup must fully replace this module's data: every existing savings goal and
 * contribution is wiped before the backup's content is inserted, ids are preserved exactly,
 * and archived goals are restored as archived rather than resurrected.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomGoalsBackupWriterTest {

    private lateinit var database: GoalsDatabase
    private lateinit var writer: RoomGoalsBackupWriter
    private lateinit var goalDao: SavingsGoalDao
    private lateinit var contributionDao: GoalContributionDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = GoalsDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        writer = RoomGoalsBackupWriter(database.goalsWriteDao())
        goalDao = database.savingsGoalDao()
        contributionDao = database.goalContributionDao()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubGoal(id: String, archivedAt: LocalDate? = null) = SavingsGoal(
        id = id,
        name = "Goal $id",
        targetAmount = Money(BigDecimal.parseString("1000.00"), CurrencyCode("USD")),
        currentAmount = Money(BigDecimal.parseString("0.00"), CurrencyCode("USD")),
        archivedAt = archivedAt,
    )

    private fun stubContribution(id: String, goalId: String) = GoalContribution(
        id = id,
        goalId = goalId,
        delta = Money(BigDecimal.parseString("50.00"), CurrencyCode("USD")),
        source = ContributionSource.MANUAL,
        createdAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
    )

    @Test
    fun `replaceAll wipes pre-existing goals and contributions`() = runTest {
        goalDao.insert(stubGoal("goal-old").toEntity())
        contributionDao.insert(stubContribution("contrib-old", "goal-old").toEntity())

        writer.replaceAll(goals = emptyList(), contributions = emptyList())

        assertTrue(goalDao.getAll().first().isEmpty())
        assertTrue(contributionDao.getAll().first().isEmpty())
    }

    @Test
    fun `replaceAll inserts the given goals and contributions with original ids preserved`() = runTest {
        goalDao.insert(stubGoal("goal-old").toEntity())
        contributionDao.insert(stubContribution("contrib-old", "goal-old").toEntity())

        val newGoal = stubGoal("goal-new")
        val newContribution = stubContribution("contrib-new", "goal-new")

        writer.replaceAll(goals = listOf(newGoal), contributions = listOf(newContribution))

        assertNull(goalDao.getById("goal-old"))
        assertNull(contributionDao.getById("contrib-old"))
        assertEquals(newGoal, goalDao.getById("goal-new")?.toDomain())
        assertEquals(newContribution, contributionDao.getById("contrib-new")?.toDomain())
    }

    @Test
    fun `replaceAll restores archived goals as archived, not resurrected`() = runTest {
        val archivedAt = LocalDate(2024, 6, 1)

        writer.replaceAll(goals = listOf(stubGoal("goal-archived", archivedAt = archivedAt)), contributions = emptyList())

        val restored = goalDao.getById("goal-archived")?.toDomain()
        assertEquals(archivedAt, restored?.archivedAt)
        assertTrue(goalDao.getActive().first().none { it.id == "goal-archived" })
    }

    @Test
    fun `replaceAll wipes and inserts within a single transaction so a failure leaves no partial write`() = runTest {
        goalDao.insert(stubGoal("goal-old").toEntity())

        val duplicateIdGoals = listOf(stubGoal("goal-dup"), stubGoal("goal-dup"))

        var threw = false
        try {
            writer.replaceAll(goals = duplicateIdGoals, contributions = emptyList())
        } catch (e: Exception) {
            threw = true
        }

        assertTrue(threw, "Expected the duplicate goal id insert to throw")
        // the whole write is one transaction: the wipe of "goal-old" that ran at the start
        // of the same transaction must be rolled back too — it must still be there, untouched
        assertEquals(stubGoal("goal-old"), goalDao.getById("goal-old")?.toDomain())
        assertNull(goalDao.getById("goal-dup"))
    }
}
