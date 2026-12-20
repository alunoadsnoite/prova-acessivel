package io.github.alunoadsnoite.provaacessivel.domain

import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind

/** Modelo de prazos sugerido — datas nascem vazias, quem preenche é a pessoa. */
data class DeadlineTemplate(val key: String, val title: String, val pcdOnly: Boolean)

val DEADLINE_TEMPLATES: List<DeadlineTemplate> = listOf(
    DeadlineTemplate("ler_edital", "Ler o edital e marcar exigências PcD/atendimento", false),
    DeadlineTemplate("inscricao", "Fazer inscrição", false),
    DeadlineTemplate("isencao", "Pedir isenção da taxa, se for o caso", false),
    DeadlineTemplate("taxa", "Pagar a taxa / confirmar inscrição", false),
    DeadlineTemplate("laudo", "Enviar laudo médico e documentos PcD", true),
    DeadlineTemplate("atendimento", "Solicitar atendimento especializado", true),
    DeadlineTemplate("tempo_adicional", "Solicitar tempo adicional", true),
    DeadlineTemplate("deferimento", "Conferir deferimento/indeferimento do atendimento", true),
    DeadlineTemplate("recurso_atendimento", "Recurso contra indeferimento, se previsto", true),
    DeadlineTemplate("local", "Conferir local de prova e acessibilidade do prédio", false),
    DeadlineTemplate("cartao_local", "Separar cartão de local e documento original", false),
    DeadlineTemplate("dia_prova", "Dia da prova", false),
    DeadlineTemplate("gabarito", "Conferir gabarito preliminar", false),
    DeadlineTemplate("recurso_gabarito", "Recurso contra gabarito/questões, se previsto", false),
    DeadlineTemplate("resultado", "Conferir resultado e próximas etapas", false)
)

fun defaultReminderKinds(templateKey: String?): Set<OffsetKind> =
    if (templateKey == "dia_prova") {
        setOf(OffsetKind.D7, OffsetKind.D3, OffsetKind.D1, OffsetKind.DAY, OffsetKind.H2)
    } else {
        setOf(OffsetKind.D3, OffsetKind.D1, OffsetKind.DAY)
    }

val DEFAULT_ACCOMMODATIONS: List<String> = listOf(
    "Tempo adicional",
    "Atendimento especializado",
    "Sala com menos pessoas/ruído, quando prevista",
    "Local de fácil acesso",
    "Fonte ampliada",
    "Ledor",
    "Transcritor",
    "Mobiliário acessível",
    "Pausas, quando previstas",
    "Acompanhante, quando previsto"
)
