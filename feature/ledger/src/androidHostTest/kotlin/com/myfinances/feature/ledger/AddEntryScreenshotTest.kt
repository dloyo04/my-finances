package com.myfinances.feature.ledger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.captureRoboImage
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.tallPhoneViewport
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryCategoryOption
import com.myfinances.reporting.domain.EntryForm
import com.myfinances.reporting.domain.EntrySourceOption
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Instant

/**
 * A viewport-sized frame painted on the theme background. `BiyuyoTheme` paints no background of its
 * own, so without the explicit fill a dark capture would be light-on-light against the host window.
 * It renders on the solid tier: translucent fills over a flat background wash out and say nothing
 * about the screen, and the glass tiers are the app's choice, not this form's.
 */
@Composable
private fun AddEntryFrame(darkTheme: Boolean, content: @Composable () -> Unit) {
    BiyuyoTheme(darkTheme = darkTheme, surfaceStyle = SolidSurfaceStyle) {
        Box(modifier = Modifier.size(tallPhoneViewport).background(BiyuyoTheme.colors.background)) {
            content()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The window is the viewport: a smaller default one would clip the frame and squeeze the scrolling middle.
@Config(sdk = [34], qualifiers = "w360dp-h720dp")
class AddEntryScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val today = LocalDate(2025, 7, 2)
    private val occurredAt = Instant.parse("2025-07-02T15:00:00Z")

    private fun account(id: String, currency: CurrencyCode, balance: String) = EntryAccountOption(
        id = id,
        name = id,
        currency = currency,
        balance = Money(BigDecimal.parseString(balance), currency),
        isArchived = false,
    )

    private val options = EntryForm(
        entry = null,
        accounts = listOf(account("Mercantil", ves, "12480.50"), account("Zinli", usd, "320")),
        categories = listOf(
            EntryCategoryOption("food", "Alimentación", null, CategoryKind.EXPENSE, null, "green", false),
            EntryCategoryOption("market", "Supermercado", "Alimentación", CategoryKind.EXPENSE, null, "green", false),
            EntryCategoryOption("salary", "Salario", null, CategoryKind.INCOME, null, "blue", false),
        ),
        sources = listOf(
            EntrySourceOption(id = "shop", name = "Negocio de ropa", isSeparateContext = true, isArchived = false),
            EntrySourceOption(id = "pay", name = "Sueldo", isSeparateContext = false, isArchived = false),
        ),
    )

    private fun expenseState() = AddEntryUiState.Editing(
        mode = AddEntryMode.Create,
        type = EntryKind.EXPENSE,
        draft = EntryDraft(
            amountText = "42.5",
            accountId = "Zinli",
            categoryId = "market",
            payee = "Automercado Plaza",
            note = "Compra semanal",
            occurredAt = occurredAt,
        ),
        options = options,
        validation = AddEntryValidation(amountProblem = null, accountProblem = null, dateProblem = null),
        today = today,
    )

    private fun incomeState() = AddEntryUiState.Editing(
        mode = AddEntryMode.Create,
        type = EntryKind.INCOME,
        draft = EntryDraft(
            amountText = "6400",
            accountId = "Mercantil",
            sourceId = "shop",
            payee = "Cliente mayorista",
            occurredAt = occurredAt,
        ),
        options = options,
        validation = AddEntryValidation(amountProblem = null, accountProblem = null, dateProblem = null),
        today = today,
    )

    private fun setScreen(state: AddEntryUiState, darkTheme: Boolean) {
        composeTestRule.setContent {
            AddEntryFrame(darkTheme) {
                AddEntryScreen(
                    state = state,
                    onClose = {},
                    onTypeSelect = {},
                    onKey = {},
                    onAccountSelect = {},
                    onCategorySelect = {},
                    onSourceSelect = {},
                    onPayeeChange = {},
                    onNoteChange = {},
                    onDateSelect = {},
                    onSave = {},
                    onSaveAndAddAnother = {},
                    onRetry = {},
                    timeZone = TimeZone.UTC,
                    // An endless blink never lets a capture settle.
                    showCaret = false,
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `the expense form renders in light theme`() {
        setScreen(expenseState(), darkTheme = false)
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the expense form renders in dark theme`() {
        setScreen(expenseState(), darkTheme = true)
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the expense form scrolled to its last rows renders in light theme`() {
        setScreen(expenseState(), darkTheme = false)
        composeTestRule.onNodeWithText("Hoy · 2 jul 2025").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the expense form scrolled to its last rows renders in dark theme`() {
        setScreen(expenseState(), darkTheme = true)
        composeTestRule.onNodeWithText("Hoy · 2 jul 2025").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the income form with a separate context source renders in light theme`() {
        setScreen(incomeState(), darkTheme = false)
        // The source row sits below the fold of the scrolling middle, and it is the row under test.
        composeTestRule.onNodeWithText(AddEntryLabels.SOURCE_LABEL).performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the income form with a separate context source renders in dark theme`() {
        setScreen(incomeState(), darkTheme = true)
        // The source row sits below the fold of the scrolling middle, and it is the row under test.
        composeTestRule.onNodeWithText(AddEntryLabels.SOURCE_LABEL).performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the account picker renders in light theme`() {
        setScreen(expenseState(), darkTheme = false)
        composeTestRule.onNodeWithText(AddEntryLabels.ACCOUNT_LABEL).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the account picker renders in dark theme`() {
        setScreen(expenseState(), darkTheme = true)
        composeTestRule.onNodeWithText(AddEntryLabels.ACCOUNT_LABEL).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }
}
