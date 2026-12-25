package com.oushnikbhaduri.jivanos.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class Reflection(
    val day: LocalDate,
    val intention: String = "",
    val wentWell: String = "",
    val wasHard: String = "",
    val comesNext: String = "",
) {
    val hasEvening: Boolean get() = listOf(wentWell, wasHard, comesNext).any { it.isNotBlank() }
}

data class JournalEntry(val id: String, val day: LocalDate, val text: String, val tags: List<String> = emptyList())

/** Finds entries that contain every word, in the text or the tags. */
fun List<JournalEntry>.search(query: String): List<JournalEntry> {
    val words = query.split(" ").filter { it.isNotBlank() }
    return filter { entry -> words.all { word -> (entry.tags + entry.text).any { it.contains(word.removePrefix("#"), ignoreCase = true) } } }
}

/** One record behind a number in a summary. */
data class SummaryLine(val title: String, val detail: String, val type: LinkType? = null, val itemId: String = "")

/** What happened from [from] to [to]. It describes and never explains why. */
data class Summary(
    val from: LocalDate,
    val to: LocalDate,
    val finished: List<SummaryLine>,
    val habits: List<SummaryLine>,
    val habitTotal: Consistency,
    val focus: List<SummaryLine>,
    val focusMillis: Long,
    val planned: List<SummaryLine>,
    val plannedMillis: Long,
    /** Null when no complete day is known. */
    val screenAverage: Long?,
    val screen: List<SummaryLine>,
    /** Finished days of the period without complete screen time. */
    val screenDaysMissing: Int,
    val reflectionDays: Int,
    /** Null when no night is recorded. */
    val sleepAverage: Long? = null,
    val sleep: List<SummaryLine> = emptyList(),
    val sleepDaysMissing: Int = 0,
)

data class SummarySource(
    val tasks: List<Task> = emptyList(),
    val occurrences: List<TaskOccurrence> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val sessions: List<FocusSession> = emptyList(),
    val blocks: List<TimeBlock> = emptyList(),
    val usage: List<AppUsage> = emptyList(),
    val reflections: List<Reflection> = emptyList(),
    val nights: List<Night> = emptyList(),
)

fun SummarySource.summarize(from: LocalDate, to: LocalDate, now: Long, zone: ZoneId): Summary {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val days = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.toList()
    val titles = tasks.associate { it.id to it.title }
    fun dayOf(millis: Long) = millis.toLocal(zone).toLocalDate()

    val finished = (
        tasks.filter { it.recurrence == null && it.completedAt != null }.map { Triple(it.id, it.title, it.completedAt!!) } +
            occurrences.filter { it.state == OccurrenceState.DONE }
                .map { Triple(it.taskId, titles[it.taskId] ?: "Deleted task", it.at) }
        ).filter { dayOf(it.third) in from..to }.sortedBy { it.third }

    val practised = habits.map { it to it.consistency(from, to, today) }.filter { it.second.due > 0 }

    val focusByTask = sessions.filter { !it.needsReview }
        .groupBy { it.taskId to titles[it.taskId] }
        .mapValues { (_, own) -> days.sumOf { own.focusedOn(it, zone, now) } }
        .filterValues { it > 0 }.entries.sortedByDescending { it.value }

    // Only planned time that has passed can be compared with real focus.
    val passed = blocks.filter { it.taskId in titles && it.endAt <= now && dayOf(it.startAt) in from..to }
    val screen = days.associateWith { day -> usage.filter { it.day == day && it.complete }.sumOf { it.millis } }
    val screenDays = usage.filter { it.complete }.map { it.day }.toSet()

    val sleepByDay = nights.byDay(zone).filterKeys { it in from..to }.mapValues { (_, own) -> own.sumOf { it.length } }

    return Summary(
        from = from,
        to = to,
        finished = finished.map { (id, title, at) -> SummaryLine(title, formatDay(dayOf(at), today), LinkType.TASK, id) },
        habits = practised.map { (habit, result) ->
            SummaryLine(habit.name, "${result.done} of ${result.due}", LinkType.HABIT, habit.id)
        },
        habitTotal = Consistency(practised.sumOf { it.second.done }, practised.sumOf { it.second.due }),
        focus = focusByTask.map { (key, millis) ->
            val (id, title) = key
            SummaryLine(title ?: "Other focus", formatFocus(millis), LinkType.TASK.takeIf { title != null }, id.orEmpty())
        },
        focusMillis = focusByTask.sumOf { it.value },
        planned = passed.sortedBy { it.startAt }.map {
            val day = formatDay(dayOf(it.startAt), today)
            SummaryLine(titles.getValue(it.taskId), "$day, ${formatFocus(it.endAt - it.startAt)}", LinkType.TASK, it.taskId)
        },
        plannedMillis = passed.sumOf { it.endAt - it.startAt },
        screenAverage = usage.dailyAverage(from, to),
        screen = days.filter { it in screenDays }.map { SummaryLine(formatDay(it, today), formatFocus(screen.getValue(it))) },
        screenDaysMissing = days.count { it < today && it !in screenDays },
        reflectionDays = reflections.count { it.day in from..to && (it.intention.isNotBlank() || it.hasEvening) },
        sleepAverage = sleepByDay.values.takeIf { it.isNotEmpty() }?.average()?.toLong(),
        sleep = sleepByDay.entries.sortedBy { it.key }.map { SummaryLine(formatDay(it.key, today), formatFocus(it.value)) },
        sleepDaysMissing = days.count { it <= today && it !in sleepByDay },
    )
}
