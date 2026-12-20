package io.github.alunoadsnoite.provaacessivel.ui.home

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.domain.deadline.formatExamAt
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.DeadlineRow
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import io.github.alunoadsnoite.provaacessivel.ui.components.SectionTitle
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    container: AppContainer,
    onNewExam: () -> Unit,
    onOpenExam: (Long) -> Unit,
    onOpenCard: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
    val state by viewModel.uiState.collectAsState()
    val exams by container.examRepository.observeActive().collectAsState(initial = emptyList())
    val profile by container.profileRepository.observe().collectAsState(initial = null)
    val preferences by container.preferences.preferences.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val now = container.clock.instant()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) viewModel.onForeground()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun examLabel(examId: Long): String? =
        exams.firstOrNull { it.id == examId }?.let { exam ->
            listOfNotNull(exam.organization, exam.role)
                .filter { it.isNotBlank() }
                .joinToString(" / ")
                .ifBlank { exam.title }
        }

    ScreenColumn {
        val name = profile?.displayName.orEmpty()
        SectionTitle(
            if (name.isBlank()) stringResource(R.string.nav_home)
            else stringResource(R.string.home_greeting, name)
        )

        state.alert?.let { alert ->
            HomeAlertCard(
                alert = alert,
                onOpen = { state.nextDeadline?.let { onOpenExam(it.examId) } },
                onDismiss = { viewModel.onAlertDismissed() }
            )
        }

        if (preferences?.onboardingDone == false) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.home_welcome_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(stringResource(R.string.home_welcome_text))
                    OutlinedButton(
                        onClick = {
                            scope.launch { container.preferences.setOnboardingDone(true) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.understood)) }
                }
            }
        }

        Text(stringResource(R.string.home_intro))

        if (exams.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.home_no_exams_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(stringResource(R.string.home_no_exams_text))
                }
            }
            BigButton(stringResource(R.string.home_first_exam), onNewExam)
        } else {
            val next = state.nextDeadline
            if (next == null) {
                Text(stringResource(R.string.home_no_deadline_7d))
            } else {
                SectionTitle(stringResource(R.string.home_next_deadline))
                DeadlineRow(
                    deadline = next,
                    examLabel = examLabel(next.examId),
                    now = now,
                    onMarkDone = {
                        scope.launch { container.deadlineRepository.markDone(next.id) }
                    },
                    onClick = { onOpenExam(next.examId) }
                )
            }
            val upcoming = state.upcoming.filter { it.id != next?.id }.take(5)
            if (upcoming.isNotEmpty()) {
                SectionTitle(stringResource(R.string.home_next_7d))
                upcoming.forEach { deadline ->
                    DeadlineRow(
                        deadline = deadline,
                        examLabel = examLabel(deadline.examId),
                        now = now,
                        onMarkDone = null,
                        onClick = { onOpenExam(deadline.examId) }
                    )
                }
            }
            SectionTitle(stringResource(R.string.home_active_exams))
            exams.forEach { exam ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(exam.title, style = MaterialTheme.typography.titleMedium)
                        val examAt = formatExamAt(exam.examAt, exam.examZoneId)
                        Text(
                            if (examAt != null) stringResource(R.string.exam_date_label, examAt)
                            else stringResource(R.string.exam_date_missing)
                        )
                        OutlinedButton(
                            onClick = { onOpenExam(exam.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.exam_open)) }
                    }
                }
            }
            BigButton(stringResource(R.string.home_new_exam), onNewExam)
            BigOutlinedButton(stringResource(R.string.home_open_card), onOpenCard)
        }
        BigOutlinedButton(stringResource(R.string.home_profile), onOpenProfile)
    }
}

@Composable
fun HomeAlertCard(
    alert: io.github.alunoadsnoite.provaacessivel.domain.home.HomeAlert,
    onOpen: () -> Unit = {},
    onDismiss: () -> Unit
) {
    Card(
        Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(R.string.home_alert_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(pluralStringResource(R.plurals.home_alert, alert.total, alert.total))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.exam_open)) }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.understood)) }
            }
        }
    }
}
