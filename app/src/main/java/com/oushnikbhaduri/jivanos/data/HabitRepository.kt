package com.oushnikbhaduri.jivanos.data

import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.HabitEntry
import com.oushnikbhaduri.jivanos.domain.HabitSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class HabitRepository(
    private val dao: HabitDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** All habits in display order: routines first, then habits without one. */
    fun observeHabits(): Flow<List<Habit>> = combine(
        dao.observeRoutines(),
        dao.observeHabits(),
        dao.observeSchedules(),
        dao.observeEntries(),
    ) { routines, habits, schedules, entries ->
        val routineOrder = routines.withIndex().associate { (index, routine) -> routine.id to index }
        val routineNames = routines.associate { it.id to it.name }
        val schedulesOf = schedules.groupBy { it.habitId }
        val entriesOf = entries.groupBy { it.habitId }
        habits.sortedBy { routineOrder[it.routineId] ?: Int.MAX_VALUE }.map { row ->
            Habit(
                id = row.id,
                name = row.name,
                unit = row.unit,
                minimum = row.minimum,
                ideal = row.ideal,
                routine = routineNames[row.routineId],
                sortOrder = row.sortOrder,
                archivedAt = row.archivedAt,
                schedules = schedulesOf[row.id].orEmpty().map { it.toSchedule() },
                entries = entriesOf[row.id].orEmpty().map { it.toEntry() }.associateBy { it.day },
                updatedAt = row.updatedAt,
            )
        }
    }

    suspend fun find(id: String): Habit? = observeHabits().first().find { it.id == id }

    /** Saves a habit. A changed schedule starts on [today], so earlier days keep their rule. */
    suspend fun save(habit: Habit, schedule: HabitSchedule, today: LocalDate) {
        val time = now()
        val stored = dao.find(habit.id)
        val routineName = habit.routine?.trim()?.ifEmpty { null }
        val routines = dao.observeRoutines().first()
        val known = routines.find { it.name.equals(routineName, ignoreCase = true) }
        val newRoutine = routineName?.takeIf { known == null }?.let {
            RoutineEntity(UUID.randomUUID().toString(), it, routines.size, time, time, null)
        }
        val row = HabitEntity(
            id = habit.id,
            name = habit.name.trim(),
            unit = habit.unit.trim(),
            minimum = habit.minimum,
            ideal = habit.ideal,
            routineId = (known ?: newRoutine)?.id?.takeIf { routineName != null },
            sortOrder = stored?.sortOrder ?: ((dao.observeHabits().first().maxOfOrNull { it.sortOrder } ?: -1) + 1),
            archivedAt = stored?.archivedAt,
            createdAt = stored?.createdAt ?: time,
            updatedAt = time,
            deletedAt = null,
        )
        val current = habit.schedules.maxByOrNull { it.from }
        val changed = current == null || current.copy(from = today) != schedule.copy(from = today)
        val scheduleRow = HabitScheduleEntity(
            id = stableId("${habit.id}/schedule/$today"),
            habitId = habit.id,
            fromDay = today.toString(),
            kind = schedule.kind,
            weekdays = schedule.weekdays.sorted().map { it.name },
            timesPerWeek = schedule.timesPerWeek,
            createdAt = time,
            updatedAt = time,
            deletedAt = null,
        )
        dao.save(newRoutine, row, scheduleRow.takeIf { changed })
    }

    /** Records a day, replacing what was there. Null clears the day. */
    suspend fun record(habitId: String, day: LocalDate, entry: HabitEntry?) {
        val time = now()
        val row = HabitEntryEntity(
            id = stableId("$habitId/$day"),
            habitId = habitId,
            day = day.toString(),
            amount = entry?.amount ?: 0,
            skipped = entry?.skipped ?: false,
            note = entry?.note.orEmpty(),
            createdAt = time,
            updatedAt = time,
            deletedAt = time.takeIf { entry == null },
        )
        dao.upsertEntries(listOf(row))
    }

    suspend fun setArchived(id: String, archived: Boolean) =
        change(id) { row, time -> row.copy(archivedAt = time.takeIf { archived }) }

    suspend fun setDeleted(id: String, deleted: Boolean) =
        change(id) { row, time -> row.copy(deletedAt = time.takeIf { deleted }) }

    /** Swaps a habit with the one shown before it in the same routine. */
    suspend fun moveUp(id: String) {
        val habits = dao.observeHabits().first()
        val habit = habits.find { it.id == id } ?: return
        val above = habits.filter { it.routineId == habit.routineId && it.sortOrder < habit.sortOrder }
            .maxByOrNull { it.sortOrder } ?: return
        val time = now()
        dao.upsertHabits(
            listOf(
                habit.copy(sortOrder = above.sortOrder, updatedAt = time),
                above.copy(sortOrder = habit.sortOrder, updatedAt = time),
            ),
        )
    }

    private suspend fun change(id: String, edit: (HabitEntity, Long) -> HabitEntity) {
        val time = now()
        dao.find(id)?.let { dao.upsertHabits(listOf(edit(it, time).copy(updatedAt = time))) }
    }

    private fun stableId(text: String) = UUID.nameUUIDFromBytes(text.encodeToByteArray()).toString()
}

private fun HabitScheduleEntity.toSchedule() =
    HabitSchedule(LocalDate.parse(fromDay), kind, weekdays.map(DayOfWeek::valueOf).toSet(), timesPerWeek)

private fun HabitEntryEntity.toEntry() = HabitEntry(LocalDate.parse(day), amount, skipped, note)
