package com.oushnikbhaduri.jivanos.data

import com.oushnikbhaduri.jivanos.domain.CalendarEvent
import com.oushnikbhaduri.jivanos.domain.Placement
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.Reminder
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import com.oushnikbhaduri.jivanos.domain.Slot
import com.oushnikbhaduri.jivanos.domain.TimeBlock
import com.oushnikbhaduri.jivanos.domain.toMillis
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CalendarRepository(
    private val dao: CalendarDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observeEvents(): Flow<List<CalendarEvent>> = dao.observeEvents().map { rows -> rows.map { it.toEvent() } }

    fun observeBlocks(): Flow<List<TimeBlock>> = dao.observeBlocks().map { rows -> rows.map { it.toBlock() } }

    fun observeReminders(): Flow<List<Reminder>> = dao.observeReminders().map { rows -> rows.map { it.toReminder() } }

    suspend fun findEvent(id: String): CalendarEvent? = dao.findEvent(id)?.takeIf { it.deletedAt == null }?.toEvent()

    suspend fun findBlock(id: String): TimeBlock? = dao.findBlock(id)?.takeIf { it.deletedAt == null }?.toBlock()

    suspend fun reminderTimes(owner: ReminderOwner, ownerId: String): Set<ReminderTime> =
        dao.findReminders(owner, ownerId).map { ReminderTime(it.minutesBefore, it.minuteOfDay) }.toSet()

    suspend fun saveEvent(event: CalendarEvent, reminders: Set<ReminderTime>) {
        val time = now()
        val row = EventEntity(
            id = event.id,
            title = event.title,
            notes = event.notes,
            category = event.category,
            allDay = event.allDay,
            startDate = event.startDate?.toString(),
            endDate = event.endDate?.toString(),
            startAt = event.startAt,
            endAt = event.endAt,
            zone = event.zone,
            createdAt = dao.findEvent(event.id)?.createdAt ?: time,
            updatedAt = time,
            deletedAt = null,
            recurrence = event.recurrence?.encode(),
        )
        dao.saveEvent(row, reminderChanges(ReminderOwner.EVENT, event.id, reminders, time))
    }

    /** Adds all of a template's lines together, and returns the way to undo it. */
    suspend fun addPlacements(placements: List<Placement>, zone: ZoneId): suspend () -> Unit {
        val time = now()
        val rows = placements.map {
            EventEntity(
                UUID.randomUUID().toString(), it.item.title, "", it.item.category, false, null, null,
                it.slot.start.toMillis(zone), it.slot.end.toMillis(zone), zone.id, time, time, null,
            )
        }
        dao.upsertEvents(rows)
        return { dao.deleteEvents(rows.map { it.id }, now()) }
    }

    /** Moves planned time and returns the way to undo it. Its reminders move along. */
    suspend fun moveBlock(id: String, slot: Slot, zone: ZoneId): (suspend () -> Unit)? {
        val before = findBlock(id) ?: return null
        val reminders = reminderTimes(ReminderOwner.BLOCK, id)
        saveBlock(before.copy(startAt = slot.start.toMillis(zone), endAt = slot.end.toMillis(zone)), reminders)
        return { saveBlock(before, reminders) }
    }

    fun observeSkips(): Flow<Set<Pair<String, LocalDate>>> =
        dao.observeSkips().map { rows -> rows.map { it.eventId to LocalDate.parse(it.day) }.toSet() }

    /** Leaves one day out of a series, or puts it back. */
    suspend fun setSkipped(eventId: String, day: LocalDate, skipped: Boolean) {
        val time = now()
        // The same day always gets the same ID, so it can never be stored twice.
        val id = UUID.nameUUIDFromBytes("$eventId/$day".encodeToByteArray()).toString()
        dao.upsertSkip(EventSkipEntity(id, eventId, day.toString(), time, time, time.takeIf { !skipped }))
    }

    /** Changes one day: the series skips it, and [edited] is saved as an event of its own. */
    suspend fun saveOnlyThis(seriesId: String, day: LocalDate, edited: CalendarEvent, reminders: Set<ReminderTime>) {
        setSkipped(seriesId, day, true)
        saveEvent(edited.copy(id = UUID.randomUUID().toString(), recurrence = null), reminders)
    }

    /** Ends the old series before [day]. [edited] continues from there as a new series. */
    suspend fun saveThisAndLater(series: CalendarEvent, day: LocalDate, edited: CalendarEvent, reminders: Set<ReminderTime>) {
        if (series.recurrence == null || day == series.recurrence.start) {
            saveEvent(edited.copy(id = series.id), reminders)
        } else {
            endBefore(series, day)
            saveEvent(edited.copy(id = UUID.randomUUID().toString()), reminders)
        }
    }

    suspend fun endBefore(series: CalendarEvent, day: LocalDate) {
        val rule = series.recurrence ?: return
        val shorter = series.copy(recurrence = rule.copy(until = day.minusDays(1), count = null))
        saveEvent(shorter, reminderTimes(ReminderOwner.EVENT, series.id))
    }

    suspend fun saveReminders(owner: ReminderOwner, ownerId: String, times: Set<ReminderTime>) =
        dao.upsertReminders(reminderChanges(owner, ownerId, times, now()))

    suspend fun saveBlock(block: TimeBlock, reminders: Set<ReminderTime>) {
        val time = now()
        val row = TimeBlockEntity(
            id = block.id,
            taskId = block.taskId,
            startAt = block.startAt,
            endAt = block.endAt,
            zone = block.zone,
            createdAt = dao.findBlock(block.id)?.createdAt ?: time,
            updatedAt = time,
            deletedAt = null,
        )
        dao.saveBlock(row, reminderChanges(ReminderOwner.BLOCK, block.id, reminders, time))
    }

    suspend fun saveTaskReminder(taskId: String, minuteOfDay: Int?) {
        val times = setOfNotNull(minuteOfDay?.let { ReminderTime(minuteOfDay = it) })
        dao.upsertReminders(reminderChanges(ReminderOwner.TASK, taskId, times, now()))
    }

    suspend fun setEventDeleted(id: String, deleted: Boolean) =
        now().let { dao.setEventDeleted(id, it.takeIf { deleted }, it) }

    suspend fun setBlockDeleted(id: String, deleted: Boolean) =
        now().let { dao.setBlockDeleted(id, it.takeIf { deleted }, it) }

    /** Keeps the reminders still wanted, marks the others as deleted and adds new ones. */
    private suspend fun reminderChanges(
        owner: ReminderOwner,
        ownerId: String,
        wanted: Set<ReminderTime>,
        time: Long,
    ): List<ReminderEntity> {
        val stored = dao.findReminders(owner, ownerId).associateBy { ReminderTime(it.minutesBefore, it.minuteOfDay) }
        val removed = (stored - wanted).values.map { it.copy(updatedAt = time, deletedAt = time) }
        val added = (wanted - stored.keys).map {
            ReminderEntity(
                UUID.randomUUID().toString(), owner, ownerId, it.minutesBefore, it.minuteOfDay, time, time, null,
            )
        }
        return removed + added
    }
}

private fun EventEntity.toEvent() = CalendarEvent(
    id, title, allDay, startDate?.let(LocalDate::parse), endDate?.let(LocalDate::parse),
    startAt, endAt, zone, category, notes, updatedAt, recurrence?.let(Recurrence::parse),
)

private fun TimeBlockEntity.toBlock() = TimeBlock(id, taskId, startAt, endAt, zone, updatedAt)

private fun ReminderEntity.toReminder() =
    Reminder(id, owner, ownerId, ReminderTime(minutesBefore, minuteOfDay), updatedAt)
