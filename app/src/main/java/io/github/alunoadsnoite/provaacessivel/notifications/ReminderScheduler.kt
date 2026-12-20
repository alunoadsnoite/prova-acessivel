package io.github.alunoadsnoite.provaacessivel.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.preferences.PreferencesRepository
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import io.github.alunoadsnoite.provaacessivel.domain.reminder.ReminderTarget
import io.github.alunoadsnoite.provaacessivel.domain.reminder.reminderTargets
import java.time.Clock
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Única porta de agendar/cancelar lembretes (D5).
 * reconcileAll é idempotente: aplica o diff entre o desejado e o WorkManager.
 */
interface ReminderScheduler {
    suspend fun reconcileAll()
    suspend fun cancelForExam(examId: Long)
}

class ReminderReconciler(
    context: Context,
    private val db: AppDatabase,
    private val preferences: PreferencesRepository,
    private val clock: Clock
) : ReminderScheduler {

    private val appContext = context.applicationContext

    override suspend fun reconcileAll() {
        val workManager = WorkManager.getInstance(appContext)
        val prefs = preferences.preferences.first()
        if (!prefs.remindersEnabled) {
            workManager.cancelAllWorkByTag(TAG_ALL)
            return
        }
        val now = clock.instant()
        val deadlines = db.deadlineDao().openWithDueDate()
        val enabledByDeadline = db.reminderDao().allEnabled()
            .groupBy { it.deadlineId }
            .mapValues { (_, rows) -> rows.map { it.offsetKind }.toSet() }
        val desired = mutableMapOf<String, ReminderTarget>()
        val examIdByDeadline = deadlines.associate { it.id to it.examId }
        for (deadline in deadlines) {
            val kinds = enabledByDeadline[deadline.id].orEmpty()
            for (target in reminderTargets(deadline, kinds, now)) {
                desired[ReminderWorker.uniqueName(target.deadlineId, target.offsetKind)] = target
            }
        }

        val existing = withContext(Dispatchers.IO) {
            workManager.getWorkInfosByTag(TAG_ALL).get()
        }.filter { !it.state.isFinished }

        val existingNames = existing.mapNotNull { info ->
            info.tags.firstOrNull { it.startsWith(TAG_NAME_PREFIX) }
                ?.removePrefix(TAG_NAME_PREFIX)
        }.toSet()

        // Cancela o que não é mais desejado.
        for (name in existingNames) {
            if (name !in desired) {
                workManager.cancelUniqueWork(name)
            }
        }
        // Agenda o que falta ou mudou de dueKey; mantém o resto como está.
        for ((name, target) in desired) {
            val already = existing.any { info ->
                TAG_NAME_PREFIX + name in info.tags &&
                    TAG_DUEKEY_PREFIX + target.dueKey in info.tags &&
                    (info.state == WorkInfo.State.ENQUEUED || info.state == WorkInfo.State.RUNNING)
            }
            if (already) continue
            val delayMillis = (target.fireAt.toEpochMilli() - now.toEpochMilli())
                .coerceAtLeast(0)
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .addTag(TAG_ALL)
                .addTag(TAG_NAME_PREFIX + name)
                .addTag(TAG_DUEKEY_PREFIX + target.dueKey)
                .addTag(TAG_DEADLINE_PREFIX + target.deadlineId)
                .addTag(TAG_EXAM_PREFIX + (examIdByDeadline[target.deadlineId] ?: -1L))
                .setInputData(
                    workDataOf(
                        ReminderWorker.KEY_DEADLINE_ID to target.deadlineId,
                        ReminderWorker.KEY_OFFSET_KIND to target.offsetKind.name,
                        ReminderWorker.KEY_DUE_KEY to target.dueKey
                    )
                )
                .build()
            workManager.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
        }
    }

    override suspend fun cancelForExam(examId: Long) {
        WorkManager.getInstance(appContext).cancelAllWorkByTag(TAG_EXAM_PREFIX + examId)
    }

    companion object {
        const val TAG_ALL = "reminders"
        const val TAG_NAME_PREFIX = "reminder-name:"
        const val TAG_DUEKEY_PREFIX = "reminder-duekey:"
        const val TAG_DEADLINE_PREFIX = "reminder-deadline:"
        const val TAG_EXAM_PREFIX = "reminder-exam:"
    }
}
