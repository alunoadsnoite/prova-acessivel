package io.github.alunoadsnoite.provaacessivel.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.domain.deadline.dueInstant
import io.github.alunoadsnoite.provaacessivel.domain.deadline.nextDeadline
import io.github.alunoadsnoite.provaacessivel.domain.home.HomeAlert
import io.github.alunoadsnoite.provaacessivel.domain.home.homeAlert
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val alert: HomeAlert? = null,
    val nextDeadline: DeadlineEntity? = null,
    val upcoming: List<DeadlineEntity> = emptyList()
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val alertDismissed = MutableStateFlow(false)
    private val now = MutableStateFlow(container.clock.instant())

    val uiState: StateFlow<HomeUiState> = combine(
        container.deadlineRepository.observeOpenWithDueDate(),
        alertDismissed,
        now
    ) { open, dismissed, currentNow ->
        val alert = homeAlert(open, currentNow)
        val pending = open
            .filter {
                it.status == DeadlineStatus.TODO || it.status == DeadlineStatus.WAITING
            }
            .sortedWith(compareBy({ dueInstant(it) }, { it.sortOrder }, { it.id }))
        val horizon = currentNow.plusSeconds(7L * 24 * 60 * 60)
        HomeUiState(
            alert = if (alert.visible && !dismissed) alert else null,
            nextDeadline = nextDeadline(open, currentNow),
            upcoming = pending.filter {
                val due = dueInstant(it)
                due != null && !due.isAfter(horizon)
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** ON_START: reconcilia lembretes e recalcula o alerta (D6). */
    fun onForeground() {
        now.value = container.clock.instant()
        viewModelScope.launch {
            container.reminderScheduler.reconcileAll()
        }
    }

    fun onAlertDismissed() {
        alertDismissed.value = true
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    HomeViewModel(container) as T
            }
    }
}
