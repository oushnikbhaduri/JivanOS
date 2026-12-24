package com.oushnikbhaduri.jivanos.data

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

    @Query("UPDATE tasks SET archivedAt = :archivedAt, updatedAt = :now WHERE id = :id")
    suspend fun setArchived(id: String, archivedAt: Long?, now: Long)

    @Query("UPDATE tasks SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setDeleted(id: String, deletedAt: Long?, now: Long)

    @Query("SELECT * FROM tasks ORDER BY createdAt, id")
    suspend fun allTasks(): List<TaskEntity>

    @Query("SELECT * FROM subtasks ORDER BY taskId, sortOrder, id")
    suspend fun allSubtasks(): List<SubtaskEntity>

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Transaction
    suspend fun saveTask(task: TaskEntity, subtasks: List<SubtaskEntity>) {
        upsertTasks(listOf(task))
        upsertSubtasks(subtasks)
    }

    @Transaction
    suspend fun snapshot(): Pair<List<TaskEntity>, List<SubtaskEntity>> = allTasks() to allSubtasks()

    /** Runs in one transaction: if any row fails, the existing data stays as it was. */
    @Transaction
    suspend fun replaceAll(tasks: List<TaskEntity>, subtasks: List<SubtaskEntity>) {
        clearTasks()
        upsertTasks(tasks)
        upsertSubtasks(subtasks)
    }
}

@Database(entities = [TaskEntity::class, SubtaskEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class JivanDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}
