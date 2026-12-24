package com.oushnikbhaduri.jivanos.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.FocusRepository
import com.oushnikbhaduri.jivanos.domain.FocusSession
import com.oushnikbhaduri.jivanos.domain.isActive
import com.oushnikbhaduri.jivanos.domain.isOnBreak
import com.oushnikbhaduri.jivanos.ui.Messenger
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusScreenState(val now: Long, val sessions: List<FocusSession> = emptyList()) {
    val active: FocusSession? get() = sessions.firstOrNull { it.isActive }
    val onBreak: FocusSession? get() = sessions.firstOrNull { it.isOnBreak(now) }.takeIf { active == null }
    val toReview: FocusSession? get() = sessions.firstOrNull { it.needsReview }
}

class FocusViewModel(private val repository: FocusRepository, private val messenger: Messenger) : ViewModel() {
    /** Ticks each second only while a session or break is on screen. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state = repository.observeSessions().flatMapLatest { sessions ->
        flow {
            while (true) {
                val state = FocusScreenState(System.currentTimeMillis(), sessions)
                emit(state)
                val counting = state.active != null || state.onBreak != null
                delay(if (counting) 1_000 - state.now % 1_000 else 60_000)
                if (state.active != null) repository.settle()
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusScreenState(System.currentTimeMillis()))

    fun start(minutes: Int?, breakMinutes: Int, taskId: String?, projectId: String?) = act {
        if (!repository.start(minutes, breakMinutes, taskId, projectId)) messenger.show("A session is already running")
    }

    fun pause() = act { repository.pause() }
    fun resume() = act { repository.resume() }
    fun endBreak() = act { repository.endBreak() }
    fun review(id: String, keep: Boolean) = act { repository.review(id, keep) }

    fun interrupted(note: String) = act {
        repository.interrupted(note)
        messenger.show("Interruption noted")
    }

    fun finish() = act {
        repository.finish()
        messenger.show("Session saved")
    }

    fun cancel() = act {
        repository.cancel()
        messenger.show("Session cancelled. Its time is not counted.")
    }

    private fun act(action: suspend () -> Unit) {
        viewModelScope.launch { action() }
    }
}
