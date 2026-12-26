package com.nomoney.android.glyph

import com.nomoney.android.notifications.PendingBankDraft
import com.nomoney.ingestion.domain.DraftContext
import com.nomoney.ingestion.domain.FinancialInterpreter
import com.nomoney.ingestion.domain.ExtractionInput
import com.nomoney.ingestion.domain.InputSource
import com.nomoney.ingestion.domain.LocalFinancialModel
import com.nomoney.ingestion.domain.MovementKind
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import java.util.UUID

object VoiceExpenseParser {
    suspend fun parseToDraft(spokenText: String, context: DraftContext, model: LocalFinancialModel? = null): PendingBankDraft? {
        val transcript = normalizeVoiceAmount(spokenText) ?: return null
        val now = Clock.System.now()
        val date = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
        val candidate = FinancialInterpreter(model).interpret(ExtractionInput(InputSource.VOICE, transcript, date), context) ?: return null
        if (candidate.kind == MovementKind.TRANSFER) return null
        val money = candidate.money ?: return null
        val reviewDate = candidate.date ?: return null
        return PendingBankDraft(
            id = UUID.randomUUID().toString(),
            bankName = "Voz",
            mode = candidate.kind.name,
            amount = money.amount.toStringExpanded(),
            currency = money.currency.value,
            note = if (candidate.description == transcript) spokenText.trim() else candidate.description,
            receivedAtEpochMs = now.toEpochMilliseconds(),
            profileId = context.profileId,
            reviewDate = reviewDate.toString(),
            reviewAccountId = candidate.accountId,
            reviewCategoryId = candidate.categoryId,
            source = "VOICE",
        )
    }
}
