package io.github.alunoadsnoite.provaacessivel.data.local

/** Nome único do banco local. Não mudar sem migração planejada. */
const val DATABASE_NAME = "prova-acessivel.db"

/**
 * Tabelas do schema D4 versão 1 (ver app/schemas/.../1.json).
 * Se o schema v1 mudar antes da primeira tag, atualizar aqui junto.
 */
val SCHEMA_V1_TABLES: Set<String> = setOf(
    "profile",
    "accommodations",
    "exams",
    "exam_accommodations",
    "deadlines",
    "deadline_reminders",
    "reminder_deliveries",
    "documents",
    "exam_day_plans",
    "day_checklist_items"
)

/** Tabelas internas que não fazem parte do schema do app. */
private val INTERNAL_TABLES: Set<String> = setOf(
    "android_metadata",
    "room_master_table",
    "sqlite_sequence"
)

enum class DatabaseCompatibility {
    /** Sem banco ainda, banco v1 D4, ou banco de versão futura (Room migra). */
    COMPATIBLE,

    /** Banco v1 de formato antigo (pré-tag): o Room não consegue abrir. */
    INCOMPATIBLE_PRE_TAG,

    /** Arquivo existe mas não abre como SQLite legível. */
    CORRUPT
}

/**
 * Decisão pura, testável na JVM.
 *
 * A primeira fatia de teste gravou um banco também chamado
 * "prova-acessivel.db" e também versão 1, mas com outras tabelas/colunas.
 * Abrir esse arquivo com o schema D4 faz o Room lançar
 * IllegalStateException (identity hash diferente) na primeira leitura —
 * foi o crash de abertura relatado no aparelho. Como a versão é a mesma,
 * nenhuma migração do Room roda; por isso a incompatibilidade precisa ser
 * detectada antes de qualquer leitura e tratada com a pessoa, nunca com
 * apagamento automático.
 *
 * Versões acima de 1 passam direto: são o caminho normal de migração
 * futura do Room e não podem ser bloqueadas por esta checagem.
 */
fun evaluateDatabaseCompatibility(
    userVersion: Int,
    tables: Set<String>
): DatabaseCompatibility {
    val appTables = tables - INTERNAL_TABLES
    if (appTables.isEmpty()) return DatabaseCompatibility.COMPATIBLE
    if (userVersion != 1) return DatabaseCompatibility.COMPATIBLE
    return if (appTables == SCHEMA_V1_TABLES) {
        DatabaseCompatibility.COMPATIBLE
    } else {
        DatabaseCompatibility.INCOMPATIBLE_PRE_TAG
    }
}

