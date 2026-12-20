package io.github.alunoadsnoite.provaacessivel.ui.exams

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import io.github.alunoadsnoite.provaacessivel.domain.DEADLINE_TEMPLATES
import io.github.alunoadsnoite.provaacessivel.domain.model.PcdCompetition
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import kotlinx.coroutines.launch

@Composable
fun TemplatePickerScreen(
    container: AppContainer,
    draft: ExamDraft,
    onDone: (Long) -> Unit
) {
    var selected by remember {
        mutableStateOf(
            DEADLINE_TEMPLATES
                .filter { !it.pcdOnly || draft.competesAsPcd == PcdCompetition.YES }
                .map { it.key }
                .toSet()
        )
    }
    val scope = rememberCoroutineScope()

    ScreenColumn {
        Text(stringResource(R.string.template_intro))
        DEADLINE_TEMPLATES.forEach { template ->
            val checked = template.key in selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { on ->
                        selected = if (on) selected + template.key else selected - template.key
                    },
                    modifier = Modifier.size(48.dp)
                )
                Text(template.title, Modifier.weight(1f))
            }
        }
        BigButton(stringResource(R.string.template_use)) {
            scope.launch {
                val id = container.examRepository.createExam(draft, selected.toList())
                onDone(id)
            }
        }
        BigOutlinedButton(stringResource(R.string.template_none)) {
            scope.launch {
                val id = container.examRepository.createExam(draft, emptyList())
                onDone(id)
            }
        }
    }
}
