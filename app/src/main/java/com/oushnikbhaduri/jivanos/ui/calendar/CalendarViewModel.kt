package com.oushnikbhaduri.jivanos.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.Agenda
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.Slot
import com.oushnikbhaduri.jivanos.domain.formatTime
import com.oushnikbhaduri.jivanos.domain.overlapping
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CalendarState(
    val now: LocalDateTime,
    val agenda: Agenda = Agenda(),
    val loaded: Boolean = false,
)

/** Everything with a date or time, for the calendar and Home. */
class CalendarViewModel(
    private val calendar: CalendarRepository,
    tasks: TaskRepository,
    private val messenger: Messenger,
) : ViewModel() {
    private val clock = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(30_000)
        }
    }

    val state = combine(
        combine(
            calendar.observeEvents(),
            calendar.observeBlocks(),
            tasks.observeTasks(),
            calendar.observeSkips(),
        ) { events, blocks, taskList, skips -> Agenda(events, blocks, taskList, skips, ZoneId.systemDefault()) },
        clock,
    ) { agenda, now -> CalendarState(now, agenda, loaded = true) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState(LocalDateTime.now()))

    /** Saves a drag at once, says what it now overlaps, and offers Undo. */
    fun moveBlock(item: AgendaItem, slot: Slot) {
        val conflicts = state.value.agenda.between(slot.start, slot.end).overlapping(slot.start, slot.end, item.id)
        viewModelScope.launch {
            val undo = calendar.moveBlock(item.id, slot, ZoneId.systemDefault()) ?: return@launch
            val times = "${formatTime(slot.start.toLocalTime())} to ${formatTime(slot.end.toLocalTime())}"
            val overlap = conflicts.firstOrNull()?.let { ". Overlaps ${it.title}" }.orEmpty()
            messenger.show("Planned for $times$overlap", undo)
        }
    }
}
