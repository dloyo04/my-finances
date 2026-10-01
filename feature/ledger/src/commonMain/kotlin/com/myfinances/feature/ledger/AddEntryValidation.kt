package com.myfinances.feature.ledger

import com.myfinances.money.CurrencyDefinition
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryForm
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Why the typed amount cannot be saved, or `null` when it can. */
sealed interface EntryAmountProblem {
    /** Nothing typed yet. A state to wait out, not a mistake to report. */
    data object Missing : EntryAmountProblem

    /** Zero in any form ("0", "0.", "0.00"). Worth saying out loud: the user did type something. */
    data object NotPositive : EntryAmountProblem

    /**
     * More decimals than the selected account's currency has. Reported instead of rounded: the
     * amount can outlive an account change (3.25 typed on a dollar account, then a yen account
     * picked) and silently saving 3 would be a financial change nobody asked for.
     */
    data class TooPrecise(val maxDecimals: Int) : EntryAmountProblem
}

/** Why no account can be used, or `null` when one is selected and loaded. */
sealed interface EntryAccountProblem {
    data object Missing : EntryAccountProblem
}

/** Why the date cannot be saved, or `null` when it can. */
sealed interface EntryDateProblem {
    /**
     * After today. A future-dated entry would move today's balances for money that has not moved;
     * planned entries belong to recurring templates instead.
     */
    data object InTheFuture : EntryDateProblem
}

/**
 * Pure verdict on whether the current draft can be saved, one field per cause so the screen can
 * put each reason next to the thing to fix. Public because it rides on [AddEntryUiState.Editing].
 */
data class AddEntryValidation(
    val amountProblem: EntryAmountProblem?,
    val accountProblem: EntryAccountProblem?,
    val dateProblem: EntryDateProblem?,
) {
    val isValid: Boolean get() = amountProblem == null && accountProblem == null && dateProblem == null

    companion object {
        /**
         * [today] is passed in, not read from a clock, so the verdict is deterministic and the
         * caller can re-ask it at save time in case midnight passed while the form was open. The
         * draft's date is read in [timeZone] because "today" is the user's day, not UTC's.
         */
        fun of(draft: EntryDraft, options: EntryForm, today: LocalDate, timeZone: TimeZone): AddEntryValidation {
            val account = options.accounts.firstOrNull { it.id == draft.accountId }
            return AddEntryValidation(
                amountProblem = amountProblem(draft.amountText, account),
                accountProblem = if (account == null) EntryAccountProblem.Missing else null,
                dateProblem = if (draft.occurredAt.toLocalDateTime(timeZone).date > today) EntryDateProblem.InTheFuture else null,
            )
        }

        private fun amountProblem(amountText: String, account: EntryAccountOption?): EntryAmountProblem? {
            val amount = KeypadInput.toDecimalOrNull(amountText) ?: return EntryAmountProblem.Missing
            if (amount.signum() <= 0) return EntryAmountProblem.NotPositive
            // Without an account there is no currency to judge against yet. The account problem
            // already blocks the save, and judging against a guess would flash a precision error
            // at someone who simply has not picked an account.
            val maxDecimals = account?.let { CurrencyDefinition.forCode(it.currency.value).decimalPlaces } ?: return null
            // Trailing zeros carry no value: "5.00" is a whole 5 on a yen account.
            val significantDecimals = amountText.substringAfter('.', "").trimEnd('0').length
            return if (significantDecimals > maxDecimals) EntryAmountProblem.TooPrecise(maxDecimals) else null
        }
    }
}

/**
 * The trimmed text, or `null` when nothing is left. Optional text fields persist as absent
 * rather than as an empty or whitespace-only string.
 */
internal fun String.asOptionalText(): String? = trim().ifEmpty { null }
