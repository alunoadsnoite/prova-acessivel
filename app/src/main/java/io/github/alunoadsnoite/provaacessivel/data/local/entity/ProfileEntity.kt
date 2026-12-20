package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

/** Linha única (id = 1). Preferências moram no DataStore, não aqui. */
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String? = null,
    val defaultCardPhrase: String = "",
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)
