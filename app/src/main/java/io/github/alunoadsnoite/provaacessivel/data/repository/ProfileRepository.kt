package io.github.alunoadsnoite.provaacessivel.data.repository

import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.local.entity.AccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ProfileEntity
import io.github.alunoadsnoite.provaacessivel.domain.DEFAULT_ACCOMMODATIONS
import java.time.Clock
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observe(): Flow<ProfileEntity?>
    suspend fun ensureProfileAndSeed()
    suspend fun save(
        displayName: String?,
        cardPhrase: String,
        emergencyContactName: String?,
        emergencyContactPhone: String?
    )
}

class ProfileRepositoryImpl(
    private val db: AppDatabase,
    private val clock: Clock
) : ProfileRepository {

    override fun observe(): Flow<ProfileEntity?> = db.profileDao().observe()

    override suspend fun ensureProfileAndSeed() {
        val now = clock.instant()
        if (db.profileDao().get() == null) {
            db.profileDao().upsert(ProfileEntity(createdAt = now, updatedAt = now))
        }
        if (db.accommodationDao().catalog().isEmpty()) {
            db.accommodationDao().insertCatalogAll(
                DEFAULT_ACCOMMODATIONS.mapIndexed { index, label ->
                    AccommodationEntity(
                        label = label,
                        isCustom = false,
                        isDefault = false,
                        sortOrder = index,
                        createdAt = now
                    )
                }
            )
        }
    }

    override suspend fun save(
        displayName: String?,
        cardPhrase: String,
        emergencyContactName: String?,
        emergencyContactPhone: String?
    ) {
        val now = clock.instant()
        val current = db.profileDao().get()
        db.profileDao().upsert(
            ProfileEntity(
                displayName = displayName,
                defaultCardPhrase = cardPhrase,
                emergencyContactName = emergencyContactName,
                emergencyContactPhone = emergencyContactPhone,
                createdAt = current?.createdAt ?: now,
                updatedAt = now
            )
        )
    }
}
