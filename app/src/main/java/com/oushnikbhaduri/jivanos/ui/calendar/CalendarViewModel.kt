package com.oushnikbhaduri.jivanos.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.Agenda
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class CalendarState(
    val now: LocalDateTime,
    val agenda: Agenda = Agenda(),
    val loaded: Boolean = false,
)

/** Everything with a date or time, for the calendar and Home. */
class CalendarViewModel(calendar: CalendarRepository, tasks: TaskRepository) : ViewModel() {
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
}
