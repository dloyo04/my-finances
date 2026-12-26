package com.nomoney.reporting.domain

import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.money.Money
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

data class SubscriptionSuggestion(
    val profileId: String,
    val payee: String,
    val amount: Money,
    val entryIds: List<String>,
)

object SubscriptionDetector {
    private val whitespace = Regex("""\s+""")
    private data class Charge(val date: LocalDate, val id: String)

    fun detect(
        profileId: String,
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        zone: TimeZone = TimeZone.currentSystemDefault(),
    ): List<SubscriptionSuggestion> {
        val owned = accounts.filter { it.profileId == profileId && it.archivedAt == null }.associateBy { it.id }
        val groups = mutableMapOf<Pair<String, Money>, MutableList<Charge>>()
        for (entry in entries.distinctBy { it.id }) {
            if (entry.entryType != EntryType.EXPENSE || entry.archivedAt != null ||
                entry.recurringOccurrenceId != null || entry.debtInfo != null) continue
            val posting = entry.postings.singleOrNull() ?: continue
            if (owned[posting.accountId]?.currency != posting.currency) continue
            val payee = entry.payee?.trim()?.lowercase()?.replace(whitespace, " ") ?: continue
            if (payee.isBlank()) continue
            val key = payee to Money(posting.amount.abs(), posting.currency)
            groups.getOrPut(key) { mutableListOf() }.add(Charge(entry.occurredAt.toLocalDateTime(zone).date, entry.id))
        }
        return groups.mapNotNull { (key, charges) ->
            val recent = charges.sortedBy { it.date }.takeLast(3)
            if (recent.size != 3) return@mapNotNull null
            // Anchor on the longest day so February does not shift the following month.
            val anchor = recent.indices.maxBy { recent[it].date.dayOfMonth }
            if (recent.indices.any { recent[it].date != recent[anchor].date + DatePeriod(months = it - anchor) }) {
                return@mapNotNull null
            }
            SubscriptionSuggestion(profileId, key.first, key.second, recent.map { it.id })
        }
    }
}
