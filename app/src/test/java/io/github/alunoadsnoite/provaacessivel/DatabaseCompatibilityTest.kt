package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.data.local.DatabaseCompatibility
import io.github.alunoadsnoite.provaacessivel.data.local.SCHEMA_V1_TABLES
import io.github.alunoadsnoite.provaacessivel.data.local.evaluateDatabaseCompatibility
import org.junit.Assert.assertEquals
import org.junit.Test

class DatabaseCompatibilityTest {

    /** Tabelas da primeira fatia de teste (pré-D4), também versão 1. */
    private val oldPreTagTables = setOf(
        "exams", "deadlines", "accommodations", "profile",
        "room_master_table", "android_metadata", "sqlite_sequence"
    )

    @Test
    fun instalacaoNova_semTabelas_compativel() {
        assertEquals(
            DatabaseCompatibility.COMPATIBLE,
            evaluateDatabaseCompatibility(userVersion = 0, tables = emptySet())
        )
    }

    @Test
    fun bancoAntigoPreTag_versao1_incompativel() {
        // Regressão do crash de abertura: mesmo nome e mesma versão 1,
        // schema diferente. Precisa virar tela orientada, nunca crash.
        assertEquals(
            DatabaseCompatibility.INCOMPATIBLE_PRE_TAG,
            evaluateDatabaseCompatibility(userVersion = 1, tables = oldPreTagTables)
        )
    }

    @Test
    fun bancoD4_versao1_compativel() {
        assertEquals(
            DatabaseCompatibility.COMPATIBLE,
            evaluateDatabaseCompatibility(
                userVersion = 1,
                tables = SCHEMA_V1_TABLES + "room_master_table" + "android_metadata"
            )
        )
    }

    @Test
    fun bancoD4_faltandoTabela_incompativel() {
        assertEquals(
            DatabaseCompatibility.INCOMPATIBLE_PRE_TAG,
            evaluateDatabaseCompatibility(
                userVersion = 1,
                tables = SCHEMA_V1_TABLES - "documents"
            )
        )
    }

    @Test
    fun versaoFutura_passaParaMigracaoDoRoom() {
        assertEquals(
            DatabaseCompatibility.COMPATIBLE,
            evaluateDatabaseCompatibility(userVersion = 2, tables = oldPreTagTables)
        )
    }
}
