package io.github.alunoadsnoite.provaacessivel.ui.deadlines

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.data.repository.DeadlineDraft
import io.github.alunoadsnoite.provaacessivel.data.repository.DeadlineSnapshot
import io.github.alunoadsnoite.provaacessivel.domain.defaultReminderKinds
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.DateField
import io.github.alunoadsnoite.provaacessivel.ui.components.LabeledField
import io.github.alunoadsnoite.provaacessivel.ui.components.OptionalTimeField
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
fun offsetKindLabel(kind: OffsetKind): String = stringResource(
    when (kind) {
        OffsetKind.D7 -> R.string.offset_d7
        OffsetKind.D3 -> R.string.offset_d3
        OffsetKind.D1 -> R.string.offset_d1
        OffsetKind.DAY -> R.string.offset_day
        OffsetKind.H2 -> R.string.offset_h2
    }
)

@Composable
fun deadlineStatusLabel(status: DeadlineStatus): String = stringResource(
    when (status) {
        DeadlineStatus.TODO -> R.string.status_todo
        DeadlineStatus.DONE -> R.string.status_done
        DeadlineStatus.WAITING -> R.string.status_waiting
        DeadlineStatus.REJECTED -> R.string.status_rejected
    }
)

@Composable
fun DeadlineFormScreen(
    container: AppContainer,
    examId: Long,
    deadlineId: Long?,
    onDone: () -> Unit,
    onDeleted: (DeadlineSnapshot) -> Unit
) {
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(deadlineId == null) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var time by remember { mutableStateOf<LocalTime?>(null) }
    var zoneId by remember { mutableStateOf(ZoneId.systemDefault().id) }
    var status by remember { mutableStateOf(DeadlineStatus.TODO) }
    var kinds by remember { mutableStateOf(defaultReminderKinds(null)) }
    var sourceNote by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var initialSnapshot by remember { mutableStateOf<String?>(null) }

    fun snapshot(): String = listOf(
        title, date?.toString().orEmpty(), time?.toString().orEmpty(),
        status.name, kinds.map { it.name }.sorted().joinToString(","),
        sourceNote, notes
    ).joinToString("|")

    LaunchedEffect(deadlineId) {
        if (deadlineId != null && !loaded) {
            val deadline = container.deadlineRepository.byId(deadlineId)
            if (deadline != null) {
                title = deadline.title
                date = deadline.dueDate
                time = deadline.dueTime
                zoneId = deadline.dueZoneId
                status = deadline.status
                kinds = container.deadlineRepository.reminderKindsOf(deadlineId)
                sourceNote = deadline.sourceNote.orEmpty()
                notes = deadline.notes.orEmpty()
            }
            loaded = true
        }
        if (loaded && initialSnapshot == null) initialSnapshot = snapshot()
    }
    LaunchedEffect(Unit) {
        if (deadlineId == null) initialSnapshot = snapshot()
    }

    val dirty = initialSnapshot != null && snapshot() != initialSnapshot
    fun tryCancel() {
        if (dirty) confirmDiscard = true else onDone()
    }
    BackHandler { tryCancel() }

    val errorTitle = stringResource(R.string.error_deadline_title)

    ScreenColumn {
        LabeledField(stringResource(R.string.field_deadline_title), title, { title = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateField(
                value = date,
                onValueChange = { date = it },
                label = stringResource(R.string.field_due_date),
                modifier = Modifier.weight(1.4f)
            )
            OptionalTimeField(
                value = time,
                onValueChange = { newTime ->
                    time = newTime
                    if (newTime == null) kinds = kinds - OffsetKind.H2
                },
                label = stringResource(R.string.field_due_time),
                modifier = Modifier.weight(1f)
            )
        }
        Text(stringResource(R.string.field_due_date_support))
        Text(
            stringResource(R.string.field_status),
            style = MaterialTheme.typography.titleMedium
        )
        DeadlineStatus.entries.forEach { option ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(selected = status == option) { status = option },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = status == option, onClick = { status = option })
                Text(deadlineStatusLabel(option))
            }
        }
        if (status == DeadlineStatus.REJECTED) {
            Text(stringResource(R.string.deadline_rejected_note))
        }
        Text(
            stringResource(R.string.field_reminders),
            style = MaterialTheme.typography.titleMedium
        )
        OffsetKind.entries.forEach { kind ->
            val enabled = kind != OffsetKind.H2 || time != null
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = kind in kinds,
                    onCheckedChange = { on ->
                        kinds = if (on) kinds + kind else kinds - kind
                    },
                    enabled = enabled,
                    modifier = Modifier.size(48.dp)
                )
                Text(offsetKindLabel(kind), Modifier.weight(1f))
            }
        }
        if (time == null) {
            Text(stringResource(R.string.reminder_h2_needs_time))
        }
        LabeledField(
            stringResource(R.string.field_source), sourceNote, { sourceNote = it },
            supporting = stringResource(R.string.field_source_support)
        )
        LabeledField(stringResource(R.string.field_notes), notes, { notes = it },
            singleLine = false)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        BigButton(stringResource(R.string.deadline_save)) {
            if (title.isBlank()) {
                error = errorTitle
            } else {
                error = null
                scope.launch {
                    container.deadlineRepository.save(
                        DeadlineDraft(
                            id = deadlineId,
                            examId = examId,
                            title = title,
                            dueDate = date,
                            dueTime = time,
                            dueZoneId = zoneId,
                            status = status,
                            sourceNote = sourceNote.trim().ifBlank { null },
                            notes = notes.trim().ifBlank { null },
                            reminderKinds = kinds
                        )
                    )
                    onDone()
                }
            }
        }
        if (deadlineId != null) {
            TextButton(
                onClick = { confirmDelete = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(
                    stringResource(R.string.deadline_delete),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        BigOutlinedButton(stringResource(R.string.cancel)) { tryCancel() }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onDone()
                }) { Text(stringResource(R.string.discard_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) {
                    Text(stringResource(R.string.discard_keep))
                }
            }
        )
    }

    if (confirmDelete && deadlineId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.deadline_delete_title)) },
            text = { Text(stringResource(R.string.deadline_delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        val snapshot = container.deadlineRepository.delete(deadlineId)
                        if (snapshot != null) onDeleted(snapshot) else onDone()
                    }
                }) { Text(stringResource(R.string.deadline_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
