package io.github.alunoadsnoite.provaacessivel.data.repository

import androidx.room.withTransaction
import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineReminderEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamAccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamEntity
import io.github.alunoadsnoite.provaacessivel.domain.DEADLINE_TEMPLATES
import io.github.alunoadsnoite.provaacessivel.domain.defaultReminderKinds
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import io.github.alunoadsnoite.provaacessivel.notifications.ReminderScheduler
import java.time.Clock
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

interface ExamRepository {
    fun observeActive(): Flow<List<ExamEntity>>
    fun observeArchived(): Flow<List<ExamEntity>>
    fun observeAll(): Flow<List<ExamEntity>>
    fun observeById(id: Long): Flow<ExamEntity?>
    suspend fun byId(id: Long): ExamEntity?

    /**
     * Transação única: prova + cópia dos defaults para a junção como
     * REQUESTED (snapshot D1) + prazos do modelo escolhidos + lembretes.
     */
    suspend fun createExam(draft: ExamDraft, templateKeys: List<String>): Long
    suspend fun updateExam(id: Long, draft: ExamDraft)
    suspend fun archiveExam(id: Long)
    suspend fun restoreExam(id: Long)
    suspend fun deleteExam(id: Long, deleteDocumentsToo: Boolean)
}

class ExamRepositoryImpl(
    private val db: AppDatabase,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
    /** Apaga os `.enc` do cofre quando a pessoa escolhe excluir também. */
    private val deleteDocumentFiles: suspend (List<String>) -> Unit = {}
) : ExamRepository {

    override fun observeActive(): Flow<List<ExamEntity>> = db.examDao().observeActive()
    override fun observeArchived(): Flow<List<ExamEntity>> = db.examDao().observeArchived()
    override fun observeAll(): Flow<List<ExamEntity>> = db.examDao().observeAll()
    override fun observeById(id: Long): Flow<ExamEntity?> = db.examDao().observeById(id)
    override suspend fun byId(id: Long): ExamEntity? = db.examDao().byId(id)

    override suspend fun createExam(draft: ExamDraft, templateKeys: List<String>): Long {
        val now = clock.instant()
        val examId = db.withTransaction {
            val id = db.examDao().insert(draft.toEntity(now))
            val defaults = db.accommodationDao().defaults()
            defaults.forEachIndexed { index, acc ->
                db.accommodationDao().upsertJoin(
                    ExamAccommodationEntity(
                        examId = id,
                        accommodationId = acc.id,
                        state = AccommodationState.REQUESTED,
                        sortOrder = index,
                        updatedAt = now
                    )
                )
            }
            val chosen = DEADLINE_TEMPLATES.filter { it.key in templateKeys }
            chosen.forEachIndexed { index, template ->
                val deadlineId = db.deadlineDao().insert(
                    DeadlineEntity(
                        examId = id,
                        templateKey = template.key,
                        title = template.title,
                        dueZoneId = ZoneId.systemDefault().id,
                        sortOrder = index,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                db.reminderDao().insertAll(
                    defaultReminderKinds(template.key).map { kind ->
                        DeadlineReminderEntity(deadlineId = deadlineId, offsetKind = kind)
                    }
                )
            }
            id
        }
        scheduler.reconcileAll()
        return examId
    }

    override suspend fun updateExam(id: Long, draft: ExamDraft) {
        val current = db.examDao().byId(id) ?: return
        val now = clock.instant()
        db.examDao().update(
            current.copy(
                title = draft.title,
                organization = draft.organization,
                role = draft.role,
                board = draft.board,
                examAt = draft.examAt,
                examZoneId = draft.examZoneId,
                city = draft.city,
                venue = draft.venue,
                room = draft.room,
                editalReference = draft.editalReference,
                registrationNumber = draft.registrationNumber,
                competesAsPcd = draft.competesAsPcd,
                notes = draft.notes,
                updatedAt = now
            )
        )
    }

    override suspend fun archiveExam(id: Long) {
        db.examDao().archive(id, clock.instant())
        scheduler.reconcileAll()
    }

    override suspend fun restoreExam(id: Long) {
        db.examDao().restore(id, clock.instant())
        scheduler.reconcileAll()
    }

    override suspend fun deleteExam(id: Long, deleteDocumentsToo: Boolean) {
        // Ordem G7: cancelar trabalhos -> apagar prova (cascata) -> documentos.
        scheduler.cancelForExam(id)
        val documentIds = if (deleteDocumentsToo) {
            db.documentDao().byExam(id).map { it.id }
        } else {
            emptyList()
        }
        db.examDao().delete(id)
        documentIds.forEach { db.documentDao().delete(it) }
        deleteDocumentFiles(documentIds)
        scheduler.reconcileAll()
    }

    private fun ExamDraft.toEntity(now: java.time.Instant): ExamEntity = ExamEntity(
        title = title,
        organization = organization,
        role = role,
        board = board,
        examAt = examAt,
        examZoneId = examZoneId,
        city = city,
        venue = venue,
        room = room,
        editalReference = editalReference,
        registrationNumber = registrationNumber,
        competesAsPcd = competesAsPcd,
        notes = notes,
        createdAt = now,
        updatedAt = now
    )
}
