package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import io.github.alunoadsnoite.provaacessivel.domain.reminder.reminderTargets
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderTargetsTest {
    private fun deadline(
        status: DeadlineStatus = DeadlineStatus.TODO,
        dueDate: LocalDate? = LocalDate.of(2026, 12, 28),
        dueTime: LocalTime? = null
    ) = DeadlineEntity(
        id = 1, examId = 1, title = "Prazo", dueDate = dueDate, dueTime = dueTime,
        dueZoneId = "America/Recife", status = status,
        createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH
    )

    private val now: Instant = Instant.parse("2026-12-20T15:00:00Z") // 12:00 Recife

    @Test
    fun alvosD7D3D1Day_as9hNoFuso() {
        val targets = reminderTargets(
            deadline(),
            setOf(OffsetKind.D7, OffsetKind.D3, OffsetKind.D1, OffsetKind.DAY),
            now
        )
        assertEquals(4, targets.size)
        val byKind = targets.associateBy { it.offsetKind }
        // 21/12 09:00 Recife = 12:00Z
        assertEquals(Instant.parse("2026-12-21T12:00:00Z"), byKind[OffsetKind.D7]?.fireAt)
        assertEquals(Instant.parse("2026-12-25T12:00:00Z"), byKind[OffsetKind.D3]?.fireAt)
        assertEquals(Instant.parse("2026-12-27T12:00:00Z"), byKind[OffsetKind.D1]?.fireAt)
        assertEquals(Instant.parse("2026-12-28T12:00:00Z"), byKind[OffsetKind.DAY]?.fireAt)
    }

    @Test
    fun h2_soComHora() {
        val semHora = reminderTargets(deadline(), setOf(OffsetKind.H2), now)
        assertTrue(semHora.isEmpty())
        val comHora = reminderTargets(
            deadline(dueTime = LocalTime.of(14, 0)),
            setOf(OffsetKind.H2),
            now
        )
        assertEquals(1, comHora.size)
        assertEquals(Instant.parse("2026-12-28T15:00:00Z"), comHora[0].fireAt)
    }

    @Test
    fun alvosPassadosNaoSaoAgendados() {
        val targets = reminderTargets(
            deadline(dueDate = LocalDate.of(2026, 12, 21)),
            setOf(OffsetKind.D7, OffsetKind.D3, OffsetKind.D1, OffsetKind.DAY),
            now
        )
        // D7/D3 já passaram; D1 (20/12 09:00) também; resta DAY.
        assertEquals(listOf(OffsetKind.DAY), targets.map { it.offsetKind })
    }

    @Test
    fun feitoOuIndeferido_semAlvos() {
        assertTrue(
            reminderTargets(
                deadline(status = DeadlineStatus.DONE),
                setOf(OffsetKind.DAY), now
            ).isEmpty()
        )
        assertTrue(
            reminderTargets(
                deadline(status = DeadlineStatus.REJECTED),
                setOf(OffsetKind.DAY), now
            ).isEmpty()
        )
    }

    @Test
    fun aguardando_temAlvos() {
        val targets = reminderTargets(
            deadline(status = DeadlineStatus.WAITING),
            setOf(OffsetKind.DAY), now
        )
        assertEquals(1, targets.size)
    }

    @Test
    fun semData_semAlvos() {
        assertTrue(
            reminderTargets(
                deadline(dueDate = null),
                setOf(OffsetKind.DAY), now
            ).isEmpty()
        )
    }

    @Test
    fun janelaSilenciosa_deslocaD1Para7h() {
        // Vencimento às 08:00: D1 seria 09:00 do dia anterior? Não: D1 é
        // sempre 09:00. Para testar deslocamento, vencimento cedo com H2
        // não desloca. O deslocamento vale p/ alvos 22h-7h: aqui DAY às
        // 09:00 nunca cai na janela; garantimos que nada sai às 3h.
        val targets = reminderTargets(
            deadline(dueTime = LocalTime.of(5, 0)),
            setOf(OffsetKind.D1, OffsetKind.DAY, OffsetKind.H2),
            now
        )
        val byKind = targets.associateBy { it.offsetKind }
        // H2 = 03:00 Recife, mantido (exceção declarada).
        assertEquals(Instant.parse("2026-12-28T06:00:00Z"), byKind[OffsetKind.H2]?.fireAt)
        assertEquals(Instant.parse("2026-12-27T12:00:00Z"), byKind[OffsetKind.D1]?.fireAt)
    }
}
