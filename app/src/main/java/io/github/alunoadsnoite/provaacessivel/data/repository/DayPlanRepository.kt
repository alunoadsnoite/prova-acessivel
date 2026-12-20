package io.github.alunoadsnoite.provaacessivel.data.repository

import androidx.room.withTransaction
import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DayChecklistItemEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamDayPlanEntity
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.templateEntities
import io.github.alunoadsnoite.provaacessivel.domain.model.DaySection
import java.time.Clock
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

/** Campos editáveis do plano do dia; vazio vira null, nada é inventado. */
data class DayPlanDraft(
    val departureTime: LocalTime? = null,
    val arrivalTargetTime: LocalTime? = null,
    val transportNotes: String? = null,
    val venueNotes: String? = null,
    val sensoryPlan: String? = null,
    val planB: String? = null,
    val afterExamNotes: String? = null
)

interface DayPlanRepository {
    fun observePlan(examId: Long): Flow<ExamDayPlanEntity?>
    fun observeChecklist(examId: Long): Flow<List<DayChecklistItemEntity>>

    /** Cria o checklist do modelo só se a prova ainda não tiver nenhum item. */
    suspend fun ensureTemplate(examId: Long)
    suspend fun savePlan(examId: Long, draft: DayPlanDraft)
    suspend fun setDone(item: DayChecklistItemEntity, done: Boolean)
    suspend fun setEnabled(item: DayChecklistItemEntity, enabled: Boolean)
    suspend fun addItem(examId: Long, section: DaySection, label: String)
    suspend fun deleteItem(itemId: Long)
    suspend fun resetDone(examId: Long)
}

class DayPlanRepositoryImpl(
    private val db: AppDatabase,
    private val clock: Clock
) : DayPlanRepository {

    override fun observePlan(examId: Long): Flow<ExamDayPlanEntity?> =
        db.dayPlanDao().observePlan(examId)

    override fun observeChecklist(examId: Long): Flow<List<DayChecklistItemEntity>> =
        db.dayPlanDao().observeChecklist(examId)

    override suspend fun ensureTemplate(examId: Long) {
        db.withTransaction {
            if (db.dayPlanDao().countItems(examId) == 0) {
                db.dayPlanDao().insertItems(templateEntities(examId))
            }
        }
    }

    override suspend fun savePlan(examId: Long, draft: DayPlanDraft) {
        fun clean(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() }
        db.dayPlanDao().upsertPlan(
            ExamDayPlanEntity(
                examId = examId,
                departureTime = draft.departureTime,
                arrivalTargetTime = draft.arrivalTargetTime,
                transportNotes = clean(draft.transportNotes),
                venueNotes = clean(draft.venueNotes),
                sensoryPlan = clean(draft.sensoryPlan),
                planB = clean(draft.planB),
                afterExamNotes = clean(draft.afterExamNotes),
                updatedAt = clock.instant()
            )
        )
    }

    override suspend fun setDone(item: DayChecklistItemEntity, done: Boolean) {
        db.dayPlanDao().upsertItem(item.copy(done = done))
    }

    override suspend fun setEnabled(item: DayChecklistItemEntity, enabled: Boolean) {
        db.dayPlanDao().upsertItem(item.copy(enabled = enabled, done = if (enabled) item.done else false))
    }

    override suspend fun addItem(examId: Long, section: DaySection, label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val nextOrder = db.dayPlanDao().maxSortOrder(examId, section) + 1
        db.dayPlanDao().upsertItem(
            DayChecklistItemEntity(
                examId = examId,
                section = section,
                label = clean,
                sortOrder = nextOrder
            )
        )
    }

    override suspend fun deleteItem(itemId: Long) {
        db.dayPlanDao().deleteItem(itemId)
    }

    override suspend fun resetDone(examId: Long) {
        db.dayPlanDao().resetDone(examId)
    }
}
