package io.github.alunoadsnoite.provaacessivel.ui.exams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import io.github.alunoadsnoite.provaacessivel.data.repository.DeadlineSnapshot
import io.github.alunoadsnoite.provaacessivel.domain.deadline.DerivedStatus
import io.github.alunoadsnoite.provaacessivel.domain.deadline.deriveStatus
import io.github.alunoadsnoite.provaacessivel.domain.deadline.dueInstant
import io.github.alunoadsnoite.provaacessivel.domain.deadline.formatExamAt
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.DeadlineRow
import io.github.alunoadsnoite.provaacessivel.ui.components.LabeledField
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import io.github.alunoadsnoite.provaacessivel.ui.components.SectionTitle
import io.github.alunoadsnoite.provaacessivel.ui.components.derivedStatusLabel
import kotlinx.coroutines.launch

@Composable
fun ExamDetailScreen(
    container: AppContainer,
    examId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNewDeadline: () -> Unit,
    onEditDeadline: (Long) -> Unit,
    onOpenCard: () -> Unit,
    onOpenDayPlan: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onDeadlineDeleted: (DeadlineSnapshot) -> Unit
) {
    val exam by container.examRepository.observeById(examId).collectAsState(initial = null)
    val deadlines by container.deadlineRepository.observeByExam(examId)
        .collectAsState(initial = emptyList())
    val accommodations by container.accommodationRepository.observeForExam(examId)
        .collectAsState(initial = emptyList())
    val catalog by container.accommodationRepository.observeCatalog()
        .collectAsState(initial = emptyList())
    val documents by container.documentRepository.observeByExam(examId)
        .collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var deleteDocumentsToo by remember { mutableStateOf(false) }
    var showCatalog by remember { mutableStateOf(false) }
    var newAccommodation by remember { mutableStateOf("") }

    val current = exam
    if (current == null) {
        ScreenColumn { Text(stringResource(R.string.loading)) }
        return
    }

    val now = container.clock.instant()
    val groups = listOf(
        DerivedStatus.OVERDUE, DerivedStatus.TODAY, DerivedStatus.UPCOMING,
        DerivedStatus.WAITING, DerivedStatus.REJECTED, DerivedStatus.NO_DATE,
        DerivedStatus.DONE
    )

    ScreenColumn {
        SectionTitle(current.title)
        current.board?.takeIf { it.isNotBlank() }?.let {
            Text(stringResource(R.string.exam_board, it))
        }
        val examAt = formatExamAt(current.examAt, current.examZoneId)
        Text(
            if (examAt != null) stringResource(R.string.exam_date_label, examAt)
            else stringResource(R.string.exam_date_missing)
        )
        val place = listOfNotNull(current.venue, current.city)
            .filter { it.isNotBlank() }
            .joinToString(" — ")
        if (place.isNotBlank()) Text(stringResource(R.string.exam_place, place))
        current.room?.takeIf { it.isNotBlank() }?.let {
            Text(stringResource(R.string.exam_room, it))
        }
        if (current.archivedAt != null) {
            Text(stringResource(R.string.exam_archived_note))
        }

        SectionTitle(stringResource(R.string.section_deadlines))
        if (deadlines.isEmpty()) {
            Text(stringResource(R.string.deadlines_empty))
        }
        groups.forEach { group ->
            val items = deadlines
                .filter { deriveStatus(it, now) == group }
                .sortedWith(
                    compareBy(
                        { dueInstant(it) ?: java.time.Instant.MAX },
                        { it.sortOrder },
                        { it.id }
                    )
                )
            if (items.isNotEmpty()) {
                Text(
                    derivedStatusLabel(group),
                    style = MaterialTheme.typography.titleMedium
                )
                items.forEach { deadline ->
                    DeadlineRow(
                        deadline = deadline,
                        examLabel = null,
                        now = now,
                        onMarkDone = {
                            scope.launch {
                                container.deadlineRepository.markDone(deadline.id)
                            }
                        },
                        onClick = { onEditDeadline(deadline.id) },
                        onDelete = {
                            scope.launch {
                                container.deadlineRepository.delete(deadline.id)
                                    ?.let(onDeadlineDeleted)
                            }
                        }
                    )
                }
            }
        }
        BigButton(stringResource(R.string.deadline_add), onNewDeadline)

        SectionTitle(stringResource(R.string.section_accommodations))
        Text(stringResource(R.string.accommodations_intro))
        if (accommodations.isEmpty()) {
            Text(stringResource(R.string.accommodations_empty))
        }
        accommodations.forEach { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(row.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(
                            if (row.state == AccommodationState.APPROVED) {
                                R.string.accommodation_approved
                            } else {
                                R.string.accommodation_requested
                            }
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    container.accommodationRepository.setState(
                                        examId,
                                        row.accommodationId,
                                        if (row.state == AccommodationState.APPROVED) {
                                            AccommodationState.REQUESTED
                                        } else {
                                            AccommodationState.APPROVED
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                stringResource(
                                    if (row.state == AccommodationState.APPROVED) {
                                        R.string.accommodation_back_to_requested
                                    } else {
                                        R.string.accommodation_mark_approved
                                    }
                                )
                            )
                        }
                        TextButton(
                            onClick = {
                                scope.launch {
                                    container.accommodationRepository.removeFromExam(
                                        examId, row.accommodationId
                                    )
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.remove)) }
                    }
                }
            }
        }
        BigOutlinedButton(stringResource(R.string.accommodation_add_from_catalog)) {
            showCatalog = true
        }
        LabeledField(
            stringResource(R.string.accommodation_other),
            newAccommodation,
            { newAccommodation = it }
        )
        BigOutlinedButton(stringResource(R.string.accommodation_add)) {
            if (newAccommodation.isNotBlank()) {
                scope.launch {
                    container.accommodationRepository.createCustomAndAdd(
                        examId, newAccommodation
                    )
                    newAccommodation = ""
                }
            }
        }
        BigButton(stringResource(R.string.card_open), onOpenCard)
        BigButton(stringResource(R.string.day_plan_open), onOpenDayPlan)

        SectionTitle(stringResource(R.string.section_documents))
        if (documents.isEmpty()) {
            Text(stringResource(R.string.exam_documents_empty))
        } else {
            documents.forEach { doc ->
                BigOutlinedButton(doc.displayName) { onOpenDocument(doc.id) }
            }
        }

        current.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            SectionTitle(stringResource(R.string.section_exam_notes))
            Text(notes)
        }

        BigOutlinedButton(stringResource(R.string.exam_edit), onEdit)
        BigOutlinedButton(
            stringResource(
                if (current.archivedAt != null) R.string.exam_restore
                else R.string.exam_archive
            )
        ) {
            scope.launch {
                if (current.archivedAt != null) {
                    container.examRepository.restoreExam(examId)
                } else {
                    container.examRepository.archiveExam(examId)
                }
            }
        }
        TextButton(
            onClick = { confirmDelete = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Text(
                stringResource(R.string.exam_delete),
                color = MaterialTheme.colorScheme.error
            )
        }
        BigOutlinedButton(stringResource(R.string.back), onBack)
    }

    if (showCatalog) {
        val inExam = accommodations.map { it.accommodationId }.toSet()
        val available = catalog.filter { it.id !in inExam }
        AlertDialog(
            onDismissRequest = { showCatalog = false },
            title = { Text(stringResource(R.string.accommodation_add_from_catalog)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (available.isEmpty()) {
                        Text(stringResource(R.string.accommodation_catalog_empty))
                    }
                    available.forEach { item ->
                        TextButton(
                            onClick = {
                                scope.launch {
                                    container.accommodationRepository.addToExam(
                                        examId, item.id
                                    )
                                }
                                showCatalog = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) { Text(item.label) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCatalog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.exam_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.exam_delete_text))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = deleteDocumentsToo,
                            onCheckedChange = { deleteDocumentsToo = it }
                        )
                        Text(
                            stringResource(R.string.exam_delete_documents),
                            Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        container.examRepository.deleteExam(examId, deleteDocumentsToo)
                        onBack()
                    }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
