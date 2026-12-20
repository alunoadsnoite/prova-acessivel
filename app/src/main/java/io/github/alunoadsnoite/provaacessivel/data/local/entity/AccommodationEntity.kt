package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

/** Catálogo de acomodações (D1). Sem UNIQUE(label): homônimo é permitido. */
@Entity(tableName = "accommodations")
data class AccommodationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val description: String? = null,
    val isCustom: Boolean,
    val isDefault: Boolean,
    val sortOrder: Int = 0,
    val createdAt: Instant
)
