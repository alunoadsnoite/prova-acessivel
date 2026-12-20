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

    @Query("DELETE FROM day_checklist_items WHERE id = :id")
    suspend fun deleteItem(id: Long)
}
