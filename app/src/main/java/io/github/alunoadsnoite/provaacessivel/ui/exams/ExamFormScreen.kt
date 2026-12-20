package io.github.alunoadsnoite.provaacessivel.ui.exams

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import io.github.alunoadsnoite.provaacessivel.data.repository.ExamDraft
import io.github.alunoadsnoite.provaacessivel.domain.model.PcdCompetition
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
fun ExamFormScreen(
    container: AppContainer,
    examId: Long?,
    onSavedNew: (ExamDraft) -> Unit,
    onSavedEdit: (Long) -> Unit,
    onCancel: () -> Unit
) {
    val existing by if (examId != null) {
        container.examRepository.observeById(examId).collectAsState(initial = null)
    } else {
        remember { mutableStateOf(null) }
    }
    var loaded by remember { mutableStateOf(examId == null) }
    var title by remember { mutableStateOf("") }
    var organization by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var board by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var time by remember { mutableStateOf<LocalTime?>(null) }
    var city by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    var editalRef by remember { mutableStateOf("") }
    var regNumber by remember { mutableStateOf("") }
    var pcd by remember { mutableStateOf(PcdCompetition.UNSPECIFIED) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var initialSnapshot by remember { mutableStateOf<String?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun snapshot(): String = listOf(
        title, organization, role, board, date?.toString().orEmpty(),
        time?.toString().orEmpty(), city, venue, room, editalRef, regNumber,
        pcd.name, notes
    ).joinToString("|")

    LaunchedEffect(existing) {
        val exam = existing
        if (exam != null && !loaded) {
            title = exam.title
            organization = exam.organization.orEmpty()
            role = exam.role.orEmpty()
            board = exam.board.orEmpty()
            val zone = exam.examZoneId?.let {
                runCatching { ZoneId.of(it) }.getOrNull()
            } ?: ZoneId.systemDefault()
            date = exam.examAt?.atZone(zone)?.toLocalDate()
            time = exam.examAt?.atZone(zone)?.toLocalTime()
            city = exam.city.orEmpty()
            venue = exam.venue.orEmpty()
            room = exam.room.orEmpty()
            editalRef = exam.editalReference.orEmpty()
            regNumber = exam.registrationNumber.orEmpty()
            pcd = exam.competesAsPcd
            notes = exam.notes.orEmpty()
            loaded = true
        }
        if (loaded && initialSnapshot == null) {
            initialSnapshot = snapshot()
        }
    }
    LaunchedEffect(Unit) {
        if (examId == null) initialSnapshot = snapshot()
    }

    val dirty = initialSnapshot != null && snapshot() != initialSnapshot
    fun tryCancel() {
        if (dirty) confirmDiscard = true else onCancel()
    }
    BackHandler { tryCancel() }

    val errorOrganization = stringResource(R.string.error_organization)
    val errorRole = stringResource(R.string.error_role)

    ScreenColumn {
        Text(stringResource(R.string.exam_form_intro))
        LabeledField(
            stringResource(R.string.field_exam_title), title, { title = it },
            supporting = stringResource(R.string.field_exam_title_support)
        )
        LabeledField(stringResource(R.string.field_organization), organization, {
            organization = it
        })
        LabeledField(stringResource(R.string.field_role), role, { role = it })
        LabeledField(stringResource(R.string.field_board), board, { board = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateField(
                value = date,
                onValueChange = { date = it },
                label = stringResource(R.string.field_exam_date),
                modifier = Modifier.weight(1.4f)
            )
            OptionalTimeField(
                value = time,
                onValueChange = { time = it },
                label = stringResource(R.string.field_exam_time),
                modifier = Modifier.weight(1f)
            )
        }
        LabeledField(stringResource(R.string.field_city), city, { city = it })
        LabeledField(stringResource(R.string.field_venue), venue, { venue = it })
        LabeledField(stringResource(R.string.field_room), room, { room = it })
        LabeledField(
            stringResource(R.string.field_edital_ref), editalRef, { editalRef = it },
            supporting = stringResource(R.string.field_edital_ref_support)
        )
        LabeledField(
            stringResource(R.string.field_registration), regNumber, { regNumber = it },
            supporting = stringResource(R.string.field_registration_support)
        )
        Text(
            stringResource(R.string.field_pcd_question),
            style = MaterialTheme.typography.titleMedium
        )
        listOf(
            PcdCompetition.YES to stringResource(R.string.pcd_yes),
            PcdCompetition.NO to stringResource(R.string.pcd_no),
            PcdCompetition.UNSPECIFIED to stringResource(R.string.pcd_unspecified)
        ).forEach { (value, label) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(selected = pcd == value) { pcd = value },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = pcd == value, onClick = { pcd = value })
                Text(label)
            }
        }
        LabeledField(stringResource(R.string.field_notes), notes, { notes = it },
            singleLine = false)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        BigButton(stringResource(R.string.exam_save)) {
            when {
                organization.trim().length < 2 -> error = errorOrganization
                role.trim().length < 2 -> error = errorRole
                else -> {
                    error = null
                    val zone = ZoneId.systemDefault()
                    val examAt = date?.atTime(time ?: LocalTime.of(0, 0))
                        ?.atZone(zone)?.toInstant()
                    val draft = ExamDraft(
                        title = title.trim().ifBlank {
                            "${organization.trim()} — ${role.trim()}"
                        },
                        organization = organization.trim(),
                        role = role.trim(),
                        board = board.trim().ifBlank { null },
                        examAt = examAt,
                        examZoneId = if (date != null) zone.id else null,
                        city = city.trim().ifBlank { null },
                        venue = venue.trim().ifBlank { null },
                        room = room.trim().ifBlank { null },
                        editalReference = editalRef.trim().ifBlank { null },
                        registrationNumber = regNumber.trim().ifBlank { null },
                        competesAsPcd = pcd,
                        notes = notes.trim().ifBlank { null }
                    )
                    if (examId == null) {
                        onSavedNew(draft)
                    } else {
                        scope.launch {
                            container.examRepository.updateExam(examId, draft)
                            onSavedEdit(examId)
                        }
                    }
                }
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
                    onCancel()
                }) { Text(stringResource(R.string.discard_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) {
                    Text(stringResource(R.string.discard_keep))
                }
            }
        )
    }
}
