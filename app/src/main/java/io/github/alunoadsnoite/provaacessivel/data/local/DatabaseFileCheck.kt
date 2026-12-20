package io.github.alunoadsnoite.provaacessivel.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import java.io.File

/**
 * Lê só os metadados do arquivo (versão + nomes de tabelas), sem abrir o
 * Room e sem alterar nada. Banco inexistente ou vazio = instalação nova.
 */
fun checkDatabaseCompatibility(context: Context): DatabaseCompatibility {
    val file: File = context.getDatabasePath(DATABASE_NAME)
    if (!file.exists() || file.length() == 0L) {
        return DatabaseCompatibility.COMPATIBLE
    }
    var sqlite: SQLiteDatabase? = null
    return try {
        sqlite = SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        val userVersion = sqlite.rawQuery("PRAGMA user_version", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
        val tables = mutableSetOf<String>()
        sqlite.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table'",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0))
            }
        }
        evaluateDatabaseCompatibility(userVersion, tables)
    } catch (e: SQLiteException) {
        DatabaseCompatibility.CORRUPT
    } finally {
        sqlite?.close()
    }
}
