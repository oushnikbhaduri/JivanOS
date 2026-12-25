package com.oushnikbhaduri.jivanos.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.Night
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Builds real databases of earlier versions from the committed schema files, then opens them. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createOldDatabase(version: Int, name: String, fill: (SQLiteDatabase) -> Unit) {
        val file = File("schemas/${JivanDatabase::class.java.name}/$version.json")
        val schema = Json.parseToJsonElement(file.readText()).jsonObject.getValue("database").jsonObject
        val path = context.getDatabasePath(name).apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(path, null).use { database ->
            schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { table ->
                val tableName = table.getValue("tableName").jsonPrimitive.content
                val indices = table["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
                (listOf(table) + indices).forEach {
                    database.execSQL(it.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", tableName))
                }
            }
            schema.getValue("setupQueries").jsonArray.forEach { database.execSQL(it.jsonPrimitive.content) }
            database.version = version
            fill(database)
        }
    }

    @Test
    fun `calendar from version 2 survives the upgrade`() = runBlocking {
        createOldDatabase(2, "two.db") {
            it.execSQL("INSERT INTO events VALUES ('e', 'Class', '', NULL, 0, NULL, NULL, 10, 20, 'UTC', 1, 2, NULL)")
            it.execSQL("INSERT INTO reminders VALUES ('r', 'EVENT', 'e', 5, NULL, 1, 2, NULL)")
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "two.db").build()
        val backup = BackupRepository(database.backupDao()).createBackup()
        assertEquals("Class" to null, backup.events.single().let { it.title to it.recurrence })
        assertEquals(5, backup.reminders.single().minutesBefore)
        database.close()
    }

    @Test
    fun `habits from version 3 survive the upgrade`() = runBlocking {
        createOldDatabase(3, "three.db") {
            it.execSQL("INSERT INTO habits VALUES ('h', 'Read', 'pages', 5, NULL, NULL, 0, NULL, 1, 2, NULL)")
            it.execSQL("INSERT INTO habit_entries VALUES ('n', 'h', '2026-12-24', 7, 0, 'Good', 1, 2, NULL)")
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "three.db").build()
        val habit = HabitRepository(database.habitDao()).find("h")!!
        assertEquals(listOf(7), habit.entries.values.map { it.amount })
        database.close()
    }

    @Test
    fun `focus time from version 4 survives the upgrade`() = runBlocking {
        createOldDatabase(4, "four.db") {
            it.execSQL(
                "INSERT INTO focus_sessions VALUES ('f', NULL, NULL, 25, 5, 0, 600000, NULL, 0, 0, 0, 1, 2, NULL)",
            )
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "four.db").build()
        assertEquals(600_000L, BackupRepository(database.backupDao()).createBackup().focusSessions.single().endedAt)
        database.close()
    }

    @Test
    fun `screen time from version 5 survives the upgrade`() = runBlocking {
        createOldDatabase(5, "five.db") {
            it.execSQL("INSERT INTO daily_usage VALUES ('u', '2026-12-24', 'chat', 5000, 1, 1, 2, NULL)")
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "five.db").build()
        assertEquals(5_000L, BackupRepository(database.backupDao()).createBackup().dailyUsage.single().millis)
        database.close()
    }

    @Test
    fun `goals from version 6 survive the upgrade`() = runBlocking {
        createOldDatabase(6, "six.db") {
            it.execSQL("INSERT INTO goals VALUES ('g', 'Pass', '', 'SHORT', NULL, 'ACTIVE', 1, 2, NULL)")
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "six.db").build()
        assertEquals("Pass", BackupRepository(database.backupDao()).createBackup().goals.single().title)
        database.close()
    }

    @Test
    fun `journal from version 7 survives the upgrade`() = runBlocking {
        createOldDatabase(7, "seven.db") {
            it.execSQL("INSERT INTO journal_entries VALUES ('j', '2026-12-24', 'A thought', '[]', 1, 2, NULL)")
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "seven.db").build()
        assertEquals("A thought", BackupRepository(database.backupDao()).createBackup().journalEntries.single().text)
        database.close()
    }

    @Test
    fun `task links from version 8 survive the upgrade`() = runBlocking {
        createOldDatabase(8, "eight.db") {
            it.execSQL("INSERT INTO task_links VALUES ('l', 'a', 'b', 1, 2, NULL)")
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "eight.db").build()
        assertEquals("b", BackupRepository(database.backupDao()).createBackup().taskLinks.single().dependsOnId)
        database.close()
    }

    @Test
    fun `tasks from version 9 survive the upgrade and are not begun`() = runBlocking {
        createOldDatabase(9, "nine.db") {
            it.execSQL(
                "INSERT INTO tasks VALUES ('t', 'Essay', 'Notes', 'HIGH', 'College', '[]', NULL, '2026-12-31', 45, " +
                    "NULL, NULL, 1, 2, NULL, NULL, NULL, NULL)",
            )
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "nine.db").build()
        val task = TaskRepository(database.taskDao()).find("t")!!
        assertEquals("Essay", task.title)
        assertEquals(false, task.isDoing)
        val profile = ProfileRepository(database.profileDao())
        profile.setName(" Asha ")
        profile.setName("Asha Roy")
        assertEquals("Asha Roy", BackupRepository(database.backupDao()).createBackup().profile.single().name)
        database.close()
    }

    @Test
    fun `a doing task from version 10 survives the upgrade and nights can be saved`() = runBlocking {
        createOldDatabase(10, "ten.db") {
            it.execSQL("INSERT INTO profile VALUES ('p', 'Asha', 1, 2, NULL)")
            it.execSQL(
                "INSERT INTO tasks VALUES ('t', 'Essay', '', 'HIGH', NULL, '[]', NULL, NULL, NULL, " +
                    "NULL, NULL, 1, 2, NULL, NULL, NULL, NULL, 7)",
            )
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "ten.db").build()
        assertEquals(7L, TaskRepository(database.taskDao()).find("t")!!.doingAt)
        var time = 1_000_000_000L
        val nights = NightRepository(database.nightDao()) { time }
        val night = nights.goToBed()!!
        assertNull(nights.goToBed())
        time += 8 * 3_600_000L
        assertNull(nights.save(night.copy(upAt = time)))
        assertNotNull(nights.save(Night("other", night.bedAt + 1, time - 1)))
        val backup = BackupRepository(database.backupDao()).createBackup()
        assertEquals(listOf(time), backup.nights.map { it.upAt })
        assertEquals(backup, BackupCodec.decode(BackupCodec.encode(backup)))
        val overlap = backup.nights + backup.nights.single().copy(id = "copy")
        assertThrows(BackupException::class.java) { BackupCodec.decode(BackupCodec.encode(backup.copy(nights = overlap))) }
        database.close()
    }

    @Test
    fun `tasks from version 1 survive the upgrade`() = runBlocking {
        createOldDatabase(1, "old.db") {
            it.execSQL(
                "INSERT INTO tasks VALUES ('t', 'Essay', 'Notes', 'HIGH', 'College', '[\"exam\"]', NULL, " +
                    "'2026-12-31', 45, NULL, NULL, 1, 2, NULL)",
            )
            it.execSQL("INSERT INTO subtasks VALUES ('s', 't', 'Step', 1, 0, 1, 2, NULL)")
        }
        val database = Room.databaseBuilder(context, JivanDatabase::class.java, "old.db").build()
        val task = TaskRepository(database.taskDao()).find("t")!!
        assertEquals("Essay", task.title)
        assertEquals(listOf("exam"), task.tags)
        assertEquals("2026-12-31", task.dueDate.toString())
        assertEquals(listOf(true), task.subtasks.map { it.isDone })
        val backup = BackupRepository(database.backupDao()).createBackup()
        assertEquals(listOf(1, 1, 0, 0), listOf(backup.tasks, backup.subtasks, backup.events, backup.reminders).map { it.size })
        database.close()
    }
}
