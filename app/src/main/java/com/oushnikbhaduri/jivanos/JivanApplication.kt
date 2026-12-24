package com.oushnikbhaduri.jivanos

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.ui.Messenger

class JivanApplication : Application() {
    val container by lazy { AppContainer(this) }
}

/** Builds the few objects shared by the whole app. */
class AppContainer(context: Context) {
    // No destructive fallback: a missing migration must fail a test, never erase data.
    private val database = Room.databaseBuilder(context, JivanDatabase::class.java, "jivanos.db").build()

    val tasks = TaskRepository(database.taskDao())
    val messenger = Messenger()
}
