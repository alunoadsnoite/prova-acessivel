package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "deadlines",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("examId", "status"), Index("dueDate")]
)
data class DeadlineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val templateKey: String? = null,
    val title: String,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val dueZoneId: String,
    val status: DeadlineStatus = DeadlineStatus.TODO,
    val completedAt: Instant? = null,
    val sourceNote: String? = null,
    val notes: String? = null,
    val documentId: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Instant,
    val updatedAt: Instant
)
