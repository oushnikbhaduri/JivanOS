package com.oushnikbhaduri.jivanos.data

import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.Task
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TaskRepository(
    private val dao: TaskDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observeTasks(): Flow<List<Task>> = dao.observeTasks().map { rows -> rows.map { it.toTask() } }

    suspend fun find(id: String): Task? = dao.find(id)?.takeIf { it.task.deletedAt == null }?.toTask()

    suspend fun capture(title: String, dueDate: LocalDate? = null): Task {
        val task = Task(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            dueDate = dueDate,
            createdAt = now(),
        )
        save(task)
        return task
    }

    /** Saves a task with its subtasks. Subtasks missing from [task] are marked as deleted. */
    suspend fun save(task: Task) {
        val time = now()
        val stored = dao.find(task.id)?.subtasks.orEmpty().associateBy { it.id }
        val current = task.subtasks.mapIndexed { index, subtask ->
            SubtaskEntity(
                id = subtask.id,
                taskId = task.id,
                title = subtask.title,
                isDone = subtask.isDone,
                sortOrder = index,
                createdAt = stored[subtask.id]?.createdAt ?: time,
                updatedAt = time,
                deletedAt = null,
            )
        }
        val kept = current.map { it.id }.toSet()
        val removed = stored.values
            .filter { it.id !in kept && it.deletedAt == null }
            .map { it.copy(updatedAt = time, deletedAt = time) }
        dao.saveTask(task.toEntity(updatedAt = time), current + removed)
    }

    suspend fun setDone(id: String, done: Boolean) = now().let { dao.setCompleted(id, it.takeIf { done }, it) }

    /** Puts back an earlier completion state, for Undo. */
    suspend fun setCompletedAt(id: String, completedAt: Long?) = dao.setCompleted(id, completedAt, now())

    suspend fun setArchived(id: String, archived: Boolean) =
        now().let { dao.setArchived(id, it.takeIf { archived }, it) }

    suspend fun setDeleted(id: String, deleted: Boolean) =
        now().let { dao.setDeleted(id, it.takeIf { deleted }, it) }

    suspend fun createBackup(): Backup {
        val (tasks, subtasks) = dao.snapshot()
        return Backup(exportedAt = now(), tasks = tasks, subtasks = subtasks)
    }

    suspend fun restore(backup: Backup) = dao.replaceAll(backup.tasks, backup.subtasks)
}

private fun TaskWithSubtasks.toTask() = Task(
    id = task.id,
    title = task.title,
    notes = task.notes,
    priority = task.priority,
    category = task.category,
    tags = task.tags,
    startDate = task.startDate?.let(LocalDate::parse),
    dueDate = task.dueDate?.let(LocalDate::parse),
    estimateMinutes = task.estimateMinutes,
    subtasks = subtasks
        .filter { it.deletedAt == null }
        .sortedBy { it.sortOrder }
        .map { Subtask(it.id, it.title, it.isDone) },
    completedAt = task.completedAt,
    archivedAt = task.archivedAt,
    createdAt = task.createdAt,
)

private fun Task.toEntity(updatedAt: Long) = TaskEntity(
    id = id,
    title = title,
    notes = notes,
    priority = priority,
    category = category,
    tags = tags,
    startDate = startDate?.toString(),
    dueDate = dueDate?.toString(),
    estimateMinutes = estimateMinutes,
    completedAt = completedAt,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = null,
)
