package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.data.local.dao.ExamAccommodationRow
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.domain.deadline.DerivedStatus
import io.github.alunoadsnoite.provaacessivel.domain.deadline.cardSections
import io.github.alunoadsnoite.provaacessivel.domain.deadline.deriveStatus
import io.github.alunoadsnoite.provaacessivel.domain.deadline.dueInstant
import io.github.alunoadsnoite.provaacessivel.domain.deadline.dueKey
import io.github.alunoadsnoite.provaacessivel.domain.deadline.nextDeadline
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeadlineDomainTest {
    private fun deadline(
        status: DeadlineStatus = DeadlineStatus.TODO,
        dueDate: LocalDate? = null,
        dueTime: LocalTime? = null,
        zone: String = "America/Recife",
        title: String = "Prazo"
    ) = DeadlineEntity(
        id = 1, examId = 1, title = title, dueDate = dueDate, dueTime = dueTime,
        dueZoneId = zone, status = status, createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH
    )

    private val now: Instant = Instant.parse("2026-12-20T15:00:00Z") // 12:00 Recife

    @Test
    fun semData_eNoDate() {
        assertEquals(DerivedStatus.NO_DATE, deriveStatus(deadline(), now))
    }

    @Test
    fun hoje_semHora_eTodayAteOFimDoDia() {
        val d = deadline(dueDate = LocalDate.of(2026, 12, 20))
        assertEquals(DerivedStatus.TODAY, deriveStatus(d, now))
        val fimDoDia = Instant.parse("2026-12-21T02:59:00Z") // 23:59 Recife
        assertEquals(DerivedStatus.TODAY, deriveStatus(d, fimDoDia))
        val depois = Instant.parse("2026-12-21T03:01:00Z") // 00:01 Recife
        assertEquals(DerivedStatus.OVERDUE, deriveStatus(d, depois))
    }

    @Test
    fun ontem_eOverdue() {
        val d = deadline(dueDate = LocalDate.of(2026, 12, 19))
        assertEquals(DerivedStatus.OVERDUE, deriveStatus(d, now))
    }

    @Test
    fun amanha_eUpcoming() {
        val d = deadline(dueDate = LocalDate.of(2026, 12, 21))
        assertEquals(DerivedStatus.UPCOMING, deriveStatus(d, now))
    }

    @Test
    fun comHora_passadaHoje_eOverdue() {
        val d = deadline(
            dueDate = LocalDate.of(2026, 12, 20),
            dueTime = LocalTime.of(10, 0)
        )
        assertEquals(DerivedStatus.OVERDUE, deriveStatus(d, now))
    }

    @Test
    fun comHora_maisTardeHoje_eToday() {
        val d = deadline(
            dueDate = LocalDate.of(2026, 12, 20),
            dueTime = LocalTime.of(18, 0)
        )
        assertEquals(DerivedStatus.TODAY, deriveStatus(d, now))
    }

    @Test
    fun feito_aguardando_indeferido_mandamNoStatus() {
        val past = LocalDate.of(2026, 12, 1)
        assertEquals(
            DerivedStatus.DONE,
            deriveStatus(deadline(DeadlineStatus.DONE, past), now)
        )
        assertEquals(
            DerivedStatus.WAITING,
            deriveStatus(deadline(DeadlineStatus.WAITING, past), now)
        )
        assertEquals(
            DerivedStatus.REJECTED,
            deriveStatus(deadline(DeadlineStatus.REJECTED, past), now)
        )
    }

    @Test
    fun dueInstant_respeitaFusoDaProva() {
        val d = deadline(
            dueDate = LocalDate.of(2026, 12, 20),
            dueTime = LocalTime.of(23, 59),
            zone = "America/Recife"
        )
        assertEquals(Instant.parse("2026-12-21T02:59:00Z"), dueInstant(d))
        assertNull(dueInstant(deadline()))
    }

    @Test
    fun dueKey_mudaComDataNaoComTitulo() {
        val a = deadline(dueDate = LocalDate.of(2026, 12, 20), title = "A")
        val b = deadline(dueDate = LocalDate.of(2026, 12, 20), title = "B")
        val c = deadline(dueDate = LocalDate.of(2026, 12, 21), title = "A")
        assertEquals(dueKey(a), dueKey(b))
        assertNotEquals(dueKey(a), dueKey(c))
    }

    @Test
    fun nextDeadline_ignoraFeitosESemData() {
        val done = deadline(
            status = DeadlineStatus.DONE,
            dueDate = LocalDate.of(2026, 12, 20)
        )
        val soon = deadline(dueDate = LocalDate.of(2026, 12, 22))
        val later = deadline(dueDate = LocalDate.of(2026, 12, 25))
        val noDate = deadline()
        assertEquals(
            soon,
            nextDeadline(listOf(later, done, noDate, soon), now)
        )
    }

    @Test
    fun cardSections_nuncaPromoveSolicitado() {
        val rows = listOf(
            ExamAccommodationRow(1, "Tempo adicional", null, AccommodationState.REQUESTED, 0),
            ExamAccommodationRow(2, "Sala térrea", null, AccommodationState.APPROVED, 1),
            ExamAccommodationRow(3, "Fonte ampliada", null, AccommodationState.REQUESTED, 2)
        )
        val sections = cardSections(rows)
        assertEquals(listOf("Sala térrea"), sections.approved.map { it.label })
        assertEquals(
            listOf("Tempo adicional", "Fonte ampliada"),
            sections.requested.map { it.label }
        )
    }
}
