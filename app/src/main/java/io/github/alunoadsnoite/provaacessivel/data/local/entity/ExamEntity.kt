package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.alunoadsnoite.provaacessivel.domain.model.PcdCompetition
import java.time.Instant

@Entity(
    tableName = "exams",
    indices = [Index("archivedAt"), Index("examAt")]
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val organization: String? = null,
    val role: String? = null,
    val board: String? = null,
    val examAt: Instant? = null,
    val examZoneId: String? = null,
    val city: String? = null,
    val venue: String? = null,
    val room: String? = null,
    val editalReference: String? = null,
    val registrationNumber: String? = null,
    val competesAsPcd: PcdCompetition = PcdCompetition.UNSPECIFIED,
    val notes: String? = null,
    val archivedAt: Instant? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)
