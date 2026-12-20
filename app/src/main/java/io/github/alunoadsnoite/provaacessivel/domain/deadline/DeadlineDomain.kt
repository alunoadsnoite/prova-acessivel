package io.github.alunoadsnoite.provaacessivel.domain.deadline

import io.github.alunoadsnoite.provaacessivel.data.local.dao.ExamAccommodationRow
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Status derivado para exibição — nunca gravado, nunca só por cor. */
enum class DerivedStatus {
    OVERDUE, TODAY, UPCOMING, NO_DATE, DONE, WAITING, REJECTED
}

fun dueInstant(item: DeadlineEntity): Instant? {
    val date = item.dueDate ?: return null
    val zone = ZoneId.of(item.dueZoneId)
    val time = item.dueTime ?: LocalTime.of(23, 59, 59)
    return date.atTime(time).atZone(zone).toInstant()
}

fun dueKey(item: DeadlineEntity): String =
    "${item.dueDate}|${item.dueTime?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "-"}|${item.dueZoneId}"

fun deriveStatus(item: DeadlineEntity, now: Instant): DerivedStatus {
    when (item.status) {
        DeadlineStatus.DONE -> return DerivedStatus.DONE
        DeadlineStatus.WAITING -> return DerivedStatus.WAITING
        DeadlineStatus.REJECTED -> return DerivedStatus.REJECTED
        DeadlineStatus.TODO -> Unit
    }
    val date = item.dueDate ?: return DerivedStatus.NO_DATE
    val zone = ZoneId.of(item.dueZoneId)
    val todayInDueZone = now.atZone(zone).toLocalDate()
    val due = dueInstant(item)!!
    return when {
        now.isAfter(due) -> DerivedStatus.OVERDUE
        date == todayInDueZone -> DerivedStatus.TODAY
        date.isBefore(todayInDueZone) -> DerivedStatus.OVERDUE
        else -> DerivedStatus.UPCOMING
    }
}

fun nextDeadline(items: List<DeadlineEntity>, now: Instant): DeadlineEntity? =
    items
        .filter { it.status == DeadlineStatus.TODO || it.status == DeadlineStatus.WAITING }
        .filter { it.dueDate != null }
        .sortedWith(compareBy({ dueInstant(it) }, { it.sortOrder }, { it.id }))
        .firstOrNull { deriveStatus(it, now) != DerivedStatus.DONE }

data class CardSections(
    val approved: List<ExamAccommodationRow>,
    val requested: List<ExamAccommodationRow>
)

/** Solicitado nunca aparece como deferido (D1/D3). */
fun cardSections(rows: List<ExamAccommodationRow>): CardSections {
    val ordered = rows.sortedWith(
        compareBy({ it.sortOrder }, { it.label.lowercase(Locale("pt", "BR")) })
    )
    return CardSections(
        approved = ordered.filter { it.state == AccommodationState.APPROVED },
        requested = ordered.filter { it.state == AccommodationState.REQUESTED }
    )
}

private val dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale("pt", "BR"))

fun formatDate(date: LocalDate): String = date.format(dateFmt)

fun formatDue(item: DeadlineEntity): String? {
    val date = item.dueDate ?: return null
    val base = date.format(dateFmt)
    return if (item.dueTime != null) "$base às ${item.dueTime.format(timeFmt)}" else base
}

fun formatExamAt(examAt: Instant?, zoneId: String?): String? {
    if (examAt == null) return null
    val zone = zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() }
        ?: ZoneId.systemDefault()
    val zdt = examAt.atZone(zone)
    return "${zdt.format(dateFmt)} às ${zdt.format(timeFmt)}"
}

/** Diferença em dias no fuso do prazo; null sem data. */
fun daysUntilDue(item: DeadlineEntity, now: Instant): Long? {
    val date = item.dueDate ?: return null
    val today = now.atZone(ZoneId.of(item.dueZoneId)).toLocalDate()
    return java.time.temporal.ChronoUnit.DAYS.between(today, date)
}

fun parseDate(text: String): LocalDate? {
    val clean = text.trim()
    if (clean.isEmpty()) return null
    return try {
        LocalDate.parse(clean, dateFmt)
    } catch (e: Exception) {
        null
    }
}

fun parseTime(text: String): LocalTime? {
    val clean = text.trim()
    if (clean.isEmpty()) return null
    return try {
        LocalTime.parse(clean, timeFmt)
    } catch (e: Exception) {
        null
    }
}
