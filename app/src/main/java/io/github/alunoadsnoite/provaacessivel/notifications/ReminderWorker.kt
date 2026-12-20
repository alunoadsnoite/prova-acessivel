package io.github.alunoadsnoite.provaacessivel.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.alunoadsnoite.provaacessivel.ProvaAcessivelApplication
import io.github.alunoadsnoite.provaacessivel.data.local.DatabaseCompatibility
import io.github.alunoadsnoite.provaacessivel.data.local.checkDatabaseCompatibility
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ReminderDeliveryEntity
import io.github.alunoadsnoite.provaacessivel.domain.deadline.dueKey
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.DeliveryChannel
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import kotlinx.coroutines.flow.first

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val deadlineId = inputData.getLong(KEY_DEADLINE_ID, -1L)
        val kindName = inputData.getString(KEY_OFFSET_KIND)
        val expectedDueKey = inputData.getString(KEY_DUE_KEY)
        if (deadlineId < 0 || kindName == null || expectedDueKey == null) {
            return Result.success()
        }
        val kind = runCatching { OffsetKind.valueOf(kindName) }.getOrNull()
            ?: return Result.success()

        // Banco de teste antigo/corrompido: não tenta ler (o Room lançaria
        // exceção) e não apaga nada. A tela de abertura orienta a pessoa.
        if (checkDatabaseCompatibility(applicationContext) !=
            DatabaseCompatibility.COMPATIBLE
        ) {
            return Result.failure()
        }

        val container = (applicationContext as ProvaAcessivelApplication).container
        val db = container.database

        val prefs = container.preferences.preferences.first()
        if (!prefs.remindersEnabled) return Result.success()

        val deadline = db.deadlineDao().byId(deadlineId) ?: return Result.success()
        if (deadline.status == DeadlineStatus.DONE ||
            deadline.status == DeadlineStatus.REJECTED
        ) {
            return Result.success()
        }
        if (dueKey(deadline) != expectedDueKey) return Result.success()

        val exam = db.examDao().byId(deadline.examId) ?: return Result.success()
        if (exam.archivedAt != null) return Result.success()

        if (db.reminderDao().wasDelivered(deadlineId, kind, expectedDueKey)) {
            return Result.success()
        }

        // Sem permissão: não posta e NÃO marca entregue (banner D6 é a garantia).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val now = container.clock.instant()
        val notification = NotificationFactory.build(applicationContext, exam, deadline, now)
        val notificationId = (deadlineId * 10 + kind.ordinal).toInt()
        NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        db.reminderDao().markDelivered(
            ReminderDeliveryEntity(
                deadlineId = deadlineId,
                offsetKind = kind,
                dueKey = expectedDueKey,
                deliveredAt = now,
                channel = DeliveryChannel.NOTIFICATION
            )
        )
        return Result.success()
    }

    companion object {
        const val KEY_DEADLINE_ID = "deadline_id"
        const val KEY_OFFSET_KIND = "offset_kind"
        const val KEY_DUE_KEY = "due_key"

        fun uniqueName(deadlineId: Long, kind: OffsetKind): String =
            "reminder-$deadlineId-${kind.name}"
    }
}
