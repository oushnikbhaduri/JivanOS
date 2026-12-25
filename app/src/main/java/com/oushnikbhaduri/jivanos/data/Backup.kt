package com.oushnikbhaduri.jivanos.data

import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.wouldLoop
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The whole database as one readable JSON file, including deleted markers. */
@Serializable
data class Backup(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: Long,
    val tasks: List<TaskEntity>,
    val subtasks: List<SubtaskEntity>,
    // Added in version 2. Older files do not have them.
    val taskDateChanges: List<TaskDateChangeEntity> = emptyList(),
    val events: List<EventEntity> = emptyList(),
    val timeBlocks: List<TimeBlockEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    // Added in version 3.
    val taskOccurrences: List<TaskOccurrenceEntity> = emptyList(),
    val eventSkips: List<EventSkipEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitSchedules: List<HabitScheduleEntity> = emptyList(),
    val habitEntries: List<HabitEntryEntity> = emptyList(),
    // Added in version 4.
    val projects: List<ProjectEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val focusEvents: List<FocusEventEntity> = emptyList(),
    // Added in version 5.
    val dailyUsage: List<DailyUsageEntity> = emptyList(),
    val appLimits: List<AppLimitEntity> = emptyList(),
    // Added in version 6.
    val goals: List<GoalEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val goalLinks: List<GoalLinkEntity> = emptyList(),
    // Added in version 7.
    val reflections: List<ReflectionEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    // Added in version 8.
    val workingHours: List<WorkingHoursEntity> = emptyList(),
    val planTemplates: List<PlanTemplateEntity> = emptyList(),
    val planTemplateItems: List<PlanTemplateItemEntity> = emptyList(),
    val taskLinks: List<TaskLinkEntity> = emptyList(),
    // Added in version 9.
    val appBlocks: List<AppBlockEntity> = emptyList(),
    val blockOverrides: List<BlockOverrideEntity> = emptyList(),
    // Added in version 10.
    val profile: List<ProfileEntity> = emptyList(),
    // Added in version 11.
    val nights: List<NightEntity> = emptyList(),
) {
    val visibleTaskCount: Int get() = tasks.count { it.deletedAt == null }
    val visibleEventCount: Int get() = events.count { it.deletedAt == null }

    /** Such as "12 tasks, 3 events and 1 habit". */
    val contents: String
        get() = "${counted(visibleTaskCount, "task")}, ${counted(visibleEventCount, "event")} and " +
            counted(habits.count { it.deletedAt == null }, "habit")

    private fun counted(count: Int, name: String) = if (count == 1) "1 $name" else "$count ${name}s"

    companion object {
        const val FORMAT = "jivanos-backup"
        const val VERSION = 11
    }
}

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(backup: Backup): String = json.encodeToString(backup)

    /** Checks everything before returning, so a damaged file never reaches the database. */
    fun decode(text: String): Backup {
        val backup = try {
            json.decodeFromString<Backup>(text)
        } catch (e: IllegalArgumentException) {
            throw BackupException("This file is not a readable JivanOS backup.", e)
        }
        if (backup.format != Backup.FORMAT) {
            throw BackupException("This file is not a JivanOS backup.")
        }
        if (backup.version > Backup.VERSION) {
            throw BackupException("This backup was made by a newer version of JivanOS. Update the app first.")
        }
        val taskIds = backup.tasks.map { it.id }.toSet()
        val consistent = taskIds.size == backup.tasks.size &&
            backup.subtasks.map { it.id }.toSet().size == backup.subtasks.size &&
            backup.subtasks.all { it.taskId in taskIds } &&
            backup.tasks.all { it.isValid() } &&
            backup.subtasks.all { it.title.isNotBlank() } &&
            backup.hasValidCalendar(taskIds) &&
            backup.hasValidHabits(taskIds) &&
            backup.hasValidFocus() &&
            backup.hasValidUsage() &&
            backup.hasValidGoals() &&
            backup.hasValidReflections() &&
            backup.hasValidPlanning(taskIds) &&
            backup.hasValidBlocks()
        if (!consistent) throw BackupException("This backup is damaged, so nothing was changed.")
        return backup
    }

    private fun TaskEntity.isValid(): Boolean = title.isNotBlank() &&
        startDate.isDateOrNull() &&
        dueDate.isDateOrNull() &&
        (estimateMinutes == null || estimateMinutes > 0) &&
        recurrence.isRuleOrNull() && occurrenceDay.isDateOrNull() &&
        (recurrence == null) == (occurrenceDay == null)

    private fun Backup.hasValidCalendar(taskIds: Set<String>): Boolean {
        val idLists = listOf(
            taskDateChanges.map { it.id }, events.map { it.id }, timeBlocks.map { it.id }, reminders.map { it.id },
        )
        return idLists.all { it.toSet().size == it.size } &&
            taskDateChanges.all { change ->
                change.taskId in taskIds &&
                    listOf(change.oldStart, change.oldDue, change.newStart, change.newDue).all { it.isDateOrNull() }
            } &&
            events.all { it.isValid() } &&
            timeBlocks.all { it.taskId in taskIds && it.endAt > it.startAt && it.zone.isZone() } &&
            reminders.all { it.isValid() }
    }

    private fun Backup.hasValidReflections(): Boolean =
        reflections.map { it.id }.toSet().size == reflections.size &&
            reflections.map { it.day }.toSet().size == reflections.size &&
            reflections.all { it.day.isDateOrNull() } &&
            journalEntries.map { it.id }.toSet().size == journalEntries.size &&
            journalEntries.all { it.day.isDateOrNull() }

    private fun Backup.hasValidPlanning(taskIds: Set<String>): Boolean {
        val templateIds = planTemplates.map { it.id }.toSet()
        val links = taskLinks.filter { it.deletedAt == null }
        val waits = links.groupBy({ it.taskId }, { it.dependsOnId }).mapValues { it.value.toSet() }
        return listOf(
            workingHours.map { it.id }, workingHours.map { it.weekday }, planTemplates.map { it.id },
            planTemplateItems.map { it.id }, taskLinks.map { it.id },
        ).all { it.toSet().size == it.size } &&
            workingHours.all { row ->
                DayOfWeek.entries.any { it.name == row.weekday } &&
                    row.startMinute >= 0 && row.endMinute in row.startMinute + 1..1440
            } &&
            planTemplates.all { it.name.isNotBlank() && (it.days == 1 || it.days == 7) } &&
            planTemplateItems.all {
                it.templateId in templateIds && it.title.isNotBlank() && it.dayOffset in 0..6 &&
                    it.startMinute in 0..1439 && it.minutes > 0
            } &&
            taskLinks.all { it.taskId in taskIds && it.dependsOnId in taskIds } &&
            links.none { wouldLoop(waits, it.taskId, it.dependsOnId) }
    }

    private fun Backup.hasValidBlocks(): Boolean =
        listOf(appBlocks.map { it.id }, appBlocks.map { it.app }, blockOverrides.map { it.id })
            .all { it.toSet().size == it.size } &&
            appBlocks.all { it.app.isNotBlank() } && blockOverrides.all { it.app.isNotBlank() } &&
            profile.count { it.deletedAt == null } <= 1 && hasValidNights()

    /** Nights never overlap, and only the last one can still be going on. */
    private fun Backup.hasValidNights(): Boolean {
        val kept = nights.filter { it.deletedAt == null }.sortedBy { it.bedAt }
        return nights.map { it.id }.toSet().size == nights.size &&
            nights.all { it.upAt == null || it.upAt > it.bedAt } &&
            kept.zipWithNext().all { (first, next) -> first.upAt != null && first.upAt <= next.bedAt }
    }

    private fun Backup.hasValidGoals(): Boolean {
        val goalIds = goals.map { it.id }.toSet()
        return listOf(goals.map { it.id }, milestones.map { it.id }, goalLinks.map { it.id })
            .all { it.toSet().size == it.size } &&
            goals.all { it.title.isNotBlank() && it.targetDate.isDateOrNull() } &&
            milestones.all { it.goalId in goalIds && it.title.isNotBlank() && it.day.isDateOrNull() } &&
            goalLinks.all { it.goalId in goalIds }
    }

    private fun Backup.hasValidUsage(): Boolean =
        dailyUsage.map { it.day to it.app }.toSet().size == dailyUsage.size &&
            dailyUsage.all { it.day.isDateOrNull() && it.app.isNotBlank() && it.millis in 0..MAX_DAY_MILLIS } &&
            appLimits.map { it.app }.toSet().size == appLimits.size &&
            appLimits.all { it.deletedAt != null || (it.minutes > 0 && it.warnMinutes in 0..it.minutes) }

    private const val MAX_DAY_MILLIS = 25 * 60 * 60_000L

    private fun Backup.hasValidFocus(): Boolean {
        val sessionIds = focusSessions.map { it.id }.toSet()
        return listOf(projects.map { it.id }, focusSessions.map { it.id }, focusEvents.map { it.id })
            .all { it.toSet().size == it.size } &&
            projects.all { it.name.isNotBlank() && it.startDate.isDateOrNull() && it.dueDate.isDateOrNull() } &&
            focusSessions.all { session ->
                (session.plannedMinutes ?: 1) > 0 && session.breakMinutes >= 0 &&
                    (session.endedAt == null || session.endedAt >= session.startedAt)
            } &&
            focusEvents.all { it.sessionId in sessionIds }
    }

    private fun Backup.hasValidHabits(taskIds: Set<String>): Boolean {
        val habitIds = habits.map { it.id }.toSet()
        val eventIds = events.map { it.id }.toSet()
        val idLists = listOf(
            taskOccurrences.map { it.id }, eventSkips.map { it.id }, routines.map { it.id }, habits.map { it.id },
            habitSchedules.map { it.id }, habitEntries.map { it.id }, habitEntries.map { it.habitId to it.day },
        )
        return idLists.all { it.toSet().size == it.size } &&
            taskOccurrences.all { it.taskId in taskIds && it.day.isDateOrNull() } &&
            eventSkips.all { it.eventId in eventIds && it.day.isDateOrNull() } &&
            habits.all { it.name.isNotBlank() && it.minimum > 0 && (it.ideal == null || it.ideal >= it.minimum) } &&
            habitSchedules.all { schedule ->
                schedule.habitId in habitIds && schedule.fromDay.isDateOrNull() && schedule.timesPerWeek in 0..7 &&
                    schedule.weekdays.all { name -> DayOfWeek.entries.any { it.name == name } }
            } &&
            habitEntries.all { it.habitId in habitIds && it.day.isDateOrNull() && it.amount >= 0 }
    }

    /** A repeating item needs a readable rule, and a repeating task also needs its day. */
    private fun String?.isRuleOrNull(): Boolean = this == null || Recurrence.parse(this) != null

    private fun EventEntity.isValid(): Boolean = title.isNotBlank() && zone.isZone() && recurrence.isRuleOrNull() && if (allDay) {
        startDate != null && endDate != null && startDate.isDateOrNull() && endDate.isDateOrNull() &&
            LocalDate.parse(startDate) <= LocalDate.parse(endDate)
    } else {
        startAt != null && endAt != null && endAt > startAt
    }

    private fun ReminderEntity.isValid(): Boolean =
        (minutesBefore == null) != (minuteOfDay == null) &&
            (minutesBefore == null || minutesBefore >= 0) &&
            (minuteOfDay == null || minuteOfDay in 0..1439)

    private fun String.isZone(): Boolean = runCatching { ZoneId.of(this) }.isSuccess

    private fun String?.isDateOrNull(): Boolean =
        this == null || runCatching { LocalDate.parse(this) }.isSuccess
}
