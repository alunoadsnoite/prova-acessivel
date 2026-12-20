package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.data.local.entity.DayChecklistItemEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamDayPlanEntity
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.DAY_PLAN_TEMPLATE
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.dayPlanShareText
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.dayProgress
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.groupBySection
import io.github.alunoadsnoite.provaacessivel.domain.dayplan.templateEntities
import io.github.alunoadsnoite.provaacessivel.domain.model.DaySection
import java.time.Instant
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayPlanDomainTest {

    @Test
    fun modelo_cobreTodasAsSecoesDoDia() {
        assertEquals(
            DaySection.entries.toSet(),
            DAY_PLAN_TEMPLATE.map { it.section }.toSet()
        )
        // Itens condicionados ao edital dizem isso no próprio texto.
        val labels = DAY_PLAN_TEMPLATE.joinToString(" ") { it.label }
        assertTrue(labels.contains("se permitido pelo edital"))
        assertTrue(labels.contains("conforme o edital"))
    }

    @Test
    fun modelo_entidadesNaOrdemPorSecao() {
        val entities = templateEntities(examId = 7)
        assertEquals(DAY_PLAN_TEMPLATE.size, entities.size)
        assertTrue(entities.all { it.examId == 7L && it.enabled && !it.done })
        groupBySection(entities).forEach { (_, items) ->
            assertEquals(items.map { it.sortOrder }.sorted(), items.map { it.sortOrder })
            assertEquals((0 until items.size).toList(), items.map { it.sortOrder })
        }
        assertEquals(
            DaySection.entries,
            groupBySection(entities).map { it.first }
        )
    }

    @Test
    fun progresso_ignoraDesativados() {
        val items = listOf(
            item(done = true, enabled = true),
            item(done = false, enabled = true),
            item(done = true, enabled = false)
        )
        assertEquals(1, dayProgress(items).done)
        assertEquals(2, dayProgress(items).total)
        assertEquals(0, dayProgress(emptyList()).total)
    }

    @Test
    fun compartilhar_incluiPlanoBEOmiteVaziosEDesativados() {
        val plan = ExamDayPlanEntity(
            examId = 1,
            departureTime = LocalTime.of(6, 30),
            arrivalTargetTime = LocalTime.of(7, 45),
            transportNotes = "Ônibus 123",
            planB = "Ligar para Ana e pedir carona",
            updatedAt = Instant.EPOCH
        )
        val items = listOf(
            item(label = "Documento original", done = true),
            item(label = "Item desativado", enabled = false)
        )
        val text = dayPlanShareText("INSS — Técnico", plan, items) { it.name }
        assertTrue(text.contains("Sair às 06:30"))
        assertTrue(text.contains("Chegar até às 07:45"))
        assertTrue(text.contains("Plano B: Ligar para Ana"))
        assertTrue(text.contains("✓ Documento original"))
        assertFalse(text.contains("Item desativado"))
        assertFalse(text.contains("Chegada:"))
    }

    private fun item(
        label: String = "Item",
        done: Boolean = false,
        enabled: Boolean = true
    ) = DayChecklistItemEntity(
        examId = 1,
        section = DaySection.BEFORE,
        label = label,
        enabled = enabled,
        done = done
    )
}
