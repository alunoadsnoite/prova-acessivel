package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.domain.DeadlineLogic
import io.github.alunoadsnoite.provaacessivel.domain.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.DerivedStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class DeadlineLogicTest {

    private val zone: ZoneId = ZoneId.of("America/Recife")

    private fun millis(text: String): Long =
        LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `status derivado cobre vencido hoje sem data e terminais`() {
        val now = millis("2026-12-20T10:00:00")
        assertEquals(
            DerivedStatus.OVERDUE,
            DeadlineLogic.derivedStatus(DeadlineStatus.TODO, millis("2026-12-19T23:59:00"), now, zone)
        )
        assertEquals(
            DerivedStatus.TODAY,
            DeadlineLogic.derivedStatus(DeadlineStatus.TODO, millis("2026-12-20T23:59:00"), now, zone)
        )
        assertEquals(
            DerivedStatus.UPCOMING,
            DeadlineLogic.derivedStatus(DeadlineStatus.TODO, millis("2026-12-25T23:59:00"), now, zone)
        )
        assertEquals(
            DerivedStatus.NO_DATE,
            DeadlineLogic.derivedStatus(DeadlineStatus.TODO, null, now, zone)
        )
        assertEquals(
            DerivedStatus.DONE,
            DeadlineLogic.derivedStatus(DeadlineStatus.DONE, millis("2026-12-19T23:59:00"), now, zone)
        )
        // Aguardando banca não vira vencido sozinho.
        assertEquals(
            DerivedStatus.WAITING,
            DeadlineLogic.derivedStatus(DeadlineStatus.WAITING, millis("2026-12-19T23:59:00"), now, zone)
        )
        assertEquals(
            DerivedStatus.REJECTED,
            DeadlineLogic.derivedStatus(DeadlineStatus.REJECTED, null, now, zone)
        )
    }

    @Test
    fun `lembretes de dias antes disparam as 9h e nada retroativo`() {
        val now = millis("2026-12-20T10:00:00")
        val due = millis("2026-12-27T23:59:00")
        val times = DeadlineLogic.reminderTimes(
            due, hasTime = false,
            offsetsMinutes = listOf(7 * 24 * 60, 3 * 24 * 60, 24 * 60, 0),
            nowMillis = now, zone = zone
        )
        assertEquals(
            listOf(
                millis("2026-12-20T09:00:00").takeIf { it > now },
                millis("2026-12-24T09:00:00"),
                millis("2026-12-26T09:00:00"),
                millis("2026-12-27T09:00:00")
            ).filterNotNull(),
            times
        )
        // 7 dias antes cairia hoje 09:00, já passou: não dispara retroativo.
        assertTrue(times.none { it <= now })
    }

    @Test
    fun `lembrete no dia respeita 2h antes e piso das 7h`() {
        val now = millis("2026-12-20T10:00:00")
        // Prazo às 08:00: 2h antes = 06:00, piso 07:00.
        val early = DeadlineLogic.reminderTimes(
            millis("2026-12-21T08:00:00"), hasTime = true,
            offsetsMinutes = listOf(0), nowMillis = now, zone = zone
        )
        assertEquals(listOf(millis("2026-12-21T07:00:00")), early)
        // Prazo às 23:59: no dia = 09:00.
        val late = DeadlineLogic.reminderTimes(
            millis("2026-12-21T23:59:00"), hasTime = true,
            offsetsMinutes = listOf(0), nowMillis = now, zone = zone
        )
        assertEquals(listOf(millis("2026-12-21T09:00:00")), late)
    }

    @Test
    fun `2 horas antes exige hora limite`() {
        val now = millis("2026-12-20T10:00:00")
        val withoutTime = DeadlineLogic.reminderTimes(
            millis("2026-12-21T23:59:00"), hasTime = false,
            offsetsMinutes = listOf(120), nowMillis = now, zone = zone
        )
        assertTrue(withoutTime.isEmpty())
        val withTime = DeadlineLogic.reminderTimes(
            millis("2026-12-21T14:00:00"), hasTime = true,
            offsetsMinutes = listOf(120), nowMillis = now, zone = zone
        )
        assertEquals(listOf(millis("2026-12-21T12:00:00")), withTime)
    }

    @Test
    fun `parse de data e hora em pt-BR`() {
        val parsed = DeadlineLogic.parseDateTime("28/02/2027", "08:00", zone)
        assertEquals(millis("2027-02-28T08:00:00"), parsed?.first)
        assertEquals(true, parsed?.second)
        val dateOnly = DeadlineLogic.parseDateTime("28/02/2027", "", zone)
        assertEquals(false, dateOnly?.second)
        assertNull(DeadlineLogic.parseDateTime("32/13/2027", "", zone))
        assertNull(DeadlineLogic.parseDateTime("", "", zone))
        assertNull(DeadlineLogic.parseTime("25:99"))
    }

    @Test
    fun `rotulo de dias em linguagem simples`() {
        val now = millis("2026-12-20T10:00:00")
        assertEquals("vence hoje", DeadlineLogic.daysLabel(millis("2026-12-20T23:59:00"), now, zone))
        assertEquals("vence amanhã", DeadlineLogic.daysLabel(millis("2026-12-21T23:59:00"), now, zone))
        assertEquals("vence em 5 dias", DeadlineLogic.daysLabel(millis("2026-12-25T23:59:00"), now, zone))
        assertEquals("venceu ontem", DeadlineLogic.daysLabel(millis("2026-12-19T23:59:00"), now, zone))
        assertEquals("Data não informada", DeadlineLogic.daysLabel(null, now, zone))
    }
}
