package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.FocusEvent
import com.oushnikbhaduri.jivanos.domain.FocusEventType
import com.oushnikbhaduri.jivanos.domain.FocusSession
import com.oushnikbhaduri.jivanos.domain.isActive
import com.oushnikbhaduri.jivanos.domain.isPaused
import com.oushnikbhaduri.jivanos.domain.targetEnd
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "focus_sessions", indices = [Index("taskId")])
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val taskId: String?,
    val projectId: String?,
    val plannedMinutes: Int?,
    val breakMinutes: Int,
    val startedAt: Long,
    val endedAt: Long?,
    val breakUntil: Long?,
    val cancelled: Boolean,
    val needsReview: Boolean,
    val clockChanged: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "focus_events", indices = [Index("sessionId")])
data class FocusEventEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val type: FocusEventType,
    val at: Long,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions WHERE deletedAt IS NULL ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_events WHERE deletedAt IS NULL ORDER BY at")
    fun observeEvents(): Flow<List<FocusEventEntity>>

    @Upsert
    suspend fun upsertSession(session: FocusSessionEntity)

    @Upsert
    suspend fun upsertEvent(event: FocusEventEntity)
}

class FocusRepository(
    private val dao: FocusDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()

    /** Newest first. */
    fun observeSessions(): Flow<List<FocusSession>> =
        combine(dao.observeSessions(), dao.observeEvents()) { sessions, events ->
            val eventsOf = events.groupBy { it.sessionId }
            sessions.map { row ->
                FocusSession(
                    row.id, row.taskId, row.projectId, row.plannedMinutes, row.breakMinutes, row.startedAt,
                    row.endedAt, row.breakUntil, row.cancelled, row.needsReview, row.clockChanged,
                    eventsOf[row.id].orEmpty().map { FocusEvent(it.type, it.at, it.note) },
                )
            }
        }

    /** Starts a session unless one is already running. Starting also ends a break. */
    suspend fun start(plannedMinutes: Int?, breakMinutes: Int, taskId: String?, projectId: String?): Boolean =
        mutex.withLock {
            val sessions = observeSessions().first()
            if (sessions.any { it.isActive }) return false
            val time = now()
            sessions.firstOrNull { (it.breakUntil ?: 0) > time }?.let { store(it.copy(breakUntil = time)) }
            store(
                FocusSession(
                    UUID.randomUUID().toString(), taskId, projectId, plannedMinutes, breakMinutes, startedAt = time,
                ),
            )
            true
        }

    suspend fun pause() = addEvent(FocusEventType.PAUSE) { !it.isPaused }

    suspend fun resume() = addEvent(FocusEventType.RESUME) { it.isPaused }

    suspend fun interrupted(note: String) = addEvent(FocusEventType.INTERRUPTION, note.trim()) { true }

    suspend fun finish() = changeActive { it.endingAt(now(), withBreak = false) }

    suspend fun cancel() = changeActive { it.copy(cancelled = true, endedAt = now()) }

    suspend fun markClockChanged() = changeActive { it.copy(clockChanged = true) }

    suspend fun endBreak() = mutex.withLock {
        val time = now()
        observeSessions().first().filter { (it.breakUntil ?: 0) > time }.forEach { store(it.copy(breakUntil = time)) }
    }

    /** Answers the question about a session that ended while the phone was off. */
    suspend fun review(id: String, keep: Boolean) = mutex.withLock {
        observeSessions().first().find { it.id == id }
            ?.let { store(it.copy(needsReview = false, cancelled = !keep)) }
    }

    /**
     * Ends the running session if its time is up, at the exact planned moment. If this happens
     * much later, the phone was off or asleep, so the user will be asked. Returns the ended session.
     */
    suspend fun settle(): FocusSession? = mutex.withLock {
        val time = now()
        val active = observeSessions().first().firstOrNull { it.isActive } ?: return null
        val end = active.targetEnd()?.takeIf { it <= time } ?: return null
        val late = time - end > LATE_MILLIS
        active.endingAt(end, withBreak = !late).copy(needsReview = late).also { store(it) }
    }

    private fun FocusSession.endingAt(end: Long, withBreak: Boolean) = copy(
        endedAt = end,
        breakUntil = if (withBreak && breakMinutes > 0) end + breakMinutes * 60_000L else null,
    )

    private suspend fun changeActive(edit: (FocusSession) -> FocusSession) = mutex.withLock {
        observeSessions().first().firstOrNull { it.isActive }?.let { store(edit(it)) }
        Unit
    }

    private suspend fun addEvent(type: FocusEventType, note: String = "", allowed: (FocusSession) -> Boolean) =
        mutex.withLock {
            val time = now()
            val session = observeSessions().first().firstOrNull { it.isActive } ?: return@withLock
            if (!allowed(session)) return@withLock
            dao.upsertEvent(
                FocusEventEntity(UUID.randomUUID().toString(), session.id, type, time, note, time, time, null),
            )
        }

    private suspend fun store(session: FocusSession) {
        val time = now()
        dao.upsertSession(
            FocusSessionEntity(
                session.id, session.taskId, session.projectId, session.plannedMinutes, session.breakMinutes,
                session.startedAt, session.endedAt, session.breakUntil, session.cancelled, session.needsReview,
                session.clockChanged, createdAt = session.startedAt, updatedAt = time, deletedAt = null,
            ),
        )
    }

    private companion object {
        const val LATE_MILLIS = 10 * 60_000L
    }
}
