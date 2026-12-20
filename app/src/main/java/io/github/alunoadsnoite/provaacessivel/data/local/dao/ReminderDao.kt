package io.github.alunoadsnoite.provaacessivel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineReminderEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ReminderDeliveryEntity
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind

@Dao
interface ReminderDao {
    @Query("SELECT * FROM deadline_reminders WHERE deadlineId = :deadlineId")
    suspend fun remindersOf(deadlineId: Long): List<DeadlineReminderEntity>

    @Query("SELECT * FROM deadline_reminders WHERE enabled = 1")
    suspend fun allEnabled(): List<DeadlineReminderEntity>

    @Query("DELETE FROM deadline_reminders WHERE deadlineId = :deadlineId")
    suspend fun deleteForDeadline(deadlineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DeadlineReminderEntity>)

    @Query(
        """SELECT EXISTS(SELECT 1 FROM reminder_deliveries
           WHERE deadlineId = :deadlineId AND offsetKind = :kind AND dueKey = :dueKey)"""
    )
    suspend fun wasDelivered(deadlineId: Long, kind: OffsetKind, dueKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markDelivered(delivery: ReminderDeliveryEntity): Long
}
