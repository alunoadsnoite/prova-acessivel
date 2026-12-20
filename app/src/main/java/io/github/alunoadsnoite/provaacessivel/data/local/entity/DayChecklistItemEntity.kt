package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.alunoadsnoite.provaacessivel.domain.model.DaySection

@Entity(
    tableName = "day_checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("examId", "section", "sortOrder")]
)
data class DayChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val section: DaySection,
    val label: String,
    val enabled: Boolean = true,
    val done: Boolean = false,
    val sortOrder: Int = 0,
    val notes: String? = null
)
