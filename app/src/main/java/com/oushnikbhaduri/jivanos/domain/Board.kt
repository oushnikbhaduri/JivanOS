package com.oushnikbhaduri.jivanos.domain

/** The three columns of the board. Lists by date stay separate, because a stage says nothing about time. */
enum class Stage(val label: String) { TODO("To do"), DOING("Doing"), DONE("Done") }

val Task.stage: Stage
    get() = when {
        isDone -> Stage.DONE
        isDoing -> Stage.DOING
        else -> Stage.TODO
    }

/** Archived tasks are left out. Done keeps only tasks finished since [doneSince], newest first. */
fun List<Task>.onBoard(stage: Stage, doneSince: Long): List<Task> {
    val tasks = filter { it.archivedAt == null && it.stage == stage }
    return when (stage) {
        Stage.DONE -> tasks.filter { it.completedAt!! >= doneSince }.sortedByDescending { it.completedAt }
        Stage.DOING -> tasks.sortedBy { it.doingAt }
        Stage.TODO -> tasks.sortedWith(
            compareBy<Task> { it.dueDate ?: it.startDate ?: java.time.LocalDate.MAX }
                .thenByDescending { it.priority }
                .thenBy { it.createdAt },
        )
    }
}
