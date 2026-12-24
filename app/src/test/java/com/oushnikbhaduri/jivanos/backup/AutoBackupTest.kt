package com.oushnikbhaduri.jivanos.backup

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.data.BackupFile
import com.oushnikbhaduri.jivanos.data.BackupRepository
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.reminders.Notifier
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

class MemoryVault(private var password: String? = null) : PasswordVault {
    override fun get() = password
    override fun set(password: String?) { this.password = password }
}

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class AutoBackupTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(app, JivanDatabase::class.java).build()
    private val hour = 3_600_000L
    private var time = 1_800_000_000_000L
    private val disk = sortedMapOf<String, ByteArray>("holiday.jpg" to ByteArray(1))
    private var full = false
    private var corrupt = false

    private val folder = object : BackupFolder {
        override fun files() = disk.keys.map { StoredFile(it, it) }
        override fun write(name: String, bytes: ByteArray): StoredFile {
            if (full) throw IOException("No space left")
            disk[name] = if (corrupt) bytes.copyOf(bytes.size / 2) else bytes
            return StoredFile(name, name)
        }
        override fun read(file: StoredFile) = disk.getValue(file.id)
        override fun delete(file: StoredFile) { disk.remove(file.id) }
    }
    private val vault = MemoryVault("correct horse")
    private val auto = AutoBackup(app, BackupRepository(database.backupDao()), vault, Notifier(app), { time }) { folder }
    private val copies get() = disk.keys.filter { it.startsWith("jivanos-auto-") }
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))

    @After
    fun close() = database.close()

    @Test
    fun `one backup a day is kept and old copies are replaced`() = runBlocking {
        TaskRepository(database.taskDao()).capture("Essay")
        auto.runIfDue()
        assertEquals(0, copies.size)
        auto.setFolder("folder")
        auto.runIfDue()
        time += hour
        auto.runIfDue()
        assertEquals(1, copies.size)
        repeat(9) {
            time += 24 * hour
            auto.runIfDue()
        }
        assertEquals(AutoBackup.COPIES_KEPT, copies.size)
        assertEquals(true, "holiday.jpg" in disk)
        assertEquals("Essay", BackupFile.open(disk.getValue(copies.last()), "correct horse").tasks.single().title)
    }

    @Test
    fun `a failure is told once and never removes good copies`() = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        auto.setFolder("folder")
        repeat(AutoBackup.COPIES_KEPT) {
            auto.run()
            time += 24 * hour
        }
        val good = copies
        full = true
        assertEquals(false, auto.run())
        assertEquals(good to true, copies to auto.state.value.failed)
        full = false
        corrupt = true
        time += 7 * hour
        auto.runIfDue()
        assertEquals(true, copies.containsAll(good))
        assertEquals(1, notifications.size())

        corrupt = false
        time += 7 * hour
        auto.runIfDue()
        assertEquals(false, auto.state.value.failed)
    }

    @Test
    fun `without a password nothing is written`() = runBlocking {
        auto.setFolder("folder")
        vault.set(null)
        assertEquals(false, auto.run())
        assertEquals(0, copies.size)
    }
}
