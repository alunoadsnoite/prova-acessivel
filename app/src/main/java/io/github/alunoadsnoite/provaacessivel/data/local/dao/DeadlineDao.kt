package io.github.alunoadsnoite.provaacessivel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeadlineDao {
    @Query("SELECT * FROM deadlines WHERE examId = :examId ORDER BY sortOrder, id")
    fun observeByExam(examId: Long): Flow<List<DeadlineEntity>>

    @Query(
        """SELECT d.* FROM deadlines d JOIN exams e ON e.id = d.examId
           WHERE e.archivedAt IS NULL AND d.status != 'DONE' AND d.dueDate IS NOT NULL"""
    )
    fun observeOpenWithDueDate(): Flow<List<DeadlineEntity>>

    @Query(
        """SELECT d.* FROM deadlines d JOIN exams e ON e.id = d.examId
           WHERE e.archivedAt IS NULL AND d.status IN ('TODO', 'WAITING')
             AND d.dueDate IS NOT NULL"""
    )
    suspend fun openWithDueDate(): List<DeadlineEntity>

    @Query("SELECT * FROM deadlines WHERE examId = :examId ORDER BY sortOrder, id")
    suspend fun byExam(examId: Long): List<DeadlineEntity>

    @Query("SELECT * FROM deadlines WHERE id = :id")
    suspend fun byId(id: Long): DeadlineEntity?

    @Insert
    suspend fun insert(item: DeadlineEntity): Long

    @Insert
    suspend fun insertAll(items: List<DeadlineEntity>): List<Long>

    @Update
    suspend fun update(item: DeadlineEntity)

    @Query("DELETE FROM deadlines WHERE id = :id")
    suspend fun delete(id: Long)
}
