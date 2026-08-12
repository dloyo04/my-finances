package com.myfinances.feature.ledger

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.TransactionAccounts
import com.myfinances.reporting.domain.TransactionCategorization
import com.myfinances.reporting.domain.TransactionDetail
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * The container half of the pushed detail screen — the one place design D9's resume-refresh
 * actually lives, so it is the one place able to prove it. [TransactionDetailScreenBehaviorTest]
 * only ever composes the dumb [TransactionDetailScreen] and cannot observe
 * [TransactionDetailViewModel.retry] firing on resume; `BiyuyoShellBehaviorTest` (`androidApp`)
 * fakes the `transactionDetail` slot entirely for the same reason. [TransactionDetailViewModel] is
 * constructed directly rather than resolved through Koin — [TransactionDetailRoute]'s `viewModel`
 * parameter already accepts one, the same seam `OnboardingRouteBehaviorTest` already uses for its
 * own container test.
 *
 * [createAndroidComposeRule] (not the plain `createComposeRule` every other behavior test in this
 * module uses) is what this file needs on top of that seam: only its `activityRule.scenario`
 * exposes a way to drive the host through a real ON_PAUSE/ON_RESUME transition, which is the
 * trigger [LifecycleResumeEffect][androidx.lifecycle.compose.LifecycleResumeEffect] itself reacts
 * to — nothing about popping a back stack entry is simulated directly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransactionDetailRouteBehaviorTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val usd = CurrencyCode("USD")

    private fun detail(payee: String, entryType: EntryType = EntryType.EXPENSE) = TransactionDetail(
        id = "e1",
        entryType = entryType,
        payee = payee,
        note = null,
        amount = Money(BigDecimal.parseString("-40"), usd),
        occurredAt = Instant.parse("2026-03-05T00:00:00Z"),
        recordedAt = Instant.parse("2026-03-05T00:00:00Z"),
        archivedAt = null,
        accounts = TransactionAccounts.Single(name = "Efectivo", isArchived = false),
        categorization = TransactionCategorization.Uncategorized,
        tags = emptyList(),
        debtInfo = null,
        reconciliationStatus = ReconciliationStatus.UNRECONCILED,
    )

    @Test
    fun `resuming after an edit reloads the entry instead of showing stale values`() {
        // The bug this guards: `popBackStack` restores the SAME ViewModel instance, and its own
        // `load()` only ever runs from `init` or `retry()` — without a resume hook, the screen
        // keeps showing whatever it loaded before the user ever opened the edit form.
        var payee = "Café Central"
        val viewModel = TransactionDetailViewModel(entryId = "e1", loadTransactionDetail = { detail(payee) })

        composeTestRule.setContent {
            BiyuyoTheme {
                TransactionDetailRoute(entryId = "e1", onBack = {}, onEdit = {}, viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Café Central").assertIsDisplayed()

        // The value changes underneath the same instance — standing in for the edit form saving a
        // new payee — then the host is paused and resumed, standing in for the pop back to here.
        payee = "Café Renovado"
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Café Renovado").assertIsDisplayed()
    }

    @Test
    fun `tapping the edit affordance reports the route's own entry id`() {
        var editedId: String? = null
        val viewModel = TransactionDetailViewModel(entryId = "e1", loadTransactionDetail = { detail("Café Central") })

        composeTestRule.setContent {
            BiyuyoTheme {
                TransactionDetailRoute(
                    entryId = "e1",
                    onBack = {},
                    onEdit = { editedId = it },
                    viewModel = viewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription(TransactionDetailLabels.EDIT_CONTENT_DESCRIPTION).performClick()

        assertEquals("e1", editedId)
    }
}
