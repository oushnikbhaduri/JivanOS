package com.oushnikbhaduri.jivanos.data

import com.oushnikbhaduri.jivanos.domain.OccurrenceState
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TaskDateChange
import com.oushnikbhaduri.jivanos.domain.TaskOccurrence
import com.oushnikbhaduri.jivanos.domain.advanced
import com.oushnikbhaduri.jivanos.domain.rolledTo
import com.oushnikbhaduri.jivanos.domain.wouldLoop
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TaskRepository(
    private val dao: TaskDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observeTasks(): Flow<List<Task>> = combine(dao.observeTasks(), dao.observeLinks()) { rows, links ->
        val tasks = rows.map { it.toTask() }
        val open = tasks.filter { !it.isDone && it.archivedAt == null }.associateBy { it.id }
        val waits = links.groupBy({ it.taskId }, { it.dependsOnId })
        tasks.map { task ->
            val others = waits[task.id] ?: return@map task
            task.copy(waitsFor = others.toSet(), waitingFor = others.mapNotNull { open[it]?.title }.sorted())
        }
    }

    suspend fun find(id: String): Task? = dao.find(id)?.takeIf { it.task.deletedAt == null }?.toTask()?.let { task ->
        task.copy(waitsFor = dao.observeLinks().first().filter { it.taskId == id }.map { it.dependsOnId }.toSet())
    }

    /** Sets what a task waits for. Returns false if a link was left out because it would make a circle. */
    suspend fun setWaitsFor(taskId: String, wanted: Set<String>): Boolean {
        val time = now()
        val stored = dao.observeLinks().first()
        val waits = stored.groupBy({ it.taskId }, { it.dependsOnId }).mapValues { it.value.toSet() } - taskId
        val allowed = wanted.filterNot { wouldLoop(waits, taskId, it) }.toSet()
        val own = stored.filter { it.taskId == taskId }
        val removed = own.filter { it.dependsOnId !in allowed }.map { it.copy(updatedAt = time, deletedAt = time) }
        val added = (allowed - own.map { it.dependsOnId }.toSet()).map {
            TaskLinkEntity(UUID.randomUUID().toString(), taskId, it, time, time, null)
        }
        dao.upsertLinks(removed + added)
        return allowed == wanted
    }

    suspend fun capture(title: String, dueDate: LocalDate? = null, projectId: String? = null, category: String? = null): Task {
        val task = Task(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            dueDate = dueDate,
            createdAt = now(),
            projectId = projectId,
            category = category,
        )
        save(task)
        return task
    }

    /** Saves a task with its subtasks. Subtasks missing from [task] are marked as deleted. */
    suspend fun save(task: Task) {
        val time = now()
        val before = dao.find(task.id)
        val row = task.toEntity(updatedAt = time)
        dao.saveTask(row, subtaskRows(task, before, time), before?.task?.let { dateChange(it, row, time) })
    }

    private fun subtaskRows(task: Task, before: TaskWithSubtasks?, time: Long): List<SubtaskEntity> {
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
        return current + removed
    }

    fun observeOccurrences(): Flow<List<TaskOccurrence>> = dao.observeOccurrences().map { rows ->
        rows.map { TaskOccurrence(it.taskId, LocalDate.parse(it.day), it.state, it.createdAt) }
    }

    /**
     * Finishes or skips the open occurrence of a repeating task and moves it to the next one.
     * After the last one the task itself is done. Returns the way to undo it.
     */
    suspend fun finishOccurrence(task: Task, state: OccurrenceState): suspend () -> Unit {
        val time = now()
        val day = requireNotNull(task.occurrenceDay)
        val next = task.advanced() ?: task.copy(completedAt = time)
        val record = occurrenceRow(task.id, day, state, time)
        dao.saveSeries(next.toEntity(time), subtaskRows(next, dao.find(task.id), time), listOf(record))
        return {
            val undoTime = now()
            dao.saveSeries(
                task.toEntity(undoTime),
                subtaskRows(task, dao.find(task.id), undoTime),
                listOf(record.copy(updatedAt = undoTime, deletedAt = undoTime)),
            )
        }
    }

    /** Leaves one occurrence as a task of its own, and moves the series on. */
    suspend fun separateOccurrence(task: Task): Task {
        val copy = task.copy(
            id = UUID.randomUUID().toString(),
            recurrence = null,
            occurrenceDay = null,
            subtasks = task.subtasks.map { it.copy(id = UUID.randomUUID().toString()) },
        )
        save(copy)
        finishOccurrence(task, OccurrenceState.SKIPPED)
        return copy
    }

    /** Brings repeating tasks up to [today], and remembers the days that passed. */
    suspend fun rollForward(today: LocalDate) {
        for (row in dao.observeTasks().first().filter { it.task.recurrence != null }) {
            val (next, missed) = row.toTask().rolledTo(today) ?: continue
            val time = now()
            val records = missed.map { occurrenceRow(next.id, it, OccurrenceState.MISSED, time) }
            dao.saveSeries(next.toEntity(time), subtaskRows(next, row, time), records)
        }
    }

    private fun occurrenceRow(taskId: String, day: LocalDate, state: OccurrenceState, time: Long) =
        TaskOccurrenceEntity(
            // The same day always gets the same ID, so it can never be counted twice.
            id = UUID.nameUUIDFromBytes("$taskId/$day".encodeToByteArray()).toString(),
            taskId = taskId,
            day = day.toString(),
            state = state,
            createdAt = time,
            updatedAt = time,
            deletedAt = null,
        )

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

    /** Marks work as begun, or puts back an earlier time for Undo. */
    suspend fun setDoing(id: String, since: Long?) = dao.setDoing(id, since, now())

    suspend fun setDoing(id: String, doing: Boolean) = setDoing(id, now().takeIf { doing })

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
    recurrence = task.recurrence?.let(Recurrence::parse),
    occurrenceDay = task.occurrenceDay.toDate(),
    projectId = task.projectId,
    doingAt = task.doingAt,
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
    recurrence = recurrence?.encode(),
    occurrenceDay = occurrenceDay?.toString(),
    projectId = projectId,
    doingAt = doingAt,
)
