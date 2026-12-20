package io.github.alunoadsnoite.provaacessivel.data.repository

import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import io.github.alunoadsnoite.provaacessivel.domain.model.PcdCompetition
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

data class ExamDraft(
    val title: String,
    val organization: String? = null,
    val role: String? = null,
    val board: String? = null,
    val examAt: Instant? = null,
    val examZoneId: String? = null,
    val city: String? = null,
    val venue: String? = null,
    val room: String? = null,
    val editalReference: String? = null,
    val registrationNumber: String? = null,
    val competesAsPcd: PcdCompetition = PcdCompetition.UNSPECIFIED,
    val notes: String? = null
)

data class DeadlineDraft(
    val id: Long? = null,
    val examId: Long,
    val templateKey: String? = null,
    val title: String,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val dueZoneId: String,
    val status: DeadlineStatus = DeadlineStatus.TODO,
    val sourceNote: String? = null,
    val notes: String? = null,
    val reminderKinds: Set<OffsetKind> = emptySet()
)
