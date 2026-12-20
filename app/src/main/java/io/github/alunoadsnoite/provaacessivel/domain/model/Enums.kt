package io.github.alunoadsnoite.provaacessivel.domain.model

/** Nomes estáveis gravados como TEXT no banco; renomear exige migração. */
enum class PcdCompetition { YES, NO, UNSPECIFIED }

enum class AccommodationState { REQUESTED, APPROVED }

enum class DeadlineStatus { TODO, DONE, WAITING, REJECTED }

enum class OffsetKind { D7, D3, D1, DAY, H2 }

enum class DeliveryChannel { NOTIFICATION, FOREGROUND_BANNER }

enum class DaySection { BEFORE, TRAVEL, ARRIVAL, DURING, AFTER }

/** Categorias do cofre (escopo §6.7); nome gravado como TEXT em `documents`. */
enum class DocumentCategory {
    LAUDO,
    IDENTITY,
    CIPTEA,
    REGISTRATION,
    ACCOMMODATION_REQUEST,
    DECISION,
    EXAM_LOCATION_CARD,
    OTHER;

    companion object {
        fun fromStored(value: String): DocumentCategory =
            entries.firstOrNull { it.name == value } ?: OTHER
    }
}
