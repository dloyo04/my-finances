package com.myfinances.feature.onboarding

import com.myfinances.money.CurrencyCode
import com.myfinances.money.CurrencyDefinition
import com.myfinances.onboarding.domain.SetupResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What the screen SAYS, and which cause it says it about.
 *
 * In `commonTest`, not `androidHostTest`, even though the screen these words appear on
 * is Compose: none of this touches a Compose tree. [OnboardingLabels],
 * [BalanceProblem] and [OnboardingUiState] are all `commonMain`, so a test parked in
 * the Android-only source set would leave iOS running none of it — the same silent
 * gap Test Integrity 8 exists to close, arriving by a different road.
 */
class OnboardingLabelsTest {

    @Test
    fun `primary action labels keep their exact copy`() {
        assertEquals("Empezar", OnboardingLabels.WELCOME_CTA)
        assertEquals("Continuar", OnboardingLabels.CURRENCY_CTA)
        assertEquals("Crear cuenta", OnboardingLabels.ACCOUNT_INTRO_CTA)
        assertEquals("Crear cuenta", OnboardingLabels.ACCOUNT_CTA)
        assertEquals("Crear fuente", OnboardingLabels.SOURCE_INTRO_CTA)
        assertEquals("Crear fuente", OnboardingLabels.SOURCE_CTA)
        assertEquals("Reintentar", OnboardingLabels.ERROR_RETRY)
        assertEquals("Ir al dashboard", OnboardingLabels.DONE_CTA)
    }

    @Test
    fun `secondary skip label keeps its exact copy`() {
        assertEquals("Saltar por ahora", OnboardingLabels.SOURCE_INTRO_SKIP)
    }

    @Test
    fun `every failure step has its own message`() {
        // A `when` that falls back to a default would silently give three steps
        // the same text the day a fourth is added.
        val messages = SetupResult.Step.entries.map { OnboardingLabels.failureMessage(it) }

        assertEquals(messages.size, messages.toSet().size, "two steps share a message: $messages")
    }

    @Test
    fun `every balance problem has its own message`() {
        // Same guard as the failure steps: a `when` falling back to a default would
        // silently hand two causes the same advice.
        val messages = BalanceProblem.entries.map { OnboardingLabels.balanceMessage(it) }

        assertEquals(messages.size, messages.toSet().size, "two causes share a message: $messages")
    }

    @Test
    fun `each kind of bad balance gets the message about ITS problem`() {
        // The outcome the user experiences, not the flag behind it. A single boolean
        // would put the decimal-separator advice in front of someone who typed "-5",
        // and a wrong message is the same defect as no message.
        //
        // "-1.500" is the case that makes this falsifiable. The other three each hit
        // exactly one branch, so swapping the Ambiguous and Negative branches left the
        // whole suite green — and that swap was a real defect: it told someone who
        // typed "-1.500" how to write decimal separators, then revealed the actual
        // problem only after they had rewritten it.
        val cases = mapOf(
            "1.500" to BalanceProblem.Ambiguous,
            "mil pesos" to BalanceProblem.NotANumber,
            "-5" to BalanceProblem.Negative,
            "-1.500" to BalanceProblem.Negative,
        )

        cases.forEach { (typed, expected) ->
            assertEquals(
                expected,
                OnboardingUiState(form = OnboardingForm(openingBalance = typed)).balanceProblem,
                "\"$typed\" should read as $expected",
            )
        }
    }

    @Test
    fun `a signed zero is not a negative balance`() {
        // "-0" and "-0,00" are zero. Reading the minus alone as "negative" refused a
        // zero opening balance — and refused it from the field while `canSubmit`
        // disagreed, so the button went dead with nothing on screen explaining why.
        listOf("-0", "-0,00", "-0.00").forEach { typed ->
            val state = OnboardingUiState(form = OnboardingForm(openingBalance = typed))

            assertNull(state.balanceProblem, "\"$typed\" is zero, not negative")
        }
    }

    @Test
    fun `the field and the Account step's own gate agree on every amount`() {
        // Two predicates deciding the same question is how they drift apart. This is
        // the invariant that keeps them from doing it: whenever the field reports a
        // problem, `accountStepValid` must be false, and whenever it reports none,
        // `accountStepValid` must be true — for a form that is otherwise complete.
        //
        // A BLANK amount is the one sanctioned disagreement and is deliberately absent
        // from this list: the amount is required, so the step stays blocked, while
        // the field stays unmarked because a form in progress is not a mistake.
        val amounts = listOf("1500", "1500,00", "1,234.56", "0", "-0", "-5", "-1.500", "1.500", "x")

        amounts.forEach { typed ->
            val state = OnboardingUiState(
                form = OnboardingForm(
                    accountName = "Cuenta",
                    openingBalance = typed,
                    accountCurrency = CurrencyCode("USD"),
                ),
            )

            assertEquals(
                state.balanceProblem == null,
                state.accountStepValid,
                "\"$typed\": the field says ${state.balanceProblem} but accountStepValid is ${state.accountStepValid}",
            )
        }
    }

    @Test
    fun `every onboarding currency option names a code the real catalog still supports`() {
        // `onboardingCurrencyOptions` hardcodes three codes rather than reading
        // `CurrencyDefinition.all`, on purpose — this screen offers three, not
        // the full catalog. That is only safe as long as those three codes stay
        // real; this is what would catch the catalog dropping one of them.
        onboardingCurrencyOptions.forEach { option ->
            assertTrue(
                CurrencyDefinition.isValid(option.code),
                "\"${option.code}\" is no longer in CurrencyDefinition's catalog",
            )
        }
    }

    @Test
    fun `no two onboarding currency options share a code`() {
        val codes = onboardingCurrencyOptions.map { it.code }

        assertEquals(codes.size, codes.toSet().size, "a duplicate code would make two rows select as one")
    }

    @Test
    fun `every account currency option names a code the real catalog still supports`() {
        // `accountCurrencyOptions` hardcodes four codes rather than reading
        // `CurrencyDefinition.all`, on purpose — the Account step's dropdown
        // offers four, not the full catalog. Same reasoning as the onboarding
        // shortlist above, same test shape.
        accountCurrencyOptions.forEach { option ->
            assertTrue(
                CurrencyDefinition.isValid(option.code),
                "\"${option.code}\" is no longer in CurrencyDefinition's catalog",
            )
        }
    }

    @Test
    fun `no two account currency options share a code`() {
        val codes = accountCurrencyOptions.map { it.code }

        assertEquals(codes.size, codes.toSet().size, "a duplicate code would make two dropdown rows select as one")
    }

    @Test
    fun `the account currency dropdown offers USD then EUR then VES then USDT`() {
        assertEquals(listOf("USD", "EUR", "VES", "USDT"), accountCurrencyOptions.map { it.code })
    }
}
