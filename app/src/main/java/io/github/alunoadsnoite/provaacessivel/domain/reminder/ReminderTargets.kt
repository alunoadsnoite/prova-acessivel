package io.github.alunoadsnoite.provaacessivel.domain.reminder

import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.domain.deadline.dueInstant
import io.github.alunoadsnoite.provaacessivel.domain.deadline.dueKey
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class ReminderTarget(
    val deadlineId: Long,
    val offsetKind: OffsetKind,
    val dueKey: String,
    val fireAt: Instant
)

/**
 * Alvos de lembrete (D5). Entrega é aproximada; aqui só o horário-alvo.
 * - D7/D3/D1: 09:00 no fuso do prazo, N dias antes.
 * - DAY: 09:00 ou 2h antes do vencimento, o que vier primeiro, piso 07:00.
 * - H2: só com hora limite; vencimento - 2h.
 * - Janela silenciosa 21:00-07:00 desloca o alvo para as 07:00 seguintes,
 *   exceto DAY/H2 já limitados acima.
 * - Alvo passado não agenda; sem data, nenhum alvo.
 */
fun reminderTargets(
    item: DeadlineEntity,
    enabledKinds: Set<OffsetKind>,
    now: Instant
): List<ReminderTarget> {
    if (item.status == DeadlineStatus.DONE || item.status == DeadlineStatus.REJECTED) {
        return emptyList()
    }
    val dueDate = item.dueDate ?: return emptyList()
    val zone = ZoneId.of(item.dueZoneId)
    val due = dueInstant(item) ?: return emptyList()
    val key = dueKey(item)

    fun at(date: java.time.LocalDate, time: LocalTime): ZonedDateTime =
        date.atTime(time).atZone(zone)

    fun applySilentWindow(zdt: ZonedDateTime, exempt: Boolean): ZonedDateTime {
        if (exempt) return zdt
        val t = zdt.toLocalTime()
        return when {
            !t.isBefore(LocalTime.of(21, 0)) ->
                zdt.toLocalDate().plusDays(1).atTime(LocalTime.of(7, 0)).atZone(zone)
            t.isBefore(LocalTime.of(7, 0)) ->
                zdt.toLocalDate().atTime(LocalTime.of(7, 0)).atZone(zone)
            else -> zdt
        }
    }

    val result = mutableListOf<ReminderTarget>()
    for (kind in enabledKinds) {
        val raw: ZonedDateTime? = when (kind) {
            OffsetKind.D7 -> at(dueDate.minusDays(7), LocalTime.of(9, 0))
            OffsetKind.D3 -> at(dueDate.minusDays(3), LocalTime.of(9, 0))
            OffsetKind.D1 -> at(dueDate.minusDays(1), LocalTime.of(9, 0))
            OffsetKind.DAY -> {
                val nine = at(dueDate, LocalTime.of(9, 0))
                val seven = at(dueDate, LocalTime.of(7, 0))
                if (item.dueTime == null) {
                    nine
                } else {
                    val twoBefore = due.minusSeconds(2 * 60 * 60).atZone(zone)
                    val candidate = if (twoBefore.isBefore(nine)) twoBefore else nine
                    if (candidate.isBefore(seven)) seven else candidate
                }
            }
            OffsetKind.H2 -> {
                if (item.dueTime == null) null
                else due.minusSeconds(2 * 60 * 60).atZone(zone)
            }
        }
        if (raw == null) continue
        val exempt = kind == OffsetKind.DAY || kind == OffsetKind.H2
        val fireAt = applySilentWindow(raw, exempt).toInstant()
        if (fireAt.isAfter(now)) {
            result += ReminderTarget(item.id, kind, key, fireAt)
        }
    }
    return result.sortedBy { it.fireAt }
}
