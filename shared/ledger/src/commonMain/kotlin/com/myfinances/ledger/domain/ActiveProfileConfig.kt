package com.myfinances.ledger.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reactive holder for the currently selected workspace/profile across the app.
 *
 * A `null` [activeProfileId] represents the global "All profiles" consolidated view;
 * any non-null ID filters Home, Accounts, Movements, and Quick Entry to that profile.
 */
class ActiveProfileConfig(
    initialProfileId: String? = Profile.DEFAULT_PROFILE_ID,
) {
    private val _activeProfileId = MutableStateFlow(initialProfileId)
    val activeProfileIdFlow: StateFlow<String?> = _activeProfileId.asStateFlow()

    val activeProfileId: String?
        get() = _activeProfileId.value

    fun selectProfile(profileId: String?) {
        _activeProfileId.value = profileId
    }
}
