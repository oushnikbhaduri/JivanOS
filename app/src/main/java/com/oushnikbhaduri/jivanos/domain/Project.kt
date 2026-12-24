package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate

enum class ProjectStatus(val label: String) { ACTIVE("Active"), PAUSED("Paused"), COMPLETED("Completed") }

data class Project(
    val id: String,
    val name: String,
    val description: String = "",
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val startDate: LocalDate? = null,
    val dueDate: LocalDate? = null,
    val archivedAt: Long? = null,
)

/** Such as "2 of 5 tasks done". */
fun Project.progressText(tasks: List<Task>): String {
    val own = tasks.filter { it.projectId == id }
    return if (own.isEmpty()) "No tasks yet" else "${own.count { it.isDone }} of ${own.size} tasks done"
}
