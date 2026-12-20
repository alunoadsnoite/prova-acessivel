package io.github.alunoadsnoite.provaacessivel.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val organization: String,
    val role: String,
    val board: String = "",
    val examDateMillis: Long? = null,
    val examHasTime: Boolean = false,
    val city: String = "",
    val venue: String = "",
    val room: String = "",
    val editalReference: String = "",
    val registrationNumber: String = "",
    /** "yes", "no" ou "unspecified" */
    val competesAsPcd: String = "unspecified",
    val notes: String = "",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "deadlines",
    foreignKeys = [ForeignKey(
        entity = ExamEntity::class,
        parentColumns = ["id"],
        childColumns = ["examId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("examId")]
)
data class DeadlineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val templateKey: String? = null,
    val title: String,
    val dueMillis: Long? = null,
    val hasTime: Boolean = false,
    /** DeadlineStatus.name */
    val status: String = "TODO",
    val completedAt: Long? = null,
    /** Antecedências em minutos, separadas por vírgula. Ex.: "4320,1440,0" */
    val reminderOffsets: String = "4320,1440,0",
    val sourceNote: String = "",
    val notes: String = "",
    val enabled: Boolean = true,
    val sortOrder: Int = 0
) {
    fun offsets(): List<Int> =
        reminderOffsets.split(",").mapNotNull { it.trim().toIntOrNull() }
}

@Entity(
    tableName = "accommodations",
    indices = [Index("examId")]
)
data class AccommodationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** null = acomodação padrão do perfil */
    val examId: Long? = null,
    val label: String,
    /** "requested" ou "approved" (no perfil, sempre "requested") */
    val state: String = "requested",
    val sortOrder: Int = 0
)

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "",
    val cardPhrase: String = "",
    val remindersEnabled: Boolean = true,
    val onboardingDone: Boolean = false
)

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY archived ASC, createdAt DESC")
    fun observeAll(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE id = :id")
    fun observeById(id: Long): Flow<ExamEntity?>

    @Query("SELECT * FROM exams WHERE id = :id")
    suspend fun byId(id: Long): ExamEntity?

    @Insert
    suspend fun insert(exam: ExamEntity): Long

    @Update
    suspend fun update(exam: ExamEntity)

    @Delete
    suspend fun delete(exam: ExamEntity)
}

@Dao
interface DeadlineDao {
    @Query("SELECT * FROM deadlines WHERE examId = :examId ORDER BY sortOrder ASC, id ASC")
    fun observeForExam(examId: Long): Flow<List<DeadlineEntity>>

    @Query("SELECT * FROM deadlines WHERE enabled = 1")
    fun observeAllEnabled(): Flow<List<DeadlineEntity>>

    @Query("SELECT * FROM deadlines WHERE id = :id")
    suspend fun byId(id: Long): DeadlineEntity?

    @Insert
    suspend fun insert(deadline: DeadlineEntity): Long

    @Insert
    suspend fun insertAll(deadlines: List<DeadlineEntity>)

    @Update
    suspend fun update(deadline: DeadlineEntity)

    @Delete
    suspend fun delete(deadline: DeadlineEntity)
}

@Dao
interface AccommodationDao {
    @Query("SELECT * FROM accommodations WHERE examId = :examId ORDER BY sortOrder ASC, id ASC")
    fun observeForExam(examId: Long): Flow<List<AccommodationEntity>>

    @Query("SELECT * FROM accommodations WHERE examId IS NULL ORDER BY sortOrder ASC, id ASC")
    fun observeProfileDefaults(): Flow<List<AccommodationEntity>>

    @Query("SELECT * FROM accommodations WHERE examId IS NULL ORDER BY sortOrder ASC, id ASC")
    suspend fun profileDefaults(): List<AccommodationEntity>

    @Insert
    suspend fun insert(accommodation: AccommodationEntity): Long

    @Insert
    suspend fun insertAll(accommodations: List<AccommodationEntity>)

    @Update
    suspend fun update(accommodation: AccommodationEntity)

    @Delete
    suspend fun delete(accommodation: AccommodationEntity)

    @Query("DELETE FROM accommodations WHERE examId = :examId")
    suspend fun deleteForExam(examId: Long)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE id = 1")
    fun observe(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 1")
    suspend fun get(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: ProfileEntity)
}

@Database(
    entities = [
        ExamEntity::class,
        DeadlineEntity::class,
        AccommodationEntity::class,
        ProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun examDao(): ExamDao
    abstract fun deadlineDao(): DeadlineDao
    abstract fun accommodationDao(): AccommodationDao
    abstract fun profileDao(): ProfileDao
}
