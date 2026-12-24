package com.oushnikbhaduri.jivanos.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BlockingTest {
    private val minute = 60_000L
    private val session = FocusSession("f", plannedMinutes = 25, breakMinutes = 5, startedAt = 0)

    @Test
    fun `focus blocks only while the session is really running`() {
        fun FocusSession.at(minutes: Long) = listOf(this).isFocusing(minutes * minute)
        assertEquals(true, session.at(10))
        assertEquals(false, session.at(25))
        assertEquals(false, session.copy(events = listOf(FocusEvent(FocusEventType.PAUSE, 5 * minute))).at(10))
        assertEquals(false, session.copy(endedAt = 8 * minute, breakUntil = 13 * minute).at(10))
        assertEquals(false, session.copy(cancelled = true).at(10))
        assertEquals(true, session.copy(plannedMinutes = null).at(500))
    }

    @Test
    fun `each rule applies on its own`() {
        val limit = AppLimit("chat", 60, 45)
        val focus = AppBlock("chat", duringFocus = true, afterLimit = false)
        val after = AppBlock("chat", duringFocus = false, afterLimit = true)
        assertEquals(BlockReason.FOCUS, focus.reasonNow(true, null) { error("Not needed") })
        assertEquals(null, focus.reasonNow(false, limit) { 90 * minute })
        assertEquals(BlockReason.LIMIT, after.reasonNow(false, limit) { 60 * minute })
        assertEquals(null, after.reasonNow(true, limit) { 59 * minute })
        assertEquals(null, after.reasonNow(true, null) { 90 * minute })
    }

    @Test
    fun `the open app follows the newest event`() {
        fun event(app: String, type: UsageEventType, at: Long) = UsageEvent(app, type, at)
        val opened = event("chat", UsageEventType.OPENED, 2)
        assertEquals("chat", listOf(opened, event("home", UsageEventType.LEFT, 1)).openApp("home"))
        assertEquals("chat", emptyList<UsageEvent>().openApp("chat"))
        assertEquals(null, listOf(opened, event("", UsageEventType.SCREEN_OFF, 3)).openApp(null))
        assertEquals("video", listOf(event("chat", UsageEventType.LEFT, 5)).openApp("video"))
    }
}
