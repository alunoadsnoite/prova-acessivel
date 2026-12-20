package io.github.alunoadsnoite.provaacessivel.ui.exams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.domain.deadline.formatExamAt
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn

private enum class ExamFilter { ACTIVE, ARCHIVED, ALL }

@Composable
fun ExamsScreen(
    container: AppContainer,
    onNewExam: () -> Unit,
    onOpenExam: (Long) -> Unit
) {
    val exams by container.examRepository.observeAll().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ExamFilter.ACTIVE) }

    val filtered = exams.filter { exam ->
        when (filter) {
            ExamFilter.ACTIVE -> exam.archivedAt == null
            ExamFilter.ARCHIVED -> exam.archivedAt != null
            ExamFilter.ALL -> true
        }
    }.filter { exam ->
        query.isBlank() ||
            exam.title.contains(query, ignoreCase = true) ||
            exam.organization.orEmpty().contains(query, ignoreCase = true) ||
            exam.role.orEmpty().contains(query, ignoreCase = true) ||
            exam.board.orEmpty().contains(query, ignoreCase = true)
    }

    ScreenColumn {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.exams_search_label)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filter == ExamFilter.ACTIVE,
                onClick = { filter = ExamFilter.ACTIVE },
                label = { Text(stringResource(R.string.exams_filter_active)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = filter == ExamFilter.ARCHIVED,
                onClick = { filter = ExamFilter.ARCHIVED },
                label = { Text(stringResource(R.string.exams_filter_archived)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = filter == ExamFilter.ALL,
                onClick = { filter = ExamFilter.ALL },
                label = { Text(stringResource(R.string.exams_filter_all)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
        if (filtered.isEmpty()) {
            Text(
                when {
                    exams.isEmpty() -> stringResource(R.string.exams_empty_none)
                    query.isNotBlank() ->
                        stringResource(R.string.exams_empty_search, query)
                    filter == ExamFilter.ARCHIVED ->
                        stringResource(R.string.exams_empty_archived)
                    else -> stringResource(R.string.exams_empty_here)
                }
            )
            if (query.isNotBlank()) {
                BigOutlinedButton(stringResource(R.string.exams_clear_search)) { query = "" }
            }
        }
        filtered.forEach { exam ->
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(exam.title, style = MaterialTheme.typography.titleMedium)
                    exam.board?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.exam_board, it))
                    }
                    val examAt = formatExamAt(exam.examAt, exam.examZoneId)
                    Text(
                        if (examAt != null) stringResource(R.string.exam_date_label, examAt)
                        else stringResource(R.string.exam_date_missing)
                    )
                    if (exam.archivedAt != null) {
                        Text(stringResource(R.string.exam_archived))
                    }
                    OutlinedButton(
                        onClick = { onOpenExam(exam.id) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.exam_open)) }
                }
            }
        }
        BigButton(stringResource(R.string.home_new_exam), onNewExam)
    }
}
