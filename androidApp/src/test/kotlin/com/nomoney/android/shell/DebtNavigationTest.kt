package com.nomoney.android.shell

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w412dp-h915dp")
class DebtNavigationTest {
    @get:Rule val compose = createComposeRule()

    private fun shell(withDebt: Boolean) {
        compose.setContent {
            NoMoneyTheme {
                NoMoneyShell(
                    dashboard = { _, _, _, _, _, _, _, _ -> BasicText("inicio") },
                    movements = { click, back ->
                        Column {
                            BasicText("movimientos", Modifier.clickable { click("legacy") })
                            if (back != null) BasicText("volver lista", Modifier.clickable(onClick = back))
                        }
                    },
                    settings = {}, categories = { _, _ -> }, sources = { _, _ -> },
                    categoryForm = { _, _, _, _ -> }, sourceForm = { _, _, _ -> },
                    transactionDetail = { id, back, edit ->
                        Column {
                            BasicText("detalle $id", Modifier.clickable { edit(id) })
                            BasicText("volver detalle", Modifier.clickable(onClick = back))
                        }
                    },
                    editTransaction = { id, _, saved -> BasicText("guardar $id", Modifier.clickable(onClick = saved)) },
                    debt = if (withDebt) { back, legacy, edit ->
                        var state by rememberSaveable { mutableStateOf(false) }
                        Column {
                            BasicText(if (state) "estado guardado" else "cambiar estado", Modifier.clickable { state = true })
                            BasicText("deuda volver", Modifier.clickable(onClick = back))
                            BasicText("abrir movimientos", Modifier.clickable(onClick = legacy))
                            BasicText("editar vinculado", Modifier.clickable { edit("linked") })
                        }
                    } else null,
                )
            }
        }
    }

    private fun openDebt() {
        compose.onNodeWithContentDescription(ShellLabels.MORE).assertIsDisplayed().performClick()
        compose.onNodeWithText("DEUDAS").performScrollTo().assertIsDisplayed().performClick()
    }

    @Test fun debtTileIsAbsentWithoutRoute() {
        shell(false)
        compose.onNodeWithContentDescription(ShellLabels.MORE).assertIsDisplayed().performClick()
        compose.onNodeWithText(MoreMenuLabels.TITLE.uppercase()).assertIsDisplayed()
        compose.onNodeWithText("DEUDAS").assertDoesNotExist()
    }

    @Test fun debtBackReturnsToPreviousScreen() {
        shell(true)
        openDebt()
        compose.onNodeWithText("deuda volver").assertIsDisplayed().performClick()
        compose.onNodeWithText("inicio").assertIsDisplayed()
    }

    @Test fun legacyMovementsRetainDebtStateAndUseExistingDetailAndEdit() {
        shell(true)
        openDebt()
        compose.onNodeWithText("cambiar estado").performClick()
        compose.onNodeWithText("abrir movimientos").performClick()
        compose.onNodeWithText("movimientos").assertIsDisplayed().performClick()
        compose.onNodeWithText("detalle legacy").assertIsDisplayed().performClick()
        compose.onNodeWithText("guardar legacy").assertIsDisplayed().performClick()
        compose.onNodeWithText("volver detalle").performClick()
        compose.onNodeWithText("volver lista").performClick()
        compose.onNodeWithText("estado guardado").assertIsDisplayed()
    }

    @Test fun linkedEntryEditReturnsToDebtWithState() {
        shell(true)
        openDebt()
        compose.onNodeWithText("cambiar estado").performClick()
        compose.onNodeWithText("editar vinculado").performClick()
        compose.onNodeWithText("guardar linked").assertIsDisplayed().performClick()
        compose.onNodeWithText("estado guardado").assertIsDisplayed()
    }
}
