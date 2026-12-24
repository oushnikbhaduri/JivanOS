package com.oushnikbhaduri.jivanos.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TaskList(val label: String) {
    INBOX("Inbox"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    DONE("Done"),
    ARCHIVE("Archive"),
}

/** Every task belongs to exactly one list. */
fun Task.listOn(today: LocalDate): TaskList {
    val dates = listOfNotNull(startDate, dueDate)
    return when {
        archivedAt != null -> TaskList.ARCHIVE
        isDone -> TaskList.DONE
        dates.isEmpty() -> TaskList.INBOX
        dates.any { it <= today } -> TaskList.TODAY
        else -> TaskList.UPCOMING
    }
}

fun Task.isOverdueOn(today: LocalDate): Boolean = !isDone && dueDate != null && dueDate < today

fun List<Task>.inList(list: TaskList, today: LocalDate): List<Task> {
    val tasks = filter { it.listOn(today) == list }
    return when (list) {
        TaskList.INBOX -> tasks.sortedWith(
            compareByDescending<Task> { it.priority }.thenByDescending { it.createdAt },
        )
        TaskList.TODAY -> tasks.sortedWith(
            compareByDescending<Task> { it.isOverdueOn(today) }
                .thenByDescending { it.priority }
                .thenBy { it.dueDate ?: LocalDate.MAX }
                .thenBy { it.createdAt },
        )
        TaskList.UPCOMING -> tasks.sortedWith(
            compareBy<Task> { listOfNotNull(it.startDate, it.dueDate).min() }
                .thenByDescending { it.priority }
                .thenBy { it.createdAt },
        )
        TaskList.DONE -> tasks.sortedByDescending { it.completedAt }
        TaskList.ARCHIVE -> tasks.sortedByDescending { it.archivedAt }
    }
}

/** Tasks finished on a day, with each finished occurrence of a repeating task counted once. */
fun List<Task>.completedOn(day: LocalDate, zone: ZoneId, occurrences: List<TaskOccurrence> = emptyList()): Int {
    fun isOnDay(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate() == day
    return count { it.recurrence == null && it.completedAt?.let(::isOnDay) == true } +
        occurrences.count { it.state == OccurrenceState.DONE && isOnDay(it.at) }
}
