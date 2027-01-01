package com.isaacthevibecoder.focusdiscipline.data

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.Upsert
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

class Converters {
    @TypeConverter
    fun fromDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toDate(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun fromTime(time: LocalTime?): Int? = time?.let { it.hour * 60 + it.minute }

    @TypeConverter
    fun toTime(value: Int?): LocalTime? = value?.let { LocalTime.of(it / 60, it % 60) }

    @TypeConverter
    fun fromDateTime(value: LocalDateTime?): String? = value?.toString()

    @TypeConverter
    fun toDateTime(value: String?): LocalDateTime? = value?.let { LocalDateTime.parse(it) }

    @TypeConverter
    fun fromDays(days: Set<DayOfWeek>): Int =
        days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

    @TypeConverter
    fun toDays(mask: Int): Set<DayOfWeek> =
        DayOfWeek.values().filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()
}

@Dao
interface PlannerDao {
    @Query("SELECT * FROM commitments")
    fun observeCommitments(): Flow<List<Commitment>>

    @Query("SELECT * FROM day_records")
    fun observeRecords(): Flow<List<DayRecord>>

    @Query("SELECT * FROM commitments")
    suspend fun allCommitments(): List<Commitment>

    @Query("SELECT * FROM day_records")
    suspend fun allRecords(): List<DayRecord>

    @Query("SELECT * FROM commitments WHERE id = :id")
    suspend fun commitment(id: Long): Commitment?

    @Query("SELECT * FROM day_records WHERE commitmentId = :id")
    suspend fun recordsFor(id: Long): List<DayRecord>

    @Query("SELECT * FROM day_records WHERE commitmentId = :id AND date = :date")
    suspend fun record(id: Long, date: LocalDate): DayRecord?

    @Insert
    suspend fun insert(commitment: Commitment): Long

    @Update
    suspend fun update(commitment: Commitment)

    @Query("DELETE FROM commitments WHERE id = :id")
    suspend fun deleteCommitment(id: Long)

    @Upsert
    suspend fun save(record: DayRecord)

    @Query("DELETE FROM day_records WHERE commitmentId = :id AND date = :date")
    suspend fun deleteRecord(id: Long, date: LocalDate)

    @Query("DELETE FROM day_records WHERE commitmentId = :id AND date >= :from AND movedTo IS NULL")
    suspend fun deleteRecordsFrom(id: Long, from: LocalDate)

    @Query("UPDATE day_records SET commitmentId = :newId WHERE commitmentId = :oldId AND date >= :from")
    suspend fun moveRecords(oldId: Long, newId: Long, from: LocalDate)

    @Query("UPDATE commitments SET movedFromId = :newId WHERE movedFromId = :oldId AND movedFromDate >= :from")
    suspend fun relinkMovedCopies(oldId: Long, newId: Long, from: LocalDate)

    @Query("SELECT * FROM miss_reasons")
    fun observeMissReasons(): Flow<List<MissReason>>

    @Query("SELECT * FROM miss_reasons")
    suspend fun allMissReasons(): List<MissReason>

    @Upsert
    suspend fun save(reason: MissReason)

    /** Reasons for rescheduled days stay, because those days stay in the history. */
    @Query(
        "DELETE FROM miss_reasons WHERE commitmentId = :id AND date >= :from AND date NOT IN " +
            "(SELECT date FROM day_records WHERE commitmentId = :id AND movedTo IS NOT NULL)",
    )
    suspend fun deleteMissReasonsFrom(id: Long, from: LocalDate)

    @Query("UPDATE miss_reasons SET commitmentId = :newId WHERE commitmentId = :oldId AND date >= :from")
    suspend fun moveMissReasons(oldId: Long, newId: Long, from: LocalDate)
}

// Version 2 added the miss_reasons table. The upgrade only adds it; saved plans are not touched.
@Database(
    entities = [Commitment::class, DayRecord::class, MissReason::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Converters::class)
abstract class PlannerDatabase : RoomDatabase() {
    abstract fun dao(): PlannerDao
}
