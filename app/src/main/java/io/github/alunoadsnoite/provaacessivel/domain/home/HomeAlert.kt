package io.github.alunoadsnoite.provaacessivel.domain.home

import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.domain.deadline.DerivedStatus
import io.github.alunoadsnoite.provaacessivel.domain.deadline.deriveStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import java.time.Instant

data class HomeAlert(val overdueCount: Int, val dueTodayCount: Int) {
    val total: Int get() = overdueCount + dueTodayCount
    val visible: Boolean get() = total > 0
}

/**
 * Conta vencidos + hoje de prazos TODO/WAITING com data.
 * Quem chama passa só prazos de provas ativas (consulta do DAO).
 * WAITING deriva WAITING, então conta pelo vencimento, não pelo derivado.
 */
fun homeAlert(items: List<DeadlineEntity>, now: Instant): HomeAlert {
    var overdue = 0
    var today = 0
    for (item in items) {
        if (item.dueDate == null) continue
        if (item.status != DeadlineStatus.TODO && item.status != DeadlineStatus.WAITING) continue
        val asTodo = if (item.status == DeadlineStatus.WAITING) {
            item.copy(status = DeadlineStatus.TODO)
        } else {
            item
        }
        when (deriveStatus(asTodo, now)) {
            DerivedStatus.OVERDUE -> overdue++
            DerivedStatus.TODAY -> today++
            else -> Unit
        }
    }
    return HomeAlert(overdue, today)
}
