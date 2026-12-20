package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import io.github.alunoadsnoite.provaacessivel.domain.model.DeliveryChannel
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import java.time.Instant

/** Deduplicação persistida de lembretes (D5). */
@Entity(
    tableName = "reminder_deliveries",
    primaryKeys = ["deadlineId", "offsetKind", "dueKey"],
    foreignKeys = [
        ForeignKey(
            entity = DeadlineEntity::class,
            parentColumns = ["id"],
            childColumns = ["deadlineId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReminderDeliveryEntity(
    val deadlineId: Long,
    val offsetKind: OffsetKind,
    val dueKey: String,
    val deliveredAt: Instant,
    val channel: DeliveryChannel
)
