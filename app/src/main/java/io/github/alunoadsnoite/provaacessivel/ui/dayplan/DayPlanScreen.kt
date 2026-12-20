package io.github.alunoadsnoite.provaacessivel.ui.dayplan

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DayChecklistItemEntity
import io.github.alunoadsnoite.provaacessivel.data.repository.DayPlanDraft
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.dayPlanShareText
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.dayProgress
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.groupBySection
import io.github.alunoadsnoite.provaacessivel.domain.model.DaySection
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.LabeledField
import io.github.alunoadsnoite.provaacessivel.ui.components.OptionalTimeField
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import io.github.alunoadsnoite.provaacessivel.ui.components.SectionTitle
import java.time.LocalTime
import kotlinx.coroutines.launch

@Composable
fun daySectionLabel(section: DaySection): String = stringResource(
    when (section) {
        DaySection.BEFORE -> R.string.day_section_before
        DaySection.TRAVEL -> R.string.day_section_travel
        DaySection.ARRIVAL -> R.string.day_section_arrival
        DaySection.DURING -> R.string.day_section_during
        DaySection.AFTER -> R.string.day_section_after
    }
)

/**
 * Plano do dia por prova (Marco 4): horários/trajeto, chegada, durante,
 * plano B, depois e checklist marcável do modelo editável.
 * Checklist grava na hora; campos do plano gravam no botão Salvar.
 */
@Composable
fun DayPlanScreen(
    container: AppContainer,
    examId: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exam by container.examRepository.observeById(examId).collectAsState(initial = null)
    val plan by container.dayPlanRepository.observePlan(examId).collectAsState(initial = null)
    val items by container.dayPlanRepository.observeChecklist(examId)
        .collectAsState(initial = emptyList())

    LaunchedEffect(examId) {
        container.dayPlanRepository.ensureTemplate(examId)
    }

    var departure by remember { mutableStateOf<LocalTime?>(null) }
    var arrival by remember { mutableStateOf<LocalTime?>(null) }
    var transport by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var sensory by remember { mutableStateOf("") }
    var planB by remember { mutableStateOf("") }
    var after by remember { mutableStateOf("") }
    var loadedFor by remember { mutableStateOf<Long?>(null) }
    var savedNote by remember { mutableStateOf(false) }
    var newItem by remember { mutableStateOf("") }
    var newItemSection by remember { mutableStateOf(DaySection.BEFORE) }

    // Carrega os campos uma vez por prova, sem sobrescrever edição em curso.
    if (loadedFor != examId && plan != null) {
        loadedFor = examId
        departure = plan?.departureTime
        arrival = plan?.arrivalTargetTime
        transport = plan?.transportNotes ?: ""
        venue = plan?.venueNotes ?: ""
        sensory = plan?.sensoryPlan ?: ""
        planB = plan?.planB ?: ""
        after = plan?.afterExamNotes ?: ""
    } else if (loadedFor == null && plan == null) {
        // Sem plano salvo ainda: campos vazios são o estado inicial válido.
        loadedFor = examId
    }

    val progress = dayProgress(items)
    val sectionLabels = DaySection.entries.associateWith { daySectionLabel(it) }

    ScreenColumn {
        SectionTitle(exam?.title ?: stringResource(R.string.title_day_plan))
        Text(stringResource(R.string.day_plan_intro))
        Text(
            stringResource(R.string.day_plan_progress, progress.done, progress.total),
            style = MaterialTheme.typography.titleMedium
        )

        SectionTitle(stringResource(R.string.day_plan_section_times))
        OptionalTimeField(
            value = departure,
            onValueChange = { departure = it; savedNote = false },
            label = stringResource(R.string.day_plan_departure)
        )
        OptionalTimeField(
            value = arrival,
            onValueChange = { arrival = it; savedNote = false },
            label = stringResource(R.string.day_plan_arrival)
        )
        LabeledField(
            stringResource(R.string.day_plan_transport), transport,
            { transport = it; savedNote = false },
            singleLine = false,
            supporting = stringResource(R.string.day_plan_transport_support)
        )
        LabeledField(
            stringResource(R.string.day_plan_venue), venue,
            { venue = it; savedNote = false },
            singleLine = false,
            supporting = stringResource(R.string.day_plan_venue_support)
        )
        LabeledField(
            stringResource(R.string.day_plan_sensory), sensory,
            { sensory = it; savedNote = false },
            singleLine = false,
            supporting = stringResource(R.string.day_plan_sensory_support)
        )
        LabeledField(
            stringResource(R.string.day_plan_plan_b), planB,
            { planB = it; savedNote = false },
            singleLine = false,
            supporting = stringResource(R.string.day_plan_plan_b_support)
        )
        LabeledField(
            stringResource(R.string.day_plan_after), after,
            { after = it; savedNote = false },
            singleLine = false,
            supporting = stringResource(R.string.day_plan_after_support)
        )
        BigButton(stringResource(R.string.day_plan_save)) {
            scope.launch {
                container.dayPlanRepository.savePlan(
                    examId,
                    DayPlanDraft(
                        departureTime = departure,
                        arrivalTargetTime = arrival,
                        transportNotes = transport,
                        venueNotes = venue,
                        sensoryPlan = sensory,
                        planB = planB,
                        afterExamNotes = after
                    )
                )
                savedNote = true
            }
        }
        if (savedNote) Text(stringResource(R.string.day_plan_saved))

        SectionTitle(stringResource(R.string.day_plan_checklist))
        Text(stringResource(R.string.day_plan_checklist_intro))
        groupBySection(items).forEach { (section, sectionItems) ->
            Text(
                sectionLabels.getValue(section),
                style = MaterialTheme.typography.titleMedium
            )
            sectionItems.forEach { item ->
                DayItemRow(
                    item = item,
                    onToggleDone = { done ->
                        scope.launch { container.dayPlanRepository.setDone(item, done) }
                    },
                    onToggleEnabled = {
                        scope.launch {
                            container.dayPlanRepository.setEnabled(item, !item.enabled)
                        }
                    },
                    onDelete = {
                        scope.launch { container.dayPlanRepository.deleteItem(item.id) }
                    }
                )
            }
        }

        LabeledField(
            stringResource(R.string.day_item_new), newItem, { newItem = it }
        )
        Text(
            stringResource(R.string.day_item_section),
            style = MaterialTheme.typography.titleMedium
        )
        DaySection.entries.forEach { section ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = newItemSection == section,
                        role = Role.RadioButton
                    ) { newItemSection = section },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = newItemSection == section,
                    onCheckedChange = null
                )
                Text(sectionLabels.getValue(section), Modifier.padding(start = 8.dp))
            }
        }
        BigOutlinedButton(stringResource(R.string.day_item_add)) {
            if (newItem.isNotBlank()) {
                scope.launch {
                    container.dayPlanRepository.addItem(examId, newItemSection, newItem)
                    newItem = ""
                }
            }
        }
        BigOutlinedButton(stringResource(R.string.day_plan_reset)) {
            scope.launch { container.dayPlanRepository.resetDone(examId) }
        }
        BigOutlinedButton(stringResource(R.string.day_plan_share)) {
            val text = dayPlanShareText(
                examTitle = exam?.title ?: "",
                plan = plan,
                items = items,
                sectionLabel = { sectionLabels.getValue(it) }
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(
                Intent.createChooser(
                    intent,
                    context.getString(R.string.day_plan_share_chooser)
                )
            )
        }
        BigOutlinedButton(stringResource(R.string.back), onBack)
    }
}

@Composable
private fun DayItemRow(
    item: DayChecklistItemEntity,
    onToggleDone: (Boolean) -> Unit,
    onToggleEnabled: () -> Unit,
    onDelete: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = item.done,
                        enabled = item.enabled,
                        role = Role.Checkbox,
                        onValueChange = onToggleDone
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.done,
                    onCheckedChange = null,
                    enabled = item.enabled
                )
                Column(Modifier.padding(start = 8.dp)) {
                    Text(item.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(
                            when {
                                !item.enabled -> R.string.day_item_disabled
                                item.done -> R.string.day_item_done
                                else -> R.string.day_item_not_done
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    item.notes?.takeIf { it.isNotBlank() }?.let { Text(it) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onToggleEnabled,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(
                            if (item.enabled) R.string.day_item_disable
                            else R.string.day_item_enable
                        )
                    )
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(R.string.day_item_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
