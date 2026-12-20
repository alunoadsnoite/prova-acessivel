package io.github.alunoadsnoite.provaacessivel.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.alunoadsnoite.provaacessivel.data.local.dao.AccommodationDao
import io.github.alunoadsnoite.provaacessivel.data.local.dao.DayPlanDao
import io.github.alunoadsnoite.provaacessivel.data.local.dao.DeadlineDao
import io.github.alunoadsnoite.provaacessivel.data.local.dao.DocumentDao
import io.github.alunoadsnoite.provaacessivel.data.local.dao.ExamDao
import io.github.alunoadsnoite.provaacessivel.data.local.dao.ProfileDao
import io.github.alunoadsnoite.provaacessivel.data.local.dao.ReminderDao
import io.github.alunoadsnoite.provaacessivel.data.local.entity.AccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DayChecklistItemEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DeadlineReminderEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DocumentEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamAccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamDayPlanEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ExamEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ProfileEntity
import io.github.alunoadsnoite.provaacessivel.data.local.entity.ReminderDeliveryEntity

@Database(
    entities = [
        ProfileEntity::class,
        AccommodationEntity::class,
        ExamEntity::class,
        ExamAccommodationEntity::class,
        DeadlineEntity::class,
        DeadlineReminderEntity::class,
        ReminderDeliveryEntity::class,
        DocumentEntity::class,
        ExamDayPlanEntity::class,
        DayChecklistItemEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun examDao(): ExamDao
    abstract fun deadlineDao(): DeadlineDao
    abstract fun reminderDao(): ReminderDao
    abstract fun accommodationDao(): AccommodationDao
    abstract fun documentDao(): DocumentDao
    abstract fun dayPlanDao(): DayPlanDao
}
