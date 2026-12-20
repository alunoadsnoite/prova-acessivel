package io.github.alunoadsnoite.provaacessivel.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.github.alunoadsnoite.provaacessivel.MainActivity
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.inAppLanguage
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamEntity
import io.github.alunoadsnoite.provaacessivel.domain.deadline.daysUntilDue
import io.github.alunoadsnoite.provaacessivel.domain.deadline.formatDue
import java.time.Instant

object NotificationFactory {

    const val CHANNEL_ID = "prazos"

    fun ensureChannel(rawContext: Context) {
        val context = rawContext.inAppLanguage()
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    fun build(
        rawContext: Context,
        exam: ExamEntity,
        deadline: DeadlineEntity,
        now: Instant
    ): Notification {
        val context = rawContext.inAppLanguage()
        ensureChannel(context)
        val days = daysUntilDue(deadline, now)
        val daysText = when {
            days == null -> context.getString(R.string.days_no_date)
            days == 0L -> context.getString(R.string.days_today)
            days == 1L -> context.getString(R.string.days_tomorrow)
            days > 1L -> context.getString(R.string.days_in, days.toInt())
            days == -1L -> context.getString(R.string.days_yesterday)
            else -> context.getString(R.string.days_ago, (-days).toInt())
        }
        val examLabel = listOfNotNull(exam.organization, exam.role)
            .filter { it.isNotBlank() }
            .joinToString(" / ")
            .ifBlank { exam.title }
        val text = context.getString(
            R.string.notification_text,
            examLabel,
            daysText,
            formatDue(deadline).orEmpty()
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(MainActivity.EXTRA_EXAM_ID, exam.id)
            putExtra(MainActivity.EXTRA_DEADLINE_ID, deadline.id)
        }
        val pending = PendingIntent.getActivity(
            context,
            (deadline.id * 31 + exam.id).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.notification_title, deadline.title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
    }
}
