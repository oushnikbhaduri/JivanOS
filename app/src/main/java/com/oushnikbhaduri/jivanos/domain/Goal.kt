package com.oushnikbhaduri.jivanos.domain

import java.io.Serializable
import java.time.LocalDate

enum class GoalTerm(val label: String) { SHORT("Short term"), MEDIUM("Medium term"), LONG("Long term") }

enum class GoalStatus(val label: String) {
    ACTIVE("Active"), PAUSED("Resting"), COMPLETED("Completed"), DROPPED("Let go")
}

enum class LinkType { TASK, PROJECT, HABIT }

data class Milestone(val id: String, val title: String, val day: LocalDate? = null, val doneAt: Long? = null) : Serializable

/** Connects an item to a goal, or to one of its milestones. */
data class GoalLink(val type: LinkType, val itemId: String, val milestoneId: String? = null) : Serializable

data class Goal(
    val id: String,
    val title: String,
    val description: String = "",
    val term: GoalTerm = GoalTerm.SHORT,
    val targetDate: LocalDate? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val milestones: List<Milestone> = emptyList(),
    val links: List<GoalLink> = emptyList(),
) : Serializable

enum class ProgressBasis { MILESTONES, TASKS, NOTHING }

data class GoalProgress(val done: Int, val total: Int, val basis: ProgressBasis) {
    /** Always says what the numbers count. */
    val text: String
        get() = when (basis) {
            ProgressBasis.MILESTONES -> "$done of $total milestones"
            ProgressBasis.TASKS -> "$done of $total linked tasks"
            ProgressBasis.NOTHING -> "Add milestones or link tasks to see progress"
        }
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total
}

/** Tasks linked to the goal, directly or through a project. Deleted ones are not in [tasks]. */
fun Goal.linkedTasks(tasks: List<Task>): List<Task> {
    val taskIds = links.filter { it.type == LinkType.TASK }.map { it.itemId }.toSet()
    val projectIds = links.filter { it.type == LinkType.PROJECT }.map { it.itemId }.toSet()
    return tasks.filter { it.id in taskIds || it.projectId in projectIds }
}

/** Milestones count first. Repeating tasks are left out, because they are never finished. */
fun Goal.progress(tasks: List<Task>): GoalProgress {
    if (milestones.isNotEmpty()) {
        return GoalProgress(milestones.count { it.doneAt != null }, milestones.size, ProgressBasis.MILESTONES)
    }
    val linked = linkedTasks(tasks).filter { it.recurrence == null }
    if (linked.isEmpty()) return GoalProgress(0, 0, ProgressBasis.NOTHING)
    return GoalProgress(linked.count { it.isDone }, linked.size, ProgressBasis.TASKS)
}

/** Focus on linked tasks and projects. It supports a goal but never changes its progress. */
fun Goal.focusedMillis(sessions: List<FocusSession>, tasks: List<Task>, now: Long): Long {
    val taskIds = linkedTasks(tasks).map { it.id }.toSet()
    val projectIds = links.filter { it.type == LinkType.PROJECT }.map { it.itemId }.toSet()
    return sessions.filter { !it.needsReview && (it.taskId in taskIds || it.projectId in projectIds) }
        .sumOf { it.focusedMillis(now) }
}

fun List<Goal>.linkedTo(type: LinkType, itemId: String): List<Goal> =
    filter { goal -> goal.links.any { it.type == type && it.itemId == itemId } }
