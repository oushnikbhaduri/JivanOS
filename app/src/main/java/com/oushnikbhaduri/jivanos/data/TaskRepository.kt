package com.oushnikbhaduri.jivanos.data

import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TaskDateChange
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
        val before = dao.find(task.id)
        val stored = before?.subtasks.orEmpty().associateBy { it.id }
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
        val row = task.toEntity(updatedAt = time)
        dao.saveTask(row, current + removed, before?.task?.let { dateChange(it, row, time) })
    }

    private fun dateChange(old: TaskEntity, new: TaskEntity, time: Long): TaskDateChangeEntity? =
        if (old.startDate == new.startDate && old.dueDate == new.dueDate) {
            null
        } else {
            TaskDateChangeEntity(
                id = UUID.randomUUID().toString(),
                taskId = new.id,
                oldStart = old.startDate,
                oldDue = old.dueDate,
                newStart = new.startDate,
                newDue = new.dueDate,
                createdAt = time,
                updatedAt = time,
                deletedAt = null,
            )
        }

    fun observeDateChanges(taskId: String): Flow<List<TaskDateChange>> =
        dao.observeDateChanges(taskId).map { rows ->
            rows.map {
                TaskDateChange(
                    it.createdAt, it.oldStart.toDate(), it.oldDue.toDate(), it.newStart.toDate(), it.newDue.toDate(),
                )
            }
        }

    suspend fun setDone(id: String, done: Boolean) = now().let { dao.setCompleted(id, it.takeIf { done }, it) }

    /** Puts back an earlier completion state, for Undo. */
    suspend fun setCompletedAt(id: String, completedAt: Long?) = dao.setCompleted(id, completedAt, now())

    suspend fun setArchived(id: String, archived: Boolean) =
        now().let { dao.setArchived(id, it.takeIf { archived }, it) }

    suspend fun setDeleted(id: String, deleted: Boolean) =
        now().let { dao.setDeleted(id, it.takeIf { deleted }, it) }
}

private fun String?.toDate(): LocalDate? = this?.let(LocalDate::parse)

private fun TaskWithSubtasks.toTask() = Task(
    id = task.id,
    title = task.title,
    notes = task.notes,
    priority = task.priority,
    category = task.category,
    tags = task.tags,
    startDate = task.startDate.toDate(),
    dueDate = task.dueDate.toDate(),
    estimateMinutes = task.estimateMinutes,
    subtasks = subtasks
        .filter { it.deletedAt == null }
        .sortedBy { it.sortOrder }
        .map { Subtask(it.id, it.title, it.isDone) },
    completedAt = task.completedAt,
    archivedAt = task.archivedAt,
    createdAt = task.createdAt,
    updatedAt = task.updatedAt,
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
