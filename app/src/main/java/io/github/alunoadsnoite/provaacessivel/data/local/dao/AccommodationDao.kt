package io.github.alunoadsnoite.provaacessivel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.github.alunoadsnoite.provaacessivel.data.local.entity.AccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamAccommodationEntity
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import java.time.Instant
import kotlinx.coroutines.flow.Flow

data class ExamAccommodationRow(
    val accommodationId: Long,
    val label: String,
    val description: String?,
    val state: AccommodationState,
    val sortOrder: Int
)

@Dao
interface AccommodationDao {
    @Query("SELECT * FROM accommodations ORDER BY sortOrder, label COLLATE NOCASE")
    fun observeCatalog(): Flow<List<AccommodationEntity>>

    @Query("SELECT * FROM accommodations ORDER BY sortOrder, label COLLATE NOCASE")
    suspend fun catalog(): List<AccommodationEntity>

    @Query("SELECT * FROM accommodations WHERE isDefault = 1 ORDER BY sortOrder, id")
    suspend fun defaults(): List<AccommodationEntity>

    @Query(
        """SELECT a.id AS accommodationId, a.label AS label,
                  a.description AS description, j.state AS state, j.sortOrder AS sortOrder
           FROM exam_accommodations j
           JOIN accommodations a ON a.id = j.accommodationId
           WHERE j.examId = :examId
           ORDER BY j.sortOrder, a.label COLLATE NOCASE"""
    )
    fun observeForExam(examId: Long): Flow<List<ExamAccommodationRow>>

    @Insert
    suspend fun insertCatalog(item: AccommodationEntity): Long

    @Insert
    suspend fun insertCatalogAll(items: List<AccommodationEntity>): List<Long>

    @Update
    suspend fun updateCatalog(item: AccommodationEntity)

    @Query("SELECT * FROM accommodations WHERE id = :id")
    suspend fun catalogById(id: Long): AccommodationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJoin(row: ExamAccommodationEntity)

    @Query(
        """UPDATE exam_accommodations SET state = :state, updatedAt = :at
           WHERE examId = :examId AND accommodationId = :accommodationId"""
    )
    suspend fun setState(
        examId: Long,
        accommodationId: Long,
        state: AccommodationState,
        at: Instant
    )

    @Query(
        """DELETE FROM exam_accommodations
           WHERE examId = :examId AND accommodationId = :accommodationId"""
    )
    suspend fun removeFromExam(examId: Long, accommodationId: Long)

    @Query("SELECT COUNT(*) FROM exam_accommodations WHERE accommodationId = :id")
    suspend fun usageCount(id: Long): Int

    /** Falha por RESTRICT se estiver em uso — comportamento esperado. */
    @Query("DELETE FROM accommodations WHERE id = :id")
    suspend fun deleteCatalog(id: Long)
}
