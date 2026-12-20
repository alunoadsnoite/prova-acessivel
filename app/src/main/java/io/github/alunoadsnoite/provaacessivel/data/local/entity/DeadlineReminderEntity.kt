package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind

@Entity(
    tableName = "deadline_reminders",
    foreignKeys = [
        ForeignKey(
            entity = DeadlineEntity::class,
            parentColumns = ["id"],
            childColumns = ["deadlineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["deadlineId", "offsetKind"], unique = true)]
)
data class DeadlineReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deadlineId: Long,
    val offsetKind: OffsetKind,
    val enabled: Boolean = true
)
