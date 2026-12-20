package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.data.local.Converters
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.domain.DEADLINE_TEMPLATES
import io.github.alunoadsnoite.provaacessivel.domain.home.homeAlert
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.PcdCompetition
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeAlertAndConvertersTest {
    private fun deadline(
        status: DeadlineStatus = DeadlineStatus.TODO,
        dueDate: LocalDate? = null
    ) = DeadlineEntity(
        id = 1, examId = 1, title = "Prazo", dueDate = dueDate,
        dueZoneId = "America/Recife", status = status,
        createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH
    )

    private val now: Instant = Instant.parse("2026-12-20T15:00:00Z")

    @Test
    fun banner_contaVencidosEDeHoje() {
        val alert = homeAlert(
            listOf(
                deadline(dueDate = LocalDate.of(2026, 12, 19)),
                deadline(dueDate = LocalDate.of(2026, 12, 18)),
                deadline(dueDate = LocalDate.of(2026, 12, 20)),
                deadline(dueDate = LocalDate.of(2026, 12, 25)),
                deadline(status = DeadlineStatus.DONE, dueDate = LocalDate.of(2026, 12, 1)),
                deadline()
            ),
            now
        )
        assertEquals(2, alert.overdueCount)
        assertEquals(1, alert.dueTodayCount)
        assertTrue(alert.visible)
    }

    @Test
    fun banner_aguardandoVencidoConta() {
        val alert = homeAlert(
            listOf(
                deadline(
                    status = DeadlineStatus.WAITING,
                    dueDate = LocalDate.of(2026, 12, 19)
                )
            ),
            now
        )
        assertEquals(1, alert.overdueCount)
    }

    @Test
    fun banner_semNada_naoMostra() {
        val alert = homeAlert(
            listOf(deadline(dueDate = LocalDate.of(2026, 12, 25))),
            now
        )
        assertEquals(0, alert.total)
    }

    @Test
    fun converters_idaEVolta() {
        val c = Converters()
        val instant = Instant.parse("2026-12-20T15:00:00Z")
        assertEquals(instant, c.longToInstant(c.instantToLong(instant)))
        val date = LocalDate.of(2026, 12, 20)
        assertEquals(date, c.stringToLocalDate(c.localDateToString(date)))
        val time = LocalTime.of(9, 30)
        assertEquals("09:30", c.localTimeToString(time))
        assertEquals(time, c.stringToLocalTime("09:30"))
        assertEquals(
            DeadlineStatus.WAITING,
            c.stringToStatus(c.statusToString(DeadlineStatus.WAITING))
        )
        assertEquals(
            PcdCompetition.YES,
            c.stringToPcd(c.pcdToString(PcdCompetition.YES))
        )
        assertNull(c.stringToLocalDate(null))
        assertNull(c.instantToLong(null))
    }

    @Test
    fun templates_pcdOnlyMarcados() {
        val pcdOnly = DEADLINE_TEMPLATES.filter { it.pcdOnly }.map { it.key }
        assertEquals(
            listOf("laudo", "atendimento", "tempo_adicional", "deferimento", "recurso_atendimento"),
            pcdOnly
        )
        assertEquals(15, DEADLINE_TEMPLATES.size)
        assertEquals(
            DEADLINE_TEMPLATES.size,
            DEADLINE_TEMPLATES.map { it.key }.distinct().size
        )
    }
}
