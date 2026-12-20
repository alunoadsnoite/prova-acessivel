package io.github.alunoadsnoite.provaacessivel.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import io.github.alunoadsnoite.provaacessivel.MainActivity
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.data.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.data.ExamEntity
import io.github.alunoadsnoite.provaacessivel.domain.DeadlineLogic
import io.github.alunoadsnoite.provaacessivel.domain.DeadlineStatus
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private fun tag(deadlineId: Long) = "deadline-$deadlineId"

    /** (Re)agenda os lembretes futuros de um prazo. Sem permissão, só não notifica. */
    fun schedule(context: Context, exam: ExamEntity, deadline: DeadlineEntity) {
        cancel(context, deadline.id)
        if (exam.archived || !deadline.enabled) return
        if (DeadlineStatus.fromName(deadline.status) != DeadlineStatus.TODO) return
        val due = deadline.dueMillis ?: return
        val now = System.currentTimeMillis()
        val times = DeadlineLogic.reminderTimes(due, deadline.hasTime, deadline.offsets(), now)
        val workManager = WorkManager.getInstance(context)
        times.forEachIndexed { index, time ->
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(time - now, TimeUnit.MILLISECONDS)
                .addTag(tag(deadline.id))
                .setInputData(
                    workDataOf(
                        ReminderWorker.KEY_DEADLINE_ID to deadline.id,
                        ReminderWorker.KEY_TITLE to deadline.title,
                        ReminderWorker.KEY_EXAM_LABEL to "${exam.organization} / ${exam.role}",
                        ReminderWorker.KEY_DUE_MILLIS to due,
                        ReminderWorker.KEY_HAS_TIME to deadline.hasTime
                    )
                )
                .build()
            workManager.enqueueUniqueWork(
                "reminder-${deadline.id}-$index-$time",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    fun cancel(context: Context, deadlineId: Long) {
        WorkManager.getInstance(context).cancelAllWorkByTag(tag(deadlineId))
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val deadlineId = inputData.getLong(KEY_DEADLINE_ID, -1L)
        // Confere no banco: se já foi feito/excluído/arquivado, não notifica.
        val db = Room.databaseBuilder(
            applicationContext, AppDatabase::class.java, "prova-acessivel.db"
        ).build()
        try {
            val deadline = db.deadlineDao().byId(deadlineId) ?: return Result.success()
            if (!deadline.enabled) return Result.success()
            if (DeadlineStatus.fromName(deadline.status) != DeadlineStatus.TODO) {
                return Result.success()
            }
            val exam = db.examDao().byId(deadline.examId) ?: return Result.success()
            if (exam.archived) return Result.success()
            val profile = db.profileDao().get()
            if (profile != null && !profile.remindersEnabled) return Result.success()
        } finally {
            db.close()
        }

        val title = inputData.getString(KEY_TITLE) ?: "Prazo da prova"
        val examLabel = inputData.getString(KEY_EXAM_LABEL) ?: ""
        val due = inputData.getLong(KEY_DUE_MILLIS, 0L)
        val hasTime = inputData.getBoolean(KEY_HAS_TIME, false)
        val now = System.currentTimeMillis()
        val text = "$examLabel — ${DeadlineLogic.daysLabel(due, now)}, " +
            "${DeadlineLogic.formatDateTime(due, hasTime)}. Toque para conferir."

        showNotification(applicationContext, deadlineId, title, text)
        return Result.success()
    }

    private fun showNotification(context: Context, id: Long, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        manager.createNotificationChannel(channel)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            context, id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Prazo da prova: $title")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id.toInt(), notification)
    }

    companion object {
        const val CHANNEL_ID = "lembretes_prazo"
        const val KEY_DEADLINE_ID = "deadline_id"
        const val KEY_TITLE = "title"
        const val KEY_EXAM_LABEL = "exam_label"
        const val KEY_DUE_MILLIS = "due_millis"
        const val KEY_HAS_TIME = "has_time"
    }
}
