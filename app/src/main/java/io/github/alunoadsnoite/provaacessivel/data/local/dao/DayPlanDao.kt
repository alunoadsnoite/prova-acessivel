package io.github.alunoadsnoite.provaacessivel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DayChecklistItemEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamDayPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DayPlanDao {
    @Query("SELECT * FROM exam_day_plans WHERE examId = :examId")
    fun observePlan(examId: Long): Flow<ExamDayPlanEntity?>

    @Query(
        """SELECT * FROM day_checklist_items WHERE examId = :examId
           ORDER BY section, sortOrder, id"""
    )
    fun observeChecklist(examId: Long): Flow<List<DayChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: ExamDayPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: DayChecklistItemEntity)

    @Insert
    suspend fun insertItems(items: List<DayChecklistItemEntity>)

    @Query("SELECT COUNT(*) FROM day_checklist_items WHERE examId = :examId")
    suspend fun countItems(examId: Long): Int

    @Query(
        """SELECT COALESCE(MAX(sortOrder), -1) FROM day_checklist_items
           WHERE examId = :examId AND section = :section"""
    )
    suspend fun maxSortOrder(
        examId: Long,
        section: io.github.alunoadsnoite.provaacessivel.domain.model.DaySection
    ): Int

    @Query("UPDATE day_checklist_items SET done = 0 WHERE examId = :examId")
    suspend fun resetDone(examId: Long)

    @Query("DELETE FROM day_checklist_items WHERE id = :id")
    suspend fun deleteItem(id: Long)
}
