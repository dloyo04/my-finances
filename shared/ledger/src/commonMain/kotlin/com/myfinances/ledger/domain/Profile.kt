package com.myfinances.ledger.domain

import com.myfinances.money.CurrencyCode

/**
 * A workspace/profile that partitions accounts and financial views (e.g. Personal, Business).
 *
 * Accounts belong to a single profile via [Account.profileId], preventing double-counting
 * when switching between an individual profile and the global "All profiles" view.
 */
data class Profile(
    val id: String,
    val name: String,
    val icon: String? = null,
    val defaultCurrency: CurrencyCode = CurrencyCode("USD"),
    val isArchived: Boolean = false,
) {
    companion object {
        const val DEFAULT_PROFILE_ID: String = "profile-personal"
        const val DEFAULT_PROFILE_NAME: String = "Personal"
    }

    init {
        require(name.isNotBlank()) { "Profile name must not be blank" }
    }
}
