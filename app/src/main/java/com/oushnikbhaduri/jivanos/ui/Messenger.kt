package com.oushnikbhaduri.jivanos.ui

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class Message(val text: String, val undo: (suspend () -> Unit)? = null)

/** Carries short messages to the bar at the bottom, whichever screen is open. */
class Messenger {
    private val channel = Channel<Message>(Channel.BUFFERED)
    val messages = channel.receiveAsFlow()

    fun show(text: String, undo: (suspend () -> Unit)? = null) {
        channel.trySend(Message(text, undo))
    }
}
