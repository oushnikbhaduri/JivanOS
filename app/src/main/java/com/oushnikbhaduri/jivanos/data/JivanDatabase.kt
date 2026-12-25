package com.oushnikbhaduri.jivanos.data

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.OccurrenceState
import com.oushnikbhaduri.jivanos.domain.Priority
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * Every row carries a UUID, created and updated times, and a deleted marker. Deleting only sets
 * the marker, which makes undo possible now and lets a future sync pass deletions on.
 */

@Serializable
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val priority: Priority,
    val category: String?,
    val tags: List<String>,
    /** ISO date such as 2026-12-24, as is [dueDate]. */
    val startDate: String?,
    val dueDate: String?,
    val estimateMinutes: Int?,
    val completedAt: Long?,
    val archivedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    // Added in version 3. The default lets older backups open.
    val recurrence: String? = null,
    val occurrenceDay: String? = null,
    // Added in version 4.
    val projectId: String? = null,
    // Added in version 10.
    val doingAt: Long? = null,
)

@Serializable
@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId")],
)
data class SubtaskEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val isDone: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

data class TaskWithSubtasks(
    @Embedded val task: TaskEntity,
    @Relation(parentColumn = "id", entityColumn = "taskId") val subtasks: List<SubtaskEntity>,
)

/** Written whenever a task's start or due date changes. */
@Serializable
@Entity(tableName = "task_date_changes", indices = [Index("taskId")])
data class TaskDateChangeEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val oldStart: String?,
    val oldDue: String?,
    val newStart: String?,
    val newDue: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

/** One finished, skipped or missed day of a repeating task. */
@Serializable
@Entity(tableName = "task_occurrences", indices = [Index("taskId")])
data class TaskOccurrenceEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val day: String,
    val state: OccurrenceState,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

class Converters {
    @TypeConverter
    fun tagsToText(tags: List<String>): String = Json.encodeToString(tags)

    @TypeConverter
    fun textToTags(text: String): List<String> = Json.decodeFromString(text)
}

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL")
    fun observeTasks(): Flow<List<TaskWithSubtasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun find(id: String): TaskWithSubtasks?

    @Upsert
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Upsert
    suspend fun upsertSubtasks(subtasks: List<SubtaskEntity>)

    @Query("UPDATE tasks SET completedAt = :completedAt, updatedAt = :now WHERE id = :id")
    suspend fun setCompleted(id: String, completedAt: Long?, now: Long)

    @Query("UPDATE tasks SET doingAt = :doingAt, updatedAt = :now WHERE id = :id")
    suspend fun setDoing(id: String, doingAt: Long?, now: Long)

    @Query("UPDATE tasks SET archivedAt = :archivedAt, updatedAt = :now WHERE id = :id")
    suspend fun setArchived(id: String, archivedAt: Long?, now: Long)

    @Query("UPDATE tasks SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setDeleted(id: String, deletedAt: Long?, now: Long)

    @Upsert
    suspend fun upsertDateChanges(changes: List<TaskDateChangeEntity>)

    @Query("SELECT * FROM task_date_changes WHERE taskId = :taskId AND deletedAt IS NULL ORDER BY createdAt DESC")
    fun observeDateChanges(taskId: String): Flow<List<TaskDateChangeEntity>>

    @Upsert
    suspend fun upsertOccurrences(occurrences: List<TaskOccurrenceEntity>)

    @Query("SELECT * FROM task_occurrences WHERE deletedAt IS NULL")
    fun observeOccurrences(): Flow<List<TaskOccurrenceEntity>>

    @Query("SELECT * FROM task_links WHERE deletedAt IS NULL")
    fun observeLinks(): Flow<List<TaskLinkEntity>>

    @Upsert
    suspend fun upsertLinks(links: List<TaskLinkEntity>)

    /** Moves a repeating task on and records what happened to the days before. */
    @Transaction
    suspend fun saveSeries(
        task: TaskEntity,
        subtasks: List<SubtaskEntity>,
        occurrences: List<TaskOccurrenceEntity>,
    ) {
        upsertTasks(listOf(task))
        upsertSubtasks(subtasks)
        upsertOccurrences(occurrences)
    }

    @Transaction
    suspend fun saveTask(task: TaskEntity, subtasks: List<SubtaskEntity>, dateChange: TaskDateChangeEntity?) {
        upsertTasks(listOf(task))
        upsertSubtasks(subtasks)
        upsertDateChanges(listOfNotNull(dateChange))
    }
}

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        TaskDateChangeEntity::class,
        EventEntity::class,
        TimeBlockEntity::class,
        ReminderEntity::class,
        TaskOccurrenceEntity::class,
        EventSkipEntity::class,
        RoutineEntity::class,
        HabitEntity::class,
        HabitScheduleEntity::class,
        HabitEntryEntity::class,
        ProjectEntity::class,
        FocusSessionEntity::class,
        FocusEventEntity::class,
        DailyUsageEntity::class,
        AppLimitEntity::class,
        GoalEntity::class,
        MilestoneEntity::class,
        GoalLinkEntity::class,
        ReflectionEntity::class,
        JournalEntryEntity::class,
        WorkingHoursEntity::class,
        PlanTemplateEntity::class,
        PlanTemplateItemEntity::class,
        TaskLinkEntity::class,
        AppBlockEntity::class,
        BlockOverrideEntity::class,
        ProfileEntity::class,
        NightEntity::class,
    ],
    version = 11,
    exportSchema = true,
    // These versions only add tables and optional columns, so Room can write the steps itself.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11),
    ],
)
@TypeConverters(Converters::class)
abstract class JivanDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun calendarDao(): CalendarDao
    abstract fun habitDao(): HabitDao
    abstract fun projectDao(): ProjectDao
    abstract fun focusDao(): FocusDao
    abstract fun usageDao(): UsageDao
    abstract fun goalDao(): GoalDao
    abstract fun reflectionDao(): ReflectionDao
    abstract fun planningDao(): PlanningDao
    abstract fun blockDao(): BlockDao
    abstract fun profileDao(): ProfileDao
    abstract fun nightDao(): NightDao
    abstract fun backupDao(): BackupDao
}
