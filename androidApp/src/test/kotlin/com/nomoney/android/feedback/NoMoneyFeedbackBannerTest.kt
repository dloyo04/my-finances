package com.nomoney.android.feedback

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class NoMoneyFeedbackBannerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun `result mark has a readable status without a visible message`() {
        var message by mutableStateOf<FeedbackBannerMessage?>(FeedbackBannerMessage(1, "Gasto guardado", FeedbackKind.SUCCESS))
        compose.setContent { NoMoneyTheme { NoMoneyFeedbackBanner(message, onDismiss = { message = null }) } }
        compose.onNodeWithContentDescription("Gasto guardado").assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Confirmado"))
        compose.onNodeWithText("Gasto guardado").assertDoesNotExist()
        compose.runOnIdle { message = FeedbackBannerMessage(2, "No se encontró la meta", FeedbackKind.ERROR) }
        compose.onNodeWithContentDescription("No se encontró la meta").assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Error"))
        compose.onNodeWithContentDescription("Gasto guardado").assertDoesNotExist()
        compose.onNodeWithContentDescription("No se encontró la meta").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("No se encontró la meta").assertDoesNotExist()
    }
}
