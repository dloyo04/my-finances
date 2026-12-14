package com.myfinances.ledger.db

import com.myfinances.ledger.domain.Profile
import com.myfinances.ledger.repository.ProfileRepository
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomProfileRepository(
    private val profileDao: ProfileDao,
) : ProfileRepository {

    override fun getActive(): Flow<List<Profile>> =
        profileDao.getActive().map { list -> list.map { it.toDomain() } }

    override fun getAll(): Flow<List<Profile>> =
        profileDao.getAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): Profile? =
        profileDao.getById(id)?.toDomain()

    override suspend fun create(profile: Profile) {
        profileDao.insert(profile.toEntity())
    }

    override suspend fun update(profile: Profile) {
        profileDao.update(profile.toEntity())
    }

    override suspend fun archive(id: String) {
        profileDao.archive(id)
    }

    override suspend fun ensureDefaultProfile() {
        profileDao.insertIgnore(
            ProfileEntity(
                id = Profile.DEFAULT_PROFILE_ID,
                name = Profile.DEFAULT_PROFILE_NAME,
                icon = null,
                defaultCurrency = "USD",
                isArchived = false,
            ),
        )
    }
}

private fun ProfileEntity.toDomain(): Profile = Profile(
    id = id,
    name = name,
    icon = icon,
    defaultCurrency = CurrencyCode(defaultCurrency),
    isArchived = isArchived,
)

private fun Profile.toEntity(): ProfileEntity = ProfileEntity(
    id = id,
    name = name,
    icon = icon,
    defaultCurrency = defaultCurrency.value,
    isArchived = isArchived,
)
