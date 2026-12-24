package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val category: String?,
    val allDay: Boolean,
    val startDate: String?,
    val endDate: String?,
    val startAt: Long?,
    val endAt: Long?,
    val zone: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val recurrence: String? = null,
)

/** A day left out of a repeating event. */
@Serializable
@Entity(tableName = "event_skips", indices = [Index("eventId")])
data class EventSkipEntity(
    @PrimaryKey val id: String,
    val eventId: String,
    val day: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "time_blocks", indices = [Index("taskId")])
data class TimeBlockEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val startAt: Long,
    val endAt: Long,
    val zone: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "reminders", indices = [Index("owner", "ownerId")])
data class ReminderEntity(
    @PrimaryKey val id: String,
    val owner: ReminderOwner,
    val ownerId: String,
    val minutesBefore: Int?,
    val minuteOfDay: Int?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface CalendarDao {
    @Query("SELECT * FROM events WHERE deletedAt IS NULL")
    fun observeEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM time_blocks WHERE deletedAt IS NULL")
    fun observeBlocks(): Flow<List<TimeBlockEntity>>

    @Query("SELECT * FROM reminders WHERE deletedAt IS NULL")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun findEvent(id: String): EventEntity?

    @Query("SELECT * FROM time_blocks WHERE id = :id")
    suspend fun findBlock(id: String): TimeBlockEntity?

    @Query("SELECT * FROM reminders WHERE owner = :owner AND ownerId = :ownerId AND deletedAt IS NULL")
    suspend fun findReminders(owner: ReminderOwner, ownerId: String): List<ReminderEntity>

    @Upsert
    suspend fun upsertEvent(event: EventEntity)

    @Upsert
    suspend fun upsertEvents(events: List<EventEntity>)

    @Query("UPDATE events SET deletedAt = :now, updatedAt = :now WHERE id IN (:ids)")
    suspend fun deleteEvents(ids: List<String>, now: Long)

    @Upsert
    suspend fun upsertBlock(block: TimeBlockEntity)

    @Upsert
    suspend fun upsertReminders(reminders: List<ReminderEntity>)

    @Query("UPDATE events SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setEventDeleted(id: String, deletedAt: Long?, now: Long)

    @Query("UPDATE time_blocks SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setBlockDeleted(id: String, deletedAt: Long?, now: Long)

    @Query("SELECT * FROM event_skips WHERE deletedAt IS NULL")
    fun observeSkips(): Flow<List<EventSkipEntity>>

    @Upsert
    suspend fun upsertSkip(skip: EventSkipEntity)

    @Transaction
    suspend fun saveEvent(event: EventEntity, reminders: List<ReminderEntity>) {
        upsertEvent(event)
        upsertReminders(reminders)
    }

    @Transaction
    suspend fun saveBlock(block: TimeBlockEntity, reminders: List<ReminderEntity>) {
        upsertBlock(block)
        upsertReminders(reminders)
    }
}
