package com.oushnikbhaduri.jivanos.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.buildAgenda
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class CalendarState(
    val now: LocalDateTime,
    val items: List<AgendaItem> = emptyList(),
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
        calendar.observeEvents(),
        calendar.observeBlocks(),
        tasks.observeTasks(),
        clock,
    ) { events, blocks, taskList, now ->
        CalendarState(now, buildAgenda(events, blocks, taskList, ZoneId.systemDefault()), loaded = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState(LocalDateTime.now()))
}
