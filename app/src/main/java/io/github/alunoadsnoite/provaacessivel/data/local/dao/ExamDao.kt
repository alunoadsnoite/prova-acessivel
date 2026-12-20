package io.github.alunoadsnoite.provaacessivel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamEntity
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams WHERE archivedAt IS NULL ORDER BY createdAt DESC")
    fun observeActive(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE archivedAt IS NOT NULL ORDER BY archivedAt DESC")
    fun observeArchived(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams ORDER BY archivedAt IS NOT NULL, createdAt DESC")
    fun observeAll(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE id = :id")
    fun observeById(id: Long): Flow<ExamEntity?>

    @Query("SELECT * FROM exams WHERE id = :id")
    suspend fun byId(id: Long): ExamEntity?

    @Insert
    suspend fun insert(exam: ExamEntity): Long

    @Update
    suspend fun update(exam: ExamEntity)

    @Query("UPDATE exams SET archivedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun archive(id: Long, at: Instant)

    @Query("UPDATE exams SET archivedAt = NULL, updatedAt = :at WHERE id = :id")
    suspend fun restore(id: Long, at: Instant)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun delete(id: Long)
}
