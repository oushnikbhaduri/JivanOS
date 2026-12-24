package com.oushnikbhaduri.jivanos.ui.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.PlanningRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.Agenda
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.CalendarEvent
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import com.oushnikbhaduri.jivanos.domain.Slot
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TimeBlock
import com.oushnikbhaduri.jivanos.domain.formatMinutes
import com.oushnikbhaduri.jivanos.domain.freeSlots
import com.oushnikbhaduri.jivanos.domain.occurrencesAround
import com.oushnikbhaduri.jivanos.domain.overlapping
import com.oushnikbhaduri.jivanos.domain.toLocal
import com.oushnikbhaduri.jivanos.domain.toMillis
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.io.Serializable
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the form edits: an event, or time planned for a task. */
sealed interface PlanTarget {
    data class NewEvent(val day: LocalDate) : PlanTarget
    /** [day] is set when one day of a repeating event was opened. */
    data class Event(val id: String, val day: LocalDate? = null) : PlanTarget
    data class NewBlock(val taskId: String) : PlanTarget
    data class Block(val id: String) : PlanTarget
}

/** How far a change to a repeating event reaches. */
enum class SeriesScope { ONLY_THIS, THIS_AND_LATER }

enum class SeriesQuestion { SAVE, DELETE }

data class PlanDraft(
    val title: String = "",
    val allDay: Boolean = false,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val category: String = "",
    val notes: String = "",
    val minutesBefore: Set<Int> = emptySet(),
    /** For all-day events. */
    val reminderTime: LocalTime? = null,
    val recurrence: Recurrence? = null,
) : Serializable {
    val problem: String?
        get() = when {
            title.isBlank() -> "Give the event a title."
            allDay && end.toLocalDate() < start.toLocalDate() -> "The last day is before the first day."
            !allDay && end <= start -> "The end must be after the start."
            else -> null
        }

    /** Moving the start keeps the length, which is usually what is meant. */
    fun startingAt(newStart: LocalDateTime): PlanDraft =
        copy(start = newStart, end = newStart.plus(Duration.between(start, end)))

    val reminders: Set<ReminderTime>
        get() = if (allDay) {
            setOfNotNull(reminderTime?.let { ReminderTime(minuteOfDay = it.toSecondOfDay() / 60) })
        } else {
            minutesBefore.map { ReminderTime(minutesBefore = it) }.toSet()
        }
}

data class PlanState(
    val draft: PlanDraft? = null,
    val original: PlanDraft? = draft,
    val isBlock: Boolean = false,
    val isNew: Boolean = true,
    val missing: Boolean = false,
    /** Items at the same time, waiting for the user to decide. */
    val conflicts: List<AgendaItem> = emptyList(),
    /** Set while asking whether to change one day or the rest of the series too. */
    val question: SeriesQuestion? = null,
    /** Free times for a task. Nothing changes until one is tapped and saved. */
    val slots: List<Slot> = emptyList(),
    val slotNote: String? = null,
) {
    val hasChanges: Boolean get() = draft != original
}

class PlanEditorViewModel(
    private val target: PlanTarget,
    private val calendar: CalendarRepository,
    private val tasks: TaskRepository,
    private val planning: PlanningRepository,
    private val messenger: Messenger,
    /** Keeps the form when Android closes the app in the background. */
    private val saved: SavedStateHandle,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {
    private val mutableState = MutableStateFlow(PlanState())
    val state = mutableState.asStateFlow()

    private val zone = ZoneId.systemDefault()
    private var id = UUID.randomUUID().toString()
    private var taskId = ""
    private var savedZone = zone.id
    private var series: CalendarEvent? = null
    private var seriesDay: LocalDate? = null

    init {
        viewModelScope.launch { 
            val loaded = load() ?: PlanState(missing = true)
            mutableState.value = loaded.copy(draft = saved["draft"] ?: loaded.draft, original = loaded.draft)
        }
    }

    private suspend fun load(): PlanState? = when (target) {
        is PlanTarget.NewEvent -> {
            val start = suggestedStart(target.day)
            PlanState(PlanDraft(start = start, end = start.plusHours(1)))
        }
        is PlanTarget.NewBlock -> tasks.find(target.taskId)?.let { task ->
            taskId = task.id
            val day = listOfNotNull(task.startDate, now().toLocalDate()).max()
            val start = suggestedStart(day)
            val length = (task.estimateMinutes ?: 60).toLong()
            PlanState(PlanDraft(task.title, start = start, end = start.plusMinutes(length)), isBlock = true)
                .withSlots(task, length.toInt())
        }
        is PlanTarget.Event -> calendar.findEvent(target.id)?.let { event ->
            id = event.id
            savedZone = event.zone
            val times = calendar.reminderTimes(ReminderOwner.EVENT, id)
            if (event.recurrence != null) {
                series = event
                seriesDay = target.day ?: event.recurrence.start
            }
            val shown = event.occurrencesAround(seriesDay ?: now().toLocalDate(), emptySet(), zone)
                .find { seriesDay == null || it.day == seriesDay } ?: return null
            val start = shown.startAt.toLocal(zone)
            val end = shown.endAt.toLocal(zone)
            PlanState(
                PlanDraft(
                    title = event.title,
                    allDay = event.allDay,
                    start = if (event.allDay) start.withHour(9) else start,
                    end = if (event.allDay) end.minusDays(1).withHour(10) else end,
                    recurrence = event.recurrence,
                    category = event.category.orEmpty(),
                    notes = event.notes,
                    minutesBefore = times.mapNotNull { it.minutesBefore }.toSet(),
                    reminderTime = times.firstNotNullOfOrNull { it.minuteOfDay }
                        ?.let { LocalTime.ofSecondOfDay(it * 60L) },
                ),
                isNew = false,
            )
        }
        is PlanTarget.Block -> calendar.findBlock(target.id)?.let { block ->
            id = block.id
            taskId = block.taskId
            savedZone = block.zone
            val task = tasks.find(block.taskId) ?: return null
            val times = calendar.reminderTimes(ReminderOwner.BLOCK, id)
            PlanState(
                PlanDraft(
                    title = task.title,
                    start = block.startAt.toLocal(zone),
                    end = block.endAt.toLocal(zone),
                    minutesBefore = times.mapNotNull { it.minutesBefore }.toSet(),
                ),
                isBlock = true,
                isNew = false,
            ).withSlots(task, Duration.ofMillis(block.endAt - block.startAt).toMinutes().toInt())
        }
    }

    private suspend fun PlanState.withSlots(task: Task, minutes: Int): PlanState {
        val today = now().toLocalDate()
        val due = task.dueDate?.takeIf { it >= today }
        val from = task.startDate?.takeIf { it > today }?.atStartOfDay() ?: now()
        // Without a deadline ahead, two weeks is as far as a suggestion helps.
        val lastDay = due ?: from.toLocalDate().plusDays(13)
        val slots = currentAgenda().freeSlots(planning.observeWorkDays().first(), minutes, from, lastDay, exceptId = id)
        val length = formatMinutes(minutes)
        val note = when {
            slots.isEmpty() && due != null -> "No free $length in your working hours before the deadline."
            slots.isEmpty() -> "No free $length in your working hours in the next two weeks."
            task.dueDate != null && due == null -> "The deadline has passed. Free $length in your working hours:"
            else -> "Free $length in your working hours. Tap one to use it."
        }
        return copy(slots = slots, slotNote = note)
    }

    /** The next full hour today, or 9 o'clock on another day. */
    private fun suggestedStart(day: LocalDate): LocalDateTime {
        val current = now()
        return if (day == current.toLocalDate()) {
            current.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        } else {
            day.atTime(9, 0)
        }
    }

    fun edit(change: (PlanDraft) -> PlanDraft) {
        mutableState.update { it.copy(draft = it.draft?.let(change)) }
        saved["draft"] = mutableState.value.draft
    }

    fun dismissConflicts() = mutableState.update { it.copy(conflicts = emptyList()) }

    /** Saves at once if the time is free. Otherwise shows what is there and waits for [saveAnyway]. */
    fun save(saveAnyway: Boolean, onSaved: () -> Unit) {
        val draft = mutableState.value.draft ?: return
        if (draft.problem != null) return
        viewModelScope.launch {
            if (!saveAnyway && !draft.allDay) {
                val conflicts = currentAgenda().between(draft.start, draft.end)
                    .overlapping(draft.start, draft.end, exceptId = id)
                if (conflicts.isNotEmpty()) {
                    mutableState.update { it.copy(conflicts = conflicts) }
                    return@launch
                }
            }
            if (series == null) {
                store(draft, scope = null)
                onSaved()
            } else {
                mutableState.update { it.copy(conflicts = emptyList(), question = SeriesQuestion.SAVE) }
            }
        }
    }

    private suspend fun currentAgenda() = Agenda(
        calendar.observeEvents().first(),
        calendar.observeBlocks().first(),
        tasks.observeTasks().first(),
        calendar.observeSkips().first(),
        zone,
    )

    fun dismissQuestion() = mutableState.update { it.copy(question = null) }

    /** Continues a save or delete of a repeating event with the chosen reach. */
    fun answer(scope: SeriesScope, onFinished: () -> Unit) {
        val current = mutableState.value
        val draft = current.draft ?: return
        mutableState.update { it.copy(question = null) }
        viewModelScope.launch {
            when (current.question) {
                SeriesQuestion.SAVE -> store(draft, scope)
                SeriesQuestion.DELETE -> deleteFromSeries(scope)
                null -> return@launch
            }
            onFinished()
        }
    }

    private suspend fun store(draft: PlanDraft, scope: SeriesScope?) {
        val isBlock = mutableState.value.isBlock
        val startAt = draft.start.toMillis(zone)
        val endAt = draft.end.toMillis(zone)
        if (isBlock) {
            calendar.saveBlock(TimeBlock(id, taskId, startAt, endAt, savedZone), draft.reminders)
            messenger.show("Time planned")
            return
        }
        val firstDay =
            if (draft.allDay) draft.start.toLocalDate() else startAt.toLocal(ZoneId.of(savedZone)).toLocalDate()
        val rule = draft.recurrence?.copy(start = firstDay)?.withoutPassedDays()
        // The first day of the rule can be later, such as the next Monday.
        val shift = rule?.days()?.firstOrNull()?.let { it.toEpochDay() - firstDay.toEpochDay() } ?: 0L
        val event = CalendarEvent(
            id = id,
            title = draft.title.trim(),
            allDay = draft.allDay,
            startDate = draft.start.toLocalDate().plusDays(shift).takeIf { draft.allDay },
            endDate = draft.end.toLocalDate().plusDays(shift).takeIf { draft.allDay },
            startAt = draft.start.plusDays(shift).toMillis(zone).takeIf { !draft.allDay },
            endAt = draft.end.plusDays(shift).toMillis(zone).takeIf { !draft.allDay },
            zone = savedZone,
            category = draft.category.trim().ifEmpty { null },
            notes = draft.notes.trim(),
            recurrence = rule?.copy(start = firstDay.plusDays(shift)),
        )
        val old = series
        val day = seriesDay
        when {
            old == null || day == null || scope == null -> calendar.saveEvent(event, draft.reminders)
            scope == SeriesScope.ONLY_THIS -> calendar.saveOnlyThis(old.id, day, event, draft.reminders)
            else -> calendar.saveThisAndLater(old, day, event, draft.reminders)
        }
        messenger.show("Event saved")
    }

    /** When a counted series is split, the new part keeps only the times that remain. */
    private fun Recurrence.withoutPassedDays(): Recurrence {
        val old = series?.recurrence ?: return this
        val day = seriesDay ?: return this
        if (count == null || count != old.count) return this
        return copy(count = (count - old.days().takeWhile { it < day }.count()).coerceAtLeast(1))
    }

    fun delete(onDeleted: () -> Unit) {
        if (series != null) {
            mutableState.update { it.copy(question = SeriesQuestion.DELETE) }
            return
        }
        val isBlock = mutableState.value.isBlock
        viewModelScope.launch {
            setDeleted(isBlock, true)
            messenger.show(if (isBlock) "Planned time removed" else "Event deleted") { setDeleted(isBlock, false) }
            onDeleted()
        }
    }

    private suspend fun deleteFromSeries(scope: SeriesScope) {
        val old = series ?: return
        val day = seriesDay ?: return
        when {
            scope == SeriesScope.ONLY_THIS -> {
                calendar.setSkipped(old.id, day, true)
                messenger.show("This day was removed") { calendar.setSkipped(old.id, day, false) }
            }
            day == old.recurrence?.start -> {
                calendar.setEventDeleted(old.id, true)
                messenger.show("Repeating event deleted") { calendar.setEventDeleted(old.id, false) }
            }
            else -> {
                val reminders = calendar.reminderTimes(ReminderOwner.EVENT, old.id)
                calendar.endBefore(old, day)
                messenger.show("This and later days were removed") { calendar.saveEvent(old, reminders) }
            }
        }
    }

    private suspend fun setDeleted(isBlock: Boolean, deleted: Boolean) =
        if (isBlock) calendar.setBlockDeleted(id, deleted) else calendar.setEventDeleted(id, deleted)
}
