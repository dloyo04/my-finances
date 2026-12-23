package com.nomoney.backup.data.dto

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.backup.data.serialization.BigDecimalSerializer
import com.nomoney.backup.data.serialization.InstantIsoSerializer
import com.nomoney.backup.data.serialization.LocalDateIsoSerializer
import com.nomoney.ledger.domain.Profile
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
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
    val displayCurrency: String? = null,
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
data class DebtInfoDto(
    val direction: String,
    val counterpartyName: String,
    val status: String,
    @Serializable(with = InstantIsoSerializer::class)
    val settledAt: Instant?,
)

@OptIn(ExperimentalSerializationApi::class)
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
    val tags: List<String>? = null,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val debtInfo: DebtInfoDto? = null,
    @kotlinx.serialization.Transient
    val debtInfoKnown: Boolean = true,
)

@Serializable
data class DebtCommitmentDto(
    val id: String,
    val profileId: String = Profile.DEFAULT_PROFILE_ID,
    val direction: String,
    val counterpartyName: String,
    @Serializable(with = BigDecimalSerializer::class)
    val promisedAmount: BigDecimal,
    val currency: String,
    val revision: Long = 0L,
    @Serializable(with = InstantIsoSerializer::class)
    val archivedAt: Instant? = null,
)

@Serializable
data class ConfirmedDebtRateDto(
    val baseCurrency: String,
    val quoteCurrency: String,
    @Serializable(with = BigDecimalSerializer::class)
    val rate: BigDecimal,
)

@Serializable
data class DebtMovementDto(
    val id: String,
    val commitmentId: String,
    val ledgerEntryId: String,
    val kind: String,
    val actualAmount: MoneyDto,
    val commitmentAmount: MoneyDto,
    val confirmedRate: ConfirmedDebtRateDto? = null,
)

@Serializable
data class LedgerPayload(
    val accounts: List<AccountDto>,
    val entries: List<LedgerEntryDto>,
    val profiles: List<ProfileDto> = emptyList(),
    val debtCommitments: List<DebtCommitmentDto> = emptyList(),
    val debtMovements: List<DebtMovementDto> = emptyList(),
)
