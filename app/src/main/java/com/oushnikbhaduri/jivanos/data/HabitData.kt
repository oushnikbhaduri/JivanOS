package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.ScheduleKind
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val unit: String,
    val minimum: Int,
    val ideal: Int?,
    val routineId: String?,
    val sortOrder: Int,
    val archivedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "habit_schedules", indices = [Index("habitId")])
data class HabitScheduleEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val fromDay: String,
    val kind: ScheduleKind,
    /** Names such as MONDAY. */
    val weekdays: List<String>,
    val timesPerWeek: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "habit_entries", indices = [Index("habitId", "day", unique = true)])
data class HabitEntryEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val day: String,
    val amount: Int,
    val skipped: Boolean,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface HabitDao {
    @Query("SELECT * FROM routines WHERE deletedAt IS NULL ORDER BY sortOrder")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM habits WHERE deletedAt IS NULL ORDER BY sortOrder")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_schedules WHERE deletedAt IS NULL")
    fun observeSchedules(): Flow<List<HabitScheduleEntity>>

    @Query("SELECT * FROM habit_entries WHERE deletedAt IS NULL")
    fun observeEntries(): Flow<List<HabitEntryEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun find(id: String): HabitEntity?

    @Upsert suspend fun upsertRoutines(rows: List<RoutineEntity>)
    @Upsert suspend fun upsertHabits(rows: List<HabitEntity>)
    @Upsert suspend fun upsertSchedules(rows: List<HabitScheduleEntity>)
    @Upsert suspend fun upsertEntries(rows: List<HabitEntryEntity>)

    @Transaction
    suspend fun save(routine: RoutineEntity?, habit: HabitEntity, schedule: HabitScheduleEntity?) {
        upsertRoutines(listOfNotNull(routine))
        upsertHabits(listOf(habit))
        upsertSchedules(listOfNotNull(schedule))
    }
}
