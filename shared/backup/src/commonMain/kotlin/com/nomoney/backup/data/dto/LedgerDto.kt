package com.nomoney.backup.data.dto

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.backup.data.serialization.BigDecimalSerializer
import com.nomoney.backup.data.serialization.InstantIsoSerializer
import com.nomoney.backup.data.serialization.LocalDateIsoSerializer
import com.nomoney.ledger.domain.Profile
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    val name: String,
    val icon: String? = null,
    val defaultCurrency: String = "USD",
    val isArchived: Boolean = false,
)

@Serializable
data class AccountDto(
    val id: String,
    val name: String,
    val accountType: String,
    val currency: String,
    val openingBalance: MoneyDto,
    @Serializable(with = LocalDateIsoSerializer::class)
    val openingDate: LocalDate,
    @Serializable(with = InstantIsoSerializer::class)
    val archivedAt: Instant? = null,
    val v2BankInstitutionId: String? = null,
    val v2BankAccountId: String? = null,
    val profileId: String = Profile.DEFAULT_PROFILE_ID,
)

@Serializable
data class PostingDto(
    val id: String,
    val ledgerEntryId: String,
    val accountId: String,
    @Serializable(with = BigDecimalSerializer::class)
    val amount: BigDecimal,
    val currency: String,
)

@Serializable
data class CategoryAllocationDto(
    val categoryId: String,
    val amount: MoneyDto,
)

@Serializable
data class LedgerEntryDto(
    val id: String,
    val entryType: String,
    val postings: List<PostingDto>,
    @Serializable(with = InstantIsoSerializer::class)
    val occurredAt: Instant,
    @Serializable(with = InstantIsoSerializer::class)
    val recordedAt: Instant,
    val payee: String? = null,
    val note: String? = null,
    val categoryId: String? = null,
    val incomeSourceId: String? = null,
    val externalId: String? = null,
    val reconciliationStatus: String,
    val sourceOfEntry: String,
    val recurringOccurrenceId: String? = null,
    @Serializable(with = InstantIsoSerializer::class)
    val archivedAt: Instant? = null,
    val categoryAllocations: List<CategoryAllocationDto> = emptyList(),
)

@Serializable
data class LedgerPayload(
    val accounts: List<AccountDto>,
    val entries: List<LedgerEntryDto>,
    val profiles: List<ProfileDto> = emptyList(),
)
