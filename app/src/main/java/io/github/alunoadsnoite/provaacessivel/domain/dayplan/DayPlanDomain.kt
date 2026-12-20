package io.github.alunoadsnoite.provaacessivel.domain.dayplan

import io.github.alunoadsnoite.provaacessivel.data.local.entity.DayChecklistItemEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamDayPlanEntity
import io.github.alunoadsnoite.provaacessivel.domain.model.DaySection
import java.time.format.DateTimeFormatter

/**
 * Domínio puro do plano do dia (Marco 4, ESCOPO §6.8).
 * O modelo é sugestão editável: nada aqui afirma o que o edital permite.
 * Itens como fone/abafador e água/lanche nascem com "se permitido/conforme
 * o edital" no próprio texto, para não prometer direito não confirmado.
 */
data class DayTemplateItem(val section: DaySection, val label: String)

val DAY_PLAN_TEMPLATE: List<DayTemplateItem> = listOf(
    // Antes de sair — itens para levar
    DayTemplateItem(DaySection.BEFORE, "Documento original com foto"),
    DayTemplateItem(DaySection.BEFORE, "Cartão de local de prova"),
    DayTemplateItem(DaySection.BEFORE, "Caneta permitida pelo edital"),
    DayTemplateItem(DaySection.BEFORE, "Água e lanche, conforme o edital"),
    DayTemplateItem(DaySection.BEFORE, "Remédio de uso contínuo"),
    DayTemplateItem(DaySection.BEFORE, "Fone ou abafador, se permitido pelo edital"),
    DayTemplateItem(DaySection.BEFORE, "Carregador do celular"),
    DayTemplateItem(DaySection.BEFORE, "Dinheiro ou cartão do transporte"),
    // Trajeto
    DayTemplateItem(DaySection.TRAVEL, "Conferir o endereço do local de prova"),
    DayTemplateItem(DaySection.TRAVEL, "Sair no horário planejado"),
    DayTemplateItem(DaySection.TRAVEL, "Rota alternativa anotada"),
    // Chegada
    DayTemplateItem(DaySection.ARRIVAL, "Chegar no horário-alvo"),
    DayTemplateItem(DaySection.ARRIVAL, "Achar um ponto mais calmo para esperar"),
    DayTemplateItem(DaySection.ARRIVAL, "Achar o banheiro"),
    DayTemplateItem(DaySection.ARRIVAL, "Saber com quem falar se algo der errado"),
    // Durante
    DayTemplateItem(DaySection.DURING, "Confirmar as acomodações deferidas com a equipe"),
    DayTemplateItem(DaySection.DURING, "Pedir ajuda ao fiscal se precisar"),
    DayTemplateItem(DaySection.DURING, "Usar pausa ou saída, se prevista no edital"),
    // Depois
    DayTemplateItem(DaySection.AFTER, "Registrar como foi a prova"),
    DayTemplateItem(DaySection.AFTER, "Guardar o que o edital permitir levar"),
    DayTemplateItem(DaySection.AFTER, "Anotar o prazo de recurso")
)

/** Itens do modelo como entidades, na ordem do modelo dentro de cada seção. */
fun templateEntities(examId: Long): List<DayChecklistItemEntity> {
    val counters = mutableMapOf<DaySection, Int>()
    return DAY_PLAN_TEMPLATE.map { item ->
        val order = counters.getOrDefault(item.section, 0)
        counters[item.section] = order + 1
        DayChecklistItemEntity(
            examId = examId,
            section = item.section,
            label = item.label,
            sortOrder = order
        )
    }
}

data class DayProgress(val done: Int, val total: Int)

/** Progresso conta só itens ativados; desativado não é pendência. */
fun dayProgress(items: List<DayChecklistItemEntity>): DayProgress {
    val enabled = items.filter { it.enabled }
    return DayProgress(done = enabled.count { it.done }, total = enabled.size)
}

/** Agrupa por seção na ordem fixa do dia, itens por sortOrder e id. */
fun groupBySection(
    items: List<DayChecklistItemEntity>
): List<Pair<DaySection, List<DayChecklistItemEntity>>> =
    DaySection.entries.map { section ->
        section to items.filter { it.section == section }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }.filter { it.second.isNotEmpty() }

private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Texto do plano para compartilhar (ação explícita da pessoa).
 * Campos vazios são omitidos; nada é inventado.
 */
fun dayPlanShareText(
    examTitle: String,
    plan: ExamDayPlanEntity?,
    items: List<DayChecklistItemEntity>,
    sectionLabel: (DaySection) -> String
): String {
    val lines = mutableListOf("Plano do dia da prova — $examTitle")
    plan?.departureTime?.let { lines += "Sair às ${it.format(TIME_FMT)}" }
    plan?.arrivalTargetTime?.let { lines += "Chegar até às ${it.format(TIME_FMT)}" }
    plan?.transportNotes?.takeIf { it.isNotBlank() }?.let { lines += "Trajeto: $it" }
    plan?.venueNotes?.takeIf { it.isNotBlank() }?.let { lines += "Chegada: $it" }
    plan?.sensoryPlan?.takeIf { it.isNotBlank() }?.let { lines += "Durante: $it" }
    plan?.planB?.takeIf { it.isNotBlank() }?.let { lines += "Plano B: $it" }
    plan?.afterExamNotes?.takeIf { it.isNotBlank() }?.let { lines += "Depois: $it" }
    groupBySection(items.filter { it.enabled }).forEach { (section, sectionItems) ->
        lines += ""
        lines += sectionLabel(section)
        sectionItems.forEach { item ->
            lines += if (item.done) "✓ ${item.label}" else "○ ${item.label}"
        }
    }
    return lines.joinToString("\n")
}
