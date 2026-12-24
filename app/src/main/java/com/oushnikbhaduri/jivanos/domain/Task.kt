package com.oushnikbhaduri.jivanos.domain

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
) {
    val isDone: Boolean get() = completedAt != null
}
