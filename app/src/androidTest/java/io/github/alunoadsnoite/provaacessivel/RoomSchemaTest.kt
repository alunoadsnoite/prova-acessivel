package io.github.alunoadsnoite.provaacessivel

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.local.entity.AccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineReminderEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamAccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ProfileEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ReminderDeliveryEntity
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import io.github.alunoadsnoite.provaacessivel.domain.model.DeliveryChannel
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomSchemaTest {
    private lateinit var db: AppDatabase
    private val now: Instant = Instant.parse("2026-12-20T15:00:00Z")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun exam(): Long = db.examDao().insert(
        ExamEntity(
            title = "INSS", organization = "INSS", role = "Técnico",
            createdAt = now, updatedAt = now
        )
    )

    private suspend fun deadline(examId: Long): Long = db.deadlineDao().insert(
        DeadlineEntity(
            examId = examId, title = "Laudo", dueZoneId = "America/Recife",
            createdAt = now, updatedAt = now
        )
    )

    @Test
    fun perfilUnico_upsertSubstitui() = runBlocking {
        db.profileDao().upsert(
            ProfileEntity(displayName = "A", createdAt = now, updatedAt = now)
        )
        db.profileDao().upsert(
            ProfileEntity(displayName = "B", createdAt = now, updatedAt = now)
        )
        assertEquals("B", db.profileDao().get()?.displayName)
    }

    @Test
    fun apagarProva_apagaPrazosELembretes() = runBlocking {
        val examId = exam()
        val deadlineId = deadline(examId)
        db.reminderDao().insertAll(
            listOf(
                DeadlineReminderEntity(
                    deadlineId = deadlineId, offsetKind = OffsetKind.D1
                )
            )
        )
        db.reminderDao().markDelivered(
            ReminderDeliveryEntity(
                deadlineId = deadlineId, offsetKind = OffsetKind.D1,
                dueKey = "2026-12-28||America/Recife", deliveredAt = now,
                channel = DeliveryChannel.NOTIFICATION
            )
        )
        db.examDao().delete(examId)
        assertTrue(db.deadlineDao().byExam(examId).isEmpty())
        assertTrue(db.reminderDao().remindersOf(deadlineId).isEmpty())
        assertFalse(
            db.reminderDao().wasDelivered(
                deadlineId, OffsetKind.D1, "2026-12-28||America/Recife"
            )
        )
    }

    @Test
    fun catalogoEmUso_naoApaga() = runBlocking {
        val examId = exam()
        val accId = db.accommodationDao().insertCatalog(
            AccommodationEntity(
                label = "Tempo adicional", isCustom = false, isDefault = false,
                createdAt = now
            )
        )
        db.accommodationDao().upsertJoin(
            ExamAccommodationEntity(
                examId = examId, accommodationId = accId,
                state = AccommodationState.REQUESTED, updatedAt = now
            )
        )
        try {
            db.accommodationDao().deleteCatalog(accId)
            fail("RESTRICT deveria impedir apagar item em uso")
        } catch (expected: SQLiteConstraintException) {
            // correto
        }
    }

    @Test
    fun entregaDuplicada_falha() = runBlocking {
        val examId = exam()
        val deadlineId = deadline(examId)
        val delivery = ReminderDeliveryEntity(
            deadlineId = deadlineId, offsetKind = OffsetKind.DAY,
            dueKey = "2026-12-28||America/Recife", deliveredAt = now,
            channel = DeliveryChannel.NOTIFICATION
        )
        db.reminderDao().markDelivered(delivery)
        try {
            db.reminderDao().markDelivered(delivery)
            fail("índice único de entrega deveria falhar")
        } catch (expected: SQLiteConstraintException) {
            // correto
        }
    }
}
