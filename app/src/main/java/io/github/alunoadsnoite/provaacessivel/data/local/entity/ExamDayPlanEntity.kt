package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalTime

/** Uso no Marco 4; schema já congelado no Marco 1. */
@Entity(
    tableName = "exam_day_plans",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ExamDayPlanEntity(
    @PrimaryKey val examId: Long,
    val departureTime: LocalTime? = null,
    val arrivalTargetTime: LocalTime? = null,
    val transportNotes: String? = null,
    val venueNotes: String? = null,
    val sensoryPlan: String? = null,
    val planB: String? = null,
    val afterExamNotes: String? = null,
    val updatedAt: Instant
)
