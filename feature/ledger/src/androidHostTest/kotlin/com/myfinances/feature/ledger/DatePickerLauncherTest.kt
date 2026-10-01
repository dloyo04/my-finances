package com.myfinances.feature.ledger

import android.app.DatePickerDialog
import androidx.compose.ui.test.junit4.createComposeRule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * What the platform dialog actually offers, read back from the dialog the launcher shows. The
 * dialog's own upper bound is what refuses a day in the real picker, so the bound is asserted as
 * a window: the maximum day itself is inside it and the day after is not.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatePickerLauncherTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val zone = TimeZone.currentSystemDefault()

    private fun openPicker(initialDate: LocalDate? = null, maxDate: LocalDate? = null): DatePickerDialog {
        var launch: (() -> Unit)? = null
        composeTestRule.setContent {
            launch = rememberDatePickerLauncher(onDateSelect = {}, initialDate = initialDate, maxDate = maxDate)
        }
        composeTestRule.runOnIdle { launch!!() }
        return ShadowDialog.getLatestDialog() as DatePickerDialog
    }

    private fun DatePickerDialog.openedOn(): LocalDate = LocalDate(datePicker.year, datePicker.month + 1, datePicker.dayOfMonth)

    private fun DatePickerDialog.upperBound(): Instant = Instant.fromEpochMilliseconds(datePicker.maxDate)

    @Test
    fun `the maximum day is selectable and the day after it is not`() {
        val dialog = openPicker(initialDate = LocalDate(2025, 7, 2), maxDate = LocalDate(2025, 7, 2))

        val bound = dialog.upperBound()

        assertTrue(bound >= LocalDate(2025, 7, 2).atStartOfDayIn(zone), "the maximum day must stay inside the bound")
        assertTrue(bound < LocalDate(2025, 7, 3).atStartOfDayIn(zone), "the day after the maximum must be outside the bound")
    }

    @Test
    fun `a different maximum moves the bound with it`() {
        val dialog = openPicker(initialDate = LocalDate(2025, 6, 10), maxDate = LocalDate(2025, 6, 15))

        val bound = dialog.upperBound()

        assertTrue(bound >= LocalDate(2025, 6, 15).atStartOfDayIn(zone))
        assertTrue(bound < LocalDate(2025, 6, 16).atStartOfDayIn(zone))
    }

    /** Decades out, so neither the initial date nor the real today can be the bound. */
    @Test
    fun `without a maximum days decades after the initial date stay selectable`() {
        val dialog = openPicker(initialDate = LocalDate(2025, 7, 2), maxDate = null)

        assertTrue(dialog.upperBound() > LocalDate(2050, 1, 1).atStartOfDayIn(zone))
    }

    @Test
    fun `the picker opens on the initial date`() {
        val dialog = openPicker(initialDate = LocalDate(2025, 6, 30), maxDate = LocalDate(2025, 7, 2))

        assertEquals(LocalDate(2025, 6, 30), dialog.openedOn())
    }

    @Test
    fun `a different initial date opens the picker on that date`() {
        val dialog = openPicker(initialDate = LocalDate(2024, 12, 31), maxDate = null)

        assertEquals(LocalDate(2024, 12, 31), dialog.openedOn())
    }
}
