package io.github.alunoadsnoite.provaacessivel.data.local

import androidx.room.TypeConverter
import io.github.alunoadsnoite.provaacessivel.domain.model.AccommodationState
import io.github.alunoadsnoite.provaacessivel.domain.model.DaySection
import io.github.alunoadsnoite.provaacessivel.domain.model.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.model.DeliveryChannel
import io.github.alunoadsnoite.provaacessivel.domain.model.OffsetKind
import io.github.alunoadsnoite.provaacessivel.domain.model.PcdCompetition
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Enum desconhecido falha alto (valueOf): é erro de migração,
 * nunca vira padrão silencioso.
 */
class Converters {
    @TypeConverter fun instantToLong(v: Instant?): Long? = v?.toEpochMilli()
    @TypeConverter fun longToInstant(v: Long?): Instant? = v?.let(Instant::ofEpochMilli)

    @TypeConverter fun localDateToString(v: LocalDate?): String? = v?.toString()
    @TypeConverter fun stringToLocalDate(v: String?): LocalDate? = v?.let(LocalDate::parse)

    @TypeConverter fun localTimeToString(v: LocalTime?): String? =
        v?.format(DateTimeFormatter.ofPattern("HH:mm"))

    @TypeConverter fun stringToLocalTime(v: String?): LocalTime? = v?.let(LocalTime::parse)

    @TypeConverter fun pcdToString(v: PcdCompetition): String = v.name
    @TypeConverter fun stringToPcd(v: String): PcdCompetition = PcdCompetition.valueOf(v)

    @TypeConverter fun accStateToString(v: AccommodationState): String = v.name
    @TypeConverter fun stringToAccState(v: String): AccommodationState =
        AccommodationState.valueOf(v)

    @TypeConverter fun statusToString(v: DeadlineStatus): String = v.name
    @TypeConverter fun stringToStatus(v: String): DeadlineStatus = DeadlineStatus.valueOf(v)

    @TypeConverter fun offsetToString(v: OffsetKind): String = v.name
    @TypeConverter fun stringToOffset(v: String): OffsetKind = OffsetKind.valueOf(v)

    @TypeConverter fun channelToString(v: DeliveryChannel): String = v.name
    @TypeConverter fun stringToChannel(v: String): DeliveryChannel = DeliveryChannel.valueOf(v)

    @TypeConverter fun sectionToString(v: DaySection): String = v.name
    @TypeConverter fun stringToSection(v: String): DaySection = DaySection.valueOf(v)
}
