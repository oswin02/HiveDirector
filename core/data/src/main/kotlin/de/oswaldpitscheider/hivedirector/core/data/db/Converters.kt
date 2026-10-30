package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Column formats: UUIDs as text, dates as ISO text (sortable), points in time as epoch milliseconds. */
class Converters {
    @TypeConverter
    fun uuidToText(value: UUID?): String? = value?.toString()

    @TypeConverter
    fun textToUuid(value: String?): UUID? = value?.let(UUID::fromString)

    @TypeConverter
    fun dateToText(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun textToDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun instantToMillis(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun millisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)
}
