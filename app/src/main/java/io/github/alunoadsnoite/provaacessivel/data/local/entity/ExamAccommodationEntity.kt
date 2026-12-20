package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import java.time.Instant

/** Junção D1: estado único REQUESTED/APPROVED; solicitado nunca vira deferido. */
@Entity(
    tableName = "exam_accommodations",
    primaryKeys = ["examId", "accommodationId"],
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccommodationEntity::class,
            parentColumns = ["id"],
            childColumns = ["accommodationId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("accommodationId")]
)
data class ExamAccommodationEntity(
    val examId: Long,
    val accommodationId: Long,
    val state: AccommodationState,
    val sortOrder: Int = 0,
    val updatedAt: Instant
)
