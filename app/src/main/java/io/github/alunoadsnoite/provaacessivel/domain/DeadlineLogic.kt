package io.github.alunoadsnoite.provaacessivel.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Status gravado pelo usuário. */
enum class DeadlineStatus(val label: String) {
    TODO("A fazer"),
    DONE("Feito"),
    WAITING("Aguardando banca"),
    REJECTED("Indeferido");

    companion object {
        fun fromName(name: String): DeadlineStatus =
            entries.firstOrNull { it.name == name } ?: TODO
    }
}

/** Status derivado para exibição — nunca depende só de cor. */
enum class DerivedStatus(val label: String) {
    OVERDUE("Vencido"),
    TODAY("Vence hoje"),
    UPCOMING("Próximo"),
    NO_DATE("Sem data"),
    DONE("Feito"),
    WAITING("Aguardando banca"),
    REJECTED("Indeferido — ver recurso")
}

object DeadlineLogic {

    fun derivedStatus(
        status: DeadlineStatus,
        dueMillis: Long?,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): DerivedStatus {
        when (status) {
            DeadlineStatus.DONE -> return DerivedStatus.DONE
            DeadlineStatus.WAITING -> return DerivedStatus.WAITING
            DeadlineStatus.REJECTED -> return DerivedStatus.REJECTED
            DeadlineStatus.TODO -> Unit
        }
        if (dueMillis == null) return DerivedStatus.NO_DATE
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val dueDate = Instant.ofEpochMilli(dueMillis).atZone(zone).toLocalDate()
        return when {
            dueMillis < nowMillis && dueDate.isBefore(today) -> DerivedStatus.OVERDUE
            dueDate == today -> DerivedStatus.TODAY
            dueMillis < nowMillis -> DerivedStatus.OVERDUE
            else -> DerivedStatus.UPCOMING
        }
    }

    /** Antecedências oferecidas, em minutos. 0 = no dia do prazo. */
    val REMINDER_OPTIONS: List<Pair<Int, String>> = listOf(
        7 * 24 * 60 to "7 dias antes",
        3 * 24 * 60 to "3 dias antes",
        24 * 60 to "1 dia antes",
        0 to "No dia",
        120 to "2 horas antes"
    )

    val DEFAULT_REMINDERS: List<Int> = listOf(3 * 24 * 60, 24 * 60, 0)

    /**
     * Calcula os instantes de lembrete (millis) ainda futuros.
     * Regras do escopo: dias antes às 09:00 locais; "no dia" às 09:00 ou
     * 2h antes do limite, o que vier primeiro, nunca antes das 07:00;
     * "2 horas antes" só faz sentido com hora limite. Nada retroativo.
     */
    fun reminderTimes(
        dueMillis: Long,
        hasTime: Boolean,
        offsetsMinutes: List<Int>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Long> {
        val due = Instant.ofEpochMilli(dueMillis).atZone(zone)
        val result = mutableListOf<Long>()
        for (offset in offsetsMinutes.distinct()) {
            val candidate: Long = when {
                offset >= 24 * 60 -> due.toLocalDate()
                    .minusDays((offset / (24 * 60)).toLong())
                    .atTime(LocalTime.of(9, 0)).atZone(zone)
                    .toInstant().toEpochMilli()
                offset == 0 -> {
                    val nineAm = due.toLocalDate().atTime(LocalTime.of(9, 0))
                        .atZone(zone).toInstant().toEpochMilli()
                    val sevenAm = due.toLocalDate().atTime(LocalTime.of(7, 0))
                        .atZone(zone).toInstant().toEpochMilli()
                    if (hasTime) {
                        val twoHoursBefore = dueMillis - 2 * 60 * 60 * 1000L
                        maxOf(sevenAm, minOf(nineAm, twoHoursBefore))
                    } else nineAm
                }
                offset == 120 -> {
                    if (!hasTime) continue
                    dueMillis - 2 * 60 * 60 * 1000L
                }
                else -> dueMillis - offset * 60 * 1000L
            }
            if (candidate > nowMillis && candidate <= dueMillis) result += candidate
        }
        return result.distinct().sorted()
    }

    fun daysLabel(dueMillis: Long?, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        if (dueMillis == null) return "Data não informada"
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val dueDate = Instant.ofEpochMilli(dueMillis).atZone(zone).toLocalDate()
        val days = java.time.temporal.ChronoUnit.DAYS.between(today, dueDate)
        return when {
            days == 0L -> "vence hoje"
            days == 1L -> "vence amanhã"
            days > 1L -> "vence em $days dias"
            days == -1L -> "venceu ontem"
            else -> "venceu há ${-days} dias"
        }
    }

    private val dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale("pt", "BR"))

    fun formatDate(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(dateFmt)

    fun formatDateTime(millis: Long, hasTime: Boolean, zone: ZoneId = ZoneId.systemDefault()): String {
        val zdt = Instant.ofEpochMilli(millis).atZone(zone)
        return if (hasTime) "${zdt.format(dateFmt)} às ${zdt.format(timeFmt)}"
        else zdt.format(dateFmt)
    }

    /** Aceita "dd/MM/aaaa" e hora opcional "HH:mm". Retorna millis ou null se inválido/vazio. */
    fun parseDateTime(
        dateText: String,
        timeText: String,
        zone: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Boolean>? {
        val date = parseDate(dateText) ?: return null
        val time = parseTime(timeText)
        val hasTime = time != null
        val local = date.atTime(time ?: LocalTime.of(23, 59))
        return local.atZone(zone).toInstant().toEpochMilli() to hasTime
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

    fun dateTextOf(millis: Long?, zone: ZoneId = ZoneId.systemDefault()): String =
        millis?.let { formatDate(it, zone) } ?: ""

    fun timeTextOf(millis: Long?, hasTime: Boolean, zone: ZoneId = ZoneId.systemDefault()): String =
        if (millis == null || !hasTime) ""
        else Instant.ofEpochMilli(millis).atZone(zone).format(timeFmt)
}

/** Modelo de prazos sugerido — datas nascem vazias, quem preenche é a pessoa, pelo edital. */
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
