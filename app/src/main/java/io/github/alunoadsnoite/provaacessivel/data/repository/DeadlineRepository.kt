package io.github.alunoadsnoite.provaacessivel.data.repository

import androidx.room.withTransaction
import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineReminderEntity
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import io.github.alunoadsnoite.provaacessivel.notifications.ReminderScheduler
import java.time.Clock
import kotlinx.coroutines.flow.Flow

data class DeadlineSnapshot(
    val deadline: DeadlineEntity,
    val reminders: List<DeadlineReminderEntity>
)

interface DeadlineRepository {
    fun observeByExam(examId: Long): Flow<List<DeadlineEntity>>
    fun observeOpenWithDueDate(): Flow<List<DeadlineEntity>>
    suspend fun byId(id: Long): DeadlineEntity?
    suspend fun reminderKindsOf(deadlineId: Long): Set<OffsetKind>

    /** Valida, grava prazo + lembretes (replaceAll transacional) e reconcilia. */
    suspend fun save(draft: DeadlineDraft): Long
    suspend fun markDone(id: Long)
    suspend fun reopen(id: Long)
    suspend fun delete(id: Long): DeadlineSnapshot?
    suspend fun restore(snapshot: DeadlineSnapshot)
}

class DeadlineRepositoryImpl(
    private val db: AppDatabase,
    private val scheduler: ReminderScheduler,
    private val clock: Clock
) : DeadlineRepository {

    override fun observeByExam(examId: Long): Flow<List<DeadlineEntity>> =
        db.deadlineDao().observeByExam(examId)

    override fun observeOpenWithDueDate(): Flow<List<DeadlineEntity>> =
        db.deadlineDao().observeOpenWithDueDate()

    override suspend fun byId(id: Long): DeadlineEntity? = db.deadlineDao().byId(id)

    override suspend fun reminderKindsOf(deadlineId: Long): Set<OffsetKind> =
        db.reminderDao().remindersOf(deadlineId)
            .filter { it.enabled }
            .map { it.offsetKind }
            .toSet()

    override suspend fun save(draft: DeadlineDraft): Long {
        require(draft.title.isNotBlank()) { "Título do prazo vazio" }
        require(OffsetKind.H2 !in draft.reminderKinds || draft.dueTime != null) {
            "Lembrete de 2 horas exige hora limite"
        }
        val now = clock.instant()
        val id = db.withTransaction {
            val existing = draft.id?.let { db.deadlineDao().byId(it) }
            val entity = DeadlineEntity(
                id = existing?.id ?: 0,
                examId = draft.examId,
                templateKey = draft.templateKey ?: existing?.templateKey,
                title = draft.title.trim(),
                dueDate = draft.dueDate,
                dueTime = draft.dueTime,
                dueZoneId = draft.dueZoneId,
                status = draft.status,
                completedAt = when {
                    draft.status == DeadlineStatus.DONE -> existing?.completedAt ?: now
                    else -> null
                },
                sourceNote = draft.sourceNote,
                notes = draft.notes,
                documentId = existing?.documentId,
                sortOrder = existing?.sortOrder ?: 0,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            val savedId = if (existing == null) {
                db.deadlineDao().insert(entity)
            } else {
                db.deadlineDao().update(entity)
                entity.id
            }
            db.reminderDao().deleteForDeadline(savedId)
            db.reminderDao().insertAll(
                draft.reminderKinds.map { kind ->
                    DeadlineReminderEntity(deadlineId = savedId, offsetKind = kind)
                }
            )
            savedId
        }
        scheduler.reconcileAll()
        return id
    }

    override suspend fun markDone(id: Long) {
        val item = db.deadlineDao().byId(id) ?: return
        val now = clock.instant()
        db.deadlineDao().update(
            item.copy(status = DeadlineStatus.DONE, completedAt = now, updatedAt = now)
        )
        scheduler.reconcileAll()
    }

    override suspend fun reopen(id: Long) {
        val item = db.deadlineDao().byId(id) ?: return
        db.deadlineDao().update(
            item.copy(
                status = DeadlineStatus.TODO,
                completedAt = null,
                updatedAt = clock.instant()
            )
        )
        scheduler.reconcileAll()
    }

    override suspend fun delete(id: Long): DeadlineSnapshot? {
        val item = db.deadlineDao().byId(id) ?: return null
        val reminders = db.reminderDao().remindersOf(id)
        db.deadlineDao().delete(id)
        scheduler.reconcileAll()
        return DeadlineSnapshot(item, reminders)
    }

    override suspend fun restore(snapshot: DeadlineSnapshot) {
        db.withTransaction {
            db.deadlineDao().insert(snapshot.deadline)
            db.reminderDao().insertAll(
                snapshot.reminders.map { it.copy(id = 0) }
            )
        }
        scheduler.reconcileAll()
    }
}
