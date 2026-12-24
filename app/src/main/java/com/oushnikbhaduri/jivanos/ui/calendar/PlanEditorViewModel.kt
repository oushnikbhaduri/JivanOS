package com.oushnikbhaduri.jivanos.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.CalendarEvent
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import com.oushnikbhaduri.jivanos.domain.TimeBlock
import com.oushnikbhaduri.jivanos.domain.buildAgenda
import com.oushnikbhaduri.jivanos.domain.overlapping
import com.oushnikbhaduri.jivanos.domain.toLocal
import com.oushnikbhaduri.jivanos.domain.toMillis
import com.oushnikbhaduri.jivanos.ui.Messenger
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
    data class Event(val id: String) : PlanTarget
    data class NewBlock(val taskId: String) : PlanTarget
    data class Block(val id: String) : PlanTarget
}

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
) {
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
) {
    val hasChanges: Boolean get() = draft != original
}

class PlanEditorViewModel(
    private val target: PlanTarget,
    private val calendar: CalendarRepository,
    private val tasks: TaskRepository,
    private val messenger: Messenger,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {
    private val mutableState = MutableStateFlow(PlanState())
    val state = mutableState.asStateFlow()

    private val zone = ZoneId.systemDefault()
    private var id = UUID.randomUUID().toString()
    private var taskId = ""
    private var savedZone = zone.id

    init {
        viewModelScope.launch { mutableState.value = load() ?: PlanState(missing = true) }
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
        }
        is PlanTarget.Event -> calendar.findEvent(target.id)?.let { event ->
            id = event.id
            savedZone = event.zone
            val times = calendar.reminderTimes(ReminderOwner.EVENT, id)
            val firstDay = event.startDate?.atTime(9, 0)
            PlanState(
                PlanDraft(
                    title = event.title,
                    allDay = event.allDay,
                    start = event.startAt?.toLocal(zone) ?: firstDay ?: return null,
                    end = event.endAt?.toLocal(zone) ?: event.endDate?.atTime(10, 0) ?: return null,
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
            )
        }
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

    fun edit(change: (PlanDraft) -> PlanDraft) = mutableState.update { it.copy(draft = it.draft?.let(change)) }

    fun dismissConflicts() = mutableState.update { it.copy(conflicts = emptyList()) }

    /** Saves at once if the time is free. Otherwise shows what is there and waits for [saveAnyway]. */
    fun save(saveAnyway: Boolean, onSaved: () -> Unit) {
        val current = mutableState.value
        val draft = current.draft ?: return
        if (draft.problem != null) return
        viewModelScope.launch {
            if (!saveAnyway && !draft.allDay) {
                val agenda = buildAgenda(
                    calendar.observeEvents().first(),
                    calendar.observeBlocks().first(),
                    tasks.observeTasks().first(),
                    zone,
                )
                val conflicts = agenda.overlapping(draft.start, draft.end, exceptId = id)
                if (conflicts.isNotEmpty()) {
                    mutableState.update { it.copy(conflicts = conflicts) }
                    return@launch
                }
            }
            store(draft, current.isBlock)
            messenger.show(if (current.isBlock) "Time planned" else "Event saved")
            onSaved()
        }
    }

    private suspend fun store(draft: PlanDraft, isBlock: Boolean) {
        val startAt = draft.start.toMillis(zone)
        val endAt = draft.end.toMillis(zone)
        if (isBlock) {
            calendar.saveBlock(TimeBlock(id, taskId, startAt, endAt, savedZone), draft.reminders)
        } else {
            val event = CalendarEvent(
                id = id,
                title = draft.title.trim(),
                allDay = draft.allDay,
                startDate = draft.start.toLocalDate().takeIf { draft.allDay },
                endDate = draft.end.toLocalDate().takeIf { draft.allDay },
                startAt = startAt.takeIf { !draft.allDay },
                endAt = endAt.takeIf { !draft.allDay },
                zone = savedZone,
                category = draft.category.trim().ifEmpty { null },
                notes = draft.notes.trim(),
            )
            calendar.saveEvent(event, draft.reminders)
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val isBlock = mutableState.value.isBlock
        viewModelScope.launch {
            setDeleted(isBlock, true)
            messenger.show(if (isBlock) "Planned time removed" else "Event deleted") { setDeleted(isBlock, false) }
            onDeleted()
        }
    }

    private suspend fun setDeleted(isBlock: Boolean, deleted: Boolean) =
        if (isBlock) calendar.setBlockDeleted(id, deleted) else calendar.setEventDeleted(id, deleted)
}
