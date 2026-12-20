package io.github.alunoadsnoite.provaacessivel.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

/** Tabela nasce no Marco 1; uso (cofre) no Marco 3. */
@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("examId"), Index("category")]
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    val examId: Long? = null,
    val category: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val issuedDate: LocalDate? = null,
    val expiresDate: LocalDate? = null,
    val notes: String? = null,
    val importedAt: Instant
)
