package com.oushnikbhaduri.jivanos.domain

import java.io.Serializable
import java.time.LocalDate

// Nothing in this package depends on Android, so another client could reuse these rules.

/** Declared from least to most important, because lists sort on this order. */
enum class Priority(val label: String) {
    LOW("Low"),
    NORMAL("Normal"),
    HIGH("High"),
    URGENT("Urgent"),
}

data class Subtask(
    val id: String,
    val title: String,
    val isDone: Boolean = false,
) : Serializable

enum class OccurrenceState { DONE, SKIPPED, MISSED }

/** What happened to one day of a repeating task. */
data class TaskOccurrence(val taskId: String, val day: LocalDate, val state: OccurrenceState, val at: Long)

/** One change to a task's dates, kept so a moved deadline is never hidden. */
data class TaskDateChange(
    val changedAt: Long,
    val oldStart: LocalDate?,
    val oldDue: LocalDate?,
    val newStart: LocalDate?,
    val newDue: LocalDate?,
)

/** Times ending in `At` are UTC milliseconds. Dates are calendar days with no time zone. */
data class Task(
    val id: String,
    val title: String,
    val notes: String = "",
    val priority: Priority = Priority.NORMAL,
    val category: String? = null,
    val tags: List<String> = emptyList(),
    val startDate: LocalDate? = null,
    val dueDate: LocalDate? = null,
    val estimateMinutes: Int? = null,
    val subtasks: List<Subtask> = emptyList(),
    val completedAt: Long? = null,
    val archivedAt: Long? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val recurrence: Recurrence? = null,
    /** The day in the series that this copy stands for. It stays when only the due date moves. */
    val occurrenceDay: LocalDate? = null,
    val projectId: String? = null,
    /** IDs of the tasks to finish first. */
    val waitsFor: Set<String> = emptySet(),
    /** Titles of those that are still open. */
    val waitingFor: List<String> = emptyList(),
    /** When work on the task began. It stays after finishing, so reopening returns to the same place. */
    val doingAt: Long? = null,
) {
    val isDone: Boolean get() = completedAt != null
    val isDoing: Boolean get() = doingAt != null && !isDone
}
