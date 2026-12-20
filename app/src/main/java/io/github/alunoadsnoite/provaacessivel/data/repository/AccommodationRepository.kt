package io.github.alunoadsnoite.provaacessivel.data.repository

import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.local.dao.ExamAccommodationRow
import io.github.alunoadsnoite.provaacessivel.data.local.entity.AccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamAccommodationEntity
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import java.time.Clock
import kotlinx.coroutines.flow.Flow

interface AccommodationRepository {
    fun observeCatalog(): Flow<List<AccommodationEntity>>
    fun observeForExam(examId: Long): Flow<List<ExamAccommodationRow>>
    suspend fun addToExam(examId: Long, accommodationId: Long)
    suspend fun createCustomAndAdd(examId: Long, label: String)
    suspend fun setState(examId: Long, accommodationId: Long, state: AccommodationState)
    suspend fun removeFromExam(examId: Long, accommodationId: Long)
    suspend fun setDefault(accommodationId: Long, isDefault: Boolean)
    suspend fun createCustom(label: String): Long
    suspend fun rename(accommodationId: Long, label: String)
    suspend fun usageCount(accommodationId: Long): Int

    /** Lança se estiver em uso (RESTRICT); a UI mostra o aviso literal. */
    suspend fun deleteCatalog(accommodationId: Long)
}

class AccommodationRepositoryImpl(
    private val db: AppDatabase,
    private val clock: Clock
) : AccommodationRepository {

    override fun observeCatalog(): Flow<List<AccommodationEntity>> =
        db.accommodationDao().observeCatalog()

    override fun observeForExam(examId: Long): Flow<List<ExamAccommodationRow>> =
        db.accommodationDao().observeForExam(examId)

    override suspend fun addToExam(examId: Long, accommodationId: Long) {
        db.accommodationDao().upsertJoin(
            ExamAccommodationEntity(
                examId = examId,
                accommodationId = accommodationId,
                state = AccommodationState.REQUESTED,
                updatedAt = clock.instant()
            )
        )
    }

    override suspend fun createCustomAndAdd(examId: Long, label: String) {
        val id = createCustom(label)
        addToExam(examId, id)
    }

    override suspend fun setState(
        examId: Long,
        accommodationId: Long,
        state: AccommodationState
    ) {
        db.accommodationDao().setState(examId, accommodationId, state, clock.instant())
    }

    override suspend fun removeFromExam(examId: Long, accommodationId: Long) {
        db.accommodationDao().removeFromExam(examId, accommodationId)
    }

    override suspend fun setDefault(accommodationId: Long, isDefault: Boolean) {
        val item = db.accommodationDao().catalogById(accommodationId) ?: return
        db.accommodationDao().updateCatalog(item.copy(isDefault = isDefault))
    }

    override suspend fun createCustom(label: String): Long {
        val catalog = db.accommodationDao().catalog()
        return db.accommodationDao().insertCatalog(
            AccommodationEntity(
                label = label.trim(),
                isCustom = true,
                isDefault = false,
                sortOrder = (catalog.maxOfOrNull { it.sortOrder } ?: -1) + 1,
                createdAt = clock.instant()
            )
        )
    }

    override suspend fun rename(accommodationId: Long, label: String) {
        val item = db.accommodationDao().catalogById(accommodationId) ?: return
        db.accommodationDao().updateCatalog(item.copy(label = label.trim()))
    }

    override suspend fun usageCount(accommodationId: Long): Int =
        db.accommodationDao().usageCount(accommodationId)

    override suspend fun deleteCatalog(accommodationId: Long) {
        db.accommodationDao().deleteCatalog(accommodationId)
    }
}
