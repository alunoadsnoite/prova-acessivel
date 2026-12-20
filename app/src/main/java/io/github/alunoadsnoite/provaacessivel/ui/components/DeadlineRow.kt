package io.github.alunoadsnoite.provaacessivel.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.domain.deadline.DerivedStatus
import io.github.alunoadsnoite.provaacessivel.domain.deadline.daysUntilDue
import io.github.alunoadsnoite.provaacessivel.domain.deadline.deriveStatus
import io.github.alunoadsnoite.provaacessivel.domain.deadline.formatDue
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import java.time.Instant

fun statusIcon(status: DerivedStatus): String = when (status) {
    DerivedStatus.OVERDUE -> "⚠"
    DerivedStatus.TODAY -> "◉"
    DerivedStatus.UPCOMING -> "○"
    DerivedStatus.NO_DATE -> "?"
    DerivedStatus.DONE -> "✓"
    DerivedStatus.WAITING -> "…"
    DerivedStatus.REJECTED -> "✕"
}

@Composable
fun derivedStatusLabel(status: DerivedStatus): String = stringResource(
    when (status) {
        DerivedStatus.OVERDUE -> R.string.derived_overdue
        DerivedStatus.TODAY -> R.string.derived_today
        DerivedStatus.UPCOMING -> R.string.derived_upcoming
        DerivedStatus.NO_DATE -> R.string.derived_no_date
        DerivedStatus.DONE -> R.string.derived_done
        DerivedStatus.WAITING -> R.string.derived_waiting
        DerivedStatus.REJECTED -> R.string.derived_rejected
    }
)

@Composable
fun daysLabel(deadline: DeadlineEntity, now: Instant): String {
    val days = daysUntilDue(deadline, now)
        ?: return stringResource(R.string.days_no_date)
    return when {
        days == 0L -> stringResource(R.string.days_today)
        days == 1L -> stringResource(R.string.days_tomorrow)
        days > 1L -> stringResource(R.string.days_in, days.toInt())
        days == -1L -> stringResource(R.string.days_yesterday)
        else -> stringResource(R.string.days_ago, (-days).toInt())
    }
}

@Composable
fun DeadlineRow(
    deadline: DeadlineEntity,
    examLabel: String?,
    now: Instant,
    onMarkDone: (() -> Unit)?,
    onClick: (() -> Unit)?,
    onDelete: (() -> Unit)? = null
) {
    val derived = deriveStatus(deadline, now)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${statusIcon(derived)} ${deadline.title}",
                style = MaterialTheme.typography.titleMedium
            )
            if (examLabel != null) Text(examLabel)
            val due = formatDue(deadline)
            Text(
                if (due == null) {
                    "${stringResource(R.string.deadline_no_date)} — ${derivedStatusLabel(derived)}"
                } else {
                    "$due · ${daysLabel(deadline, now)} · ${derivedStatusLabel(derived)}"
                }
            )
            deadline.sourceNote?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(R.string.deadline_source, it))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onMarkDone != null && deadline.status == DeadlineStatus.TODO) {
                    OutlinedButton(
                        onClick = onMarkDone,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.deadline_mark_done)) }
                }
                if (onClick != null) {
                    TextButton(
                        onClick = onClick,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.edit)) }
                }
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            stringResource(R.string.deadline_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
