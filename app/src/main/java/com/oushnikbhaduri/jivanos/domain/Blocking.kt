package com.oushnikbhaduri.jivanos.domain

enum class BlockReason { FOCUS, LIMIT }

/** When one chosen app is blocked. */
data class AppBlock(val app: String, val duringFocus: Boolean, val afterLimit: Boolean)

/** The user opened a blocked app anyway. Kept as a plain fact, never as a failure. */
data class BlockOverride(val app: String, val reason: BlockReason, val at: Long)

/** True while a session is really running, so never in a pause, a break or after its planned end. */
fun List<FocusSession>.isFocusing(now: Long): Boolean =
    any { it.isActive && !it.isPaused && it.startedAt <= now && (it.targetEnd() ?: Long.MAX_VALUE) > now }

/** Why the rule applies now, or null. [usedToday] is asked for only when a limit matters. */
fun AppBlock.reasonNow(focusing: Boolean, limit: AppLimit?, usedToday: () -> Long): BlockReason? = when {
    duringFocus && focusing -> BlockReason.FOCUS
    afterLimit && limit?.pointReached(usedToday()) == LimitPoint.LIMIT -> BlockReason.LIMIT
    else -> null
}

/** The app on screen after these events. [before] is what was open earlier. */
fun List<UsageEvent>.openApp(before: String?): String? = sortedBy { it.at }.fold(before) { open, event ->
    when (event.type) {
        UsageEventType.OPENED -> event.app
        UsageEventType.LEFT -> open.takeIf { it != event.app }
        UsageEventType.SCREEN_OFF -> null
    }
}
