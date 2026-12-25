package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

/** The only place that reads and replaces every module's tables, because a backup is complete. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt, id")
    suspend fun tasks(): List<TaskEntity>

    @Query("SELECT * FROM subtasks ORDER BY taskId, sortOrder, id")
    suspend fun subtasks(): List<SubtaskEntity>

    @Query("SELECT * FROM task_date_changes ORDER BY createdAt, id")
    suspend fun dateChanges(): List<TaskDateChangeEntity>

    @Query("SELECT * FROM events ORDER BY createdAt, id")
    suspend fun events(): List<EventEntity>

    @Query("SELECT * FROM time_blocks ORDER BY createdAt, id")
    suspend fun blocks(): List<TimeBlockEntity>

    @Query("SELECT * FROM reminders ORDER BY createdAt, id")
    suspend fun reminders(): List<ReminderEntity>

    @Query("SELECT * FROM task_occurrences ORDER BY createdAt, id")
    suspend fun occurrences(): List<TaskOccurrenceEntity>

    @Query("SELECT * FROM event_skips ORDER BY createdAt, id")
    suspend fun skips(): List<EventSkipEntity>

    @Query("SELECT * FROM routines ORDER BY createdAt, id")
    suspend fun routines(): List<RoutineEntity>

    @Query("SELECT * FROM habits ORDER BY createdAt, id")
    suspend fun habits(): List<HabitEntity>

    @Query("SELECT * FROM habit_schedules ORDER BY createdAt, id")
    suspend fun habitSchedules(): List<HabitScheduleEntity>

    @Query("SELECT * FROM habit_entries ORDER BY createdAt, id")
    suspend fun habitEntries(): List<HabitEntryEntity>

    @Query("SELECT * FROM projects ORDER BY createdAt, id")
    suspend fun projects(): List<ProjectEntity>

    @Query("SELECT * FROM focus_sessions ORDER BY createdAt, id")
    suspend fun focusSessions(): List<FocusSessionEntity>

    @Query("SELECT * FROM focus_events ORDER BY createdAt, id")
    suspend fun focusEvents(): List<FocusEventEntity>

    @Query("SELECT * FROM daily_usage ORDER BY createdAt, id")
    suspend fun usage(): List<DailyUsageEntity>

    @Query("SELECT * FROM app_limits ORDER BY createdAt, id")
    suspend fun limits(): List<AppLimitEntity>

    @Query("SELECT * FROM goals ORDER BY createdAt, id")
    suspend fun goals(): List<GoalEntity>

    @Query("SELECT * FROM milestones ORDER BY createdAt, id")
    suspend fun milestones(): List<MilestoneEntity>

    @Query("SELECT * FROM goal_links ORDER BY createdAt, id")
    suspend fun goalLinks(): List<GoalLinkEntity>

    @Query("SELECT * FROM daily_reflections ORDER BY createdAt, id")
    suspend fun reflections(): List<ReflectionEntity>

    @Query("SELECT * FROM journal_entries ORDER BY createdAt, id")
    suspend fun journal(): List<JournalEntryEntity>

    @Query("SELECT * FROM working_hours ORDER BY createdAt, id")
    suspend fun workingHours(): List<WorkingHoursEntity>

    @Query("SELECT * FROM plan_templates ORDER BY createdAt, id")
    suspend fun planTemplates(): List<PlanTemplateEntity>

    @Query("SELECT * FROM plan_template_items ORDER BY createdAt, id")
    suspend fun planTemplateItems(): List<PlanTemplateItemEntity>

    @Query("SELECT * FROM task_links ORDER BY createdAt, id")
    suspend fun taskLinks(): List<TaskLinkEntity>

    @Query("SELECT * FROM app_blocks ORDER BY createdAt, id")
    suspend fun appBlocks(): List<AppBlockEntity>

    @Query("SELECT * FROM block_overrides ORDER BY createdAt, id")
    suspend fun blockOverrides(): List<BlockOverrideEntity>

    @Query("SELECT * FROM profile ORDER BY createdAt, id")
    suspend fun profile(): List<ProfileEntity>

    @Query("SELECT * FROM nights ORDER BY createdAt, id")
    suspend fun nights(): List<NightEntity>

    @Upsert suspend fun putTasks(rows: List<TaskEntity>)
    @Upsert suspend fun putSubtasks(rows: List<SubtaskEntity>)
    @Upsert suspend fun putDateChanges(rows: List<TaskDateChangeEntity>)
    @Upsert suspend fun putEvents(rows: List<EventEntity>)
    @Upsert suspend fun putBlocks(rows: List<TimeBlockEntity>)
    @Upsert suspend fun putReminders(rows: List<ReminderEntity>)

    @Upsert suspend fun putOccurrences(rows: List<TaskOccurrenceEntity>)
    @Upsert suspend fun putSkips(rows: List<EventSkipEntity>)
    @Upsert suspend fun putRoutines(rows: List<RoutineEntity>)
    @Upsert suspend fun putHabits(rows: List<HabitEntity>)
    @Upsert suspend fun putHabitSchedules(rows: List<HabitScheduleEntity>)
    @Upsert suspend fun putHabitEntries(rows: List<HabitEntryEntity>)

    @Query("DELETE FROM task_occurrences") suspend fun clearOccurrences()
    @Query("DELETE FROM event_skips") suspend fun clearSkips()
    @Query("DELETE FROM routines") suspend fun clearRoutines()
    @Query("DELETE FROM habits") suspend fun clearHabits()
    @Query("DELETE FROM habit_schedules") suspend fun clearHabitSchedules()
    @Query("DELETE FROM habit_entries") suspend fun clearHabitEntries()
    @Upsert suspend fun putProjects(rows: List<ProjectEntity>)
    @Upsert suspend fun putFocusSessions(rows: List<FocusSessionEntity>)
    @Upsert suspend fun putFocusEvents(rows: List<FocusEventEntity>)

    @Query("DELETE FROM projects") suspend fun clearProjects()
    @Query("DELETE FROM focus_sessions") suspend fun clearFocusSessions()
    @Query("DELETE FROM focus_events") suspend fun clearFocusEvents()
    @Upsert suspend fun putUsage(rows: List<DailyUsageEntity>)
    @Upsert suspend fun putLimits(rows: List<AppLimitEntity>)

    @Query("DELETE FROM daily_usage") suspend fun clearUsage()
    @Query("DELETE FROM app_limits") suspend fun clearLimits()
    @Upsert suspend fun putGoals(rows: List<GoalEntity>)
    @Upsert suspend fun putMilestones(rows: List<MilestoneEntity>)
    @Upsert suspend fun putGoalLinks(rows: List<GoalLinkEntity>)

    @Query("DELETE FROM goals") suspend fun clearGoals()
    @Query("DELETE FROM milestones") suspend fun clearMilestones()
    @Query("DELETE FROM goal_links") suspend fun clearGoalLinks()
    @Upsert suspend fun putReflections(rows: List<ReflectionEntity>)
    @Upsert suspend fun putJournal(rows: List<JournalEntryEntity>)

    @Query("DELETE FROM daily_reflections") suspend fun clearReflections()
    @Query("DELETE FROM journal_entries") suspend fun clearJournal()
    @Upsert suspend fun putWorkingHours(rows: List<WorkingHoursEntity>)
    @Upsert suspend fun putPlanTemplates(rows: List<PlanTemplateEntity>)
    @Upsert suspend fun putPlanTemplateItems(rows: List<PlanTemplateItemEntity>)
    @Upsert suspend fun putTaskLinks(rows: List<TaskLinkEntity>)

    @Query("DELETE FROM working_hours") suspend fun clearWorkingHours()
    @Query("DELETE FROM plan_templates") suspend fun clearPlanTemplates()
    @Query("DELETE FROM plan_template_items") suspend fun clearPlanTemplateItems()
    @Query("DELETE FROM task_links") suspend fun clearTaskLinks()
    @Upsert suspend fun putAppBlocks(rows: List<AppBlockEntity>)
    @Upsert suspend fun putBlockOverrides(rows: List<BlockOverrideEntity>)

    @Query("DELETE FROM app_blocks") suspend fun clearAppBlocks()
    @Query("DELETE FROM block_overrides") suspend fun clearBlockOverrides()
    @Upsert suspend fun putProfile(rows: List<ProfileEntity>)

    @Query("DELETE FROM profile") suspend fun clearProfile()
    @Upsert suspend fun putNights(rows: List<NightEntity>)

    @Query("DELETE FROM nights") suspend fun clearNights()
    @Query("DELETE FROM tasks") suspend fun clearTasks()
    @Query("DELETE FROM task_date_changes") suspend fun clearDateChanges()
    @Query("DELETE FROM events") suspend fun clearEvents()
    @Query("DELETE FROM time_blocks") suspend fun clearBlocks()
    @Query("DELETE FROM reminders") suspend fun clearReminders()

    @Transaction
    suspend fun snapshot(exportedAt: Long) = Backup(
        exportedAt = exportedAt,
        tasks = tasks(),
        subtasks = subtasks(),
        taskDateChanges = dateChanges(),
        events = events(),
        timeBlocks = blocks(),
        reminders = reminders(),
        taskOccurrences = occurrences(),
        eventSkips = skips(),
        routines = routines(),
        habits = habits(),
        habitSchedules = habitSchedules(),
        habitEntries = habitEntries(),
        projects = projects(),
        focusSessions = focusSessions(),
        focusEvents = focusEvents(),
        dailyUsage = usage(),
        appLimits = limits(),
        goals = goals(),
        milestones = milestones(),
        goalLinks = goalLinks(),
        reflections = reflections(),
        journalEntries = journal(),
        workingHours = workingHours(),
        planTemplates = planTemplates(),
        planTemplateItems = planTemplateItems(),
        taskLinks = taskLinks(),
        appBlocks = appBlocks(),
        blockOverrides = blockOverrides(),
        profile = profile(),
        nights = nights(),
    )

    /** Runs in one transaction: if any row fails, the existing data stays as it was. */
    @Transaction
    suspend fun replaceAll(backup: Backup) {
        clearTasks() // Subtasks go with their tasks.
        clearDateChanges()
        clearEvents()
        clearBlocks()
        clearReminders()
        clearOccurrences()
        clearSkips()
        clearRoutines()
        clearHabits()
        clearHabitSchedules()
        clearHabitEntries()
        clearProjects()
        clearFocusSessions()
        clearFocusEvents()
        clearUsage()
        clearLimits()
        clearGoals()
        clearMilestones()
        clearGoalLinks()
        clearReflections()
        clearJournal()
        clearWorkingHours()
        clearPlanTemplates()
        clearPlanTemplateItems()
        clearTaskLinks()
        clearAppBlocks()
        clearBlockOverrides()
        clearProfile()
        clearNights()
        putTasks(backup.tasks)
        putNights(backup.nights)
        putProfile(backup.profile)
        putAppBlocks(backup.appBlocks)
        putBlockOverrides(backup.blockOverrides)
        putWorkingHours(backup.workingHours)
        putPlanTemplates(backup.planTemplates)
        putPlanTemplateItems(backup.planTemplateItems)
        putTaskLinks(backup.taskLinks)
        putReflections(backup.reflections)
        putJournal(backup.journalEntries)
        putGoals(backup.goals)
        putMilestones(backup.milestones)
        putGoalLinks(backup.goalLinks)
        putUsage(backup.dailyUsage)
        putLimits(backup.appLimits)
        putProjects(backup.projects)
        putFocusSessions(backup.focusSessions)
        putFocusEvents(backup.focusEvents)
        putOccurrences(backup.taskOccurrences)
        putSkips(backup.eventSkips)
        putRoutines(backup.routines)
        putHabits(backup.habits)
        putHabitSchedules(backup.habitSchedules)
        putHabitEntries(backup.habitEntries)
        putSubtasks(backup.subtasks)
        putDateChanges(backup.taskDateChanges)
        putEvents(backup.events)
        putBlocks(backup.timeBlocks)
        putReminders(backup.reminders)
    }
}

class BackupRepository(
    private val dao: BackupDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** Screen time can be left out, because it says a lot about a person. */
    suspend fun createBackup(withUsage: Boolean = true): Backup =
        dao.snapshot(now()).let { if (withUsage) it else it.copy(dailyUsage = emptyList()) }

    suspend fun restore(backup: Backup) = dao.replaceAll(backup)
}
