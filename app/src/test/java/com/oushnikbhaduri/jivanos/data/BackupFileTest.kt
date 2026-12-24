package com.oushnikbhaduri.jivanos.data

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFileTest {
    private val backup = Backup(
        exportedAt = 3, tasks = emptyList(), subtasks = emptyList(),
        journalEntries = listOf(JournalEntryEntity("j", "2026-12-24", "A private thought", emptyList(), 1, 1, null)),
    )
    private val sealed = BackupFile.seal(backup, "correct horse")

    @Test
    fun `only the password opens it and nothing private is readable`() {
        assertEquals(backup, BackupFile.open(sealed, "correct horse"))
        assertFalse("private thought" in sealed.decodeToString())
        assertThrows(PasswordNeeded::class.java) { BackupFile.open(sealed, null) }
        val error = assertThrows(BackupException::class.java) { BackupFile.open(sealed, "wrong") }
        assertTrue(error.message!!.contains("password is wrong"))
    }

    @Test
    fun `the same data never gives the same file`() {
        assertFalse(sealed.contentEquals(BackupFile.seal(backup, "correct horse")))
    }

    @Test
    fun `changed files are refused`() {
        val text = sealed.decodeToString()
        val data = Regex("\"data\":\"([^\"]+)\"").find(text)!!.groupValues[1]
        val bytes = Base64.getDecoder().decode(data).also { it[10] = (it[10] + 1).toByte() }
        val changes = listOf(
            text.replace(data, Base64.getEncoder().encodeToString(bytes)),
            text.replace(data, data.dropLast(8)),
            text.replace(data, "?"),
            text.replace("600000", "500000"),
            text.replace("600000", "2000000000"),
            text.replace("\"version\":1", "\"version\":2"),
        )
        changes.forEach { change ->
            assertThrows(change.take(90), BackupException::class.java) {
                BackupFile.open(change.encodeToByteArray(), "correct horse")
            }
        }
    }

    @Test
    fun `readable files from earlier versions still open`() {
        assertEquals(backup, BackupFile.open(BackupCodec.encode(backup).encodeToByteArray(), null))
        assertThrows(BackupException::class.java) { BackupFile.open("not a backup".encodeToByteArray(), null) }
    }

    @Test
    fun `passwords match however accents were typed`() {
        assertEquals(backup, BackupFile.open(BackupFile.seal(backup, "caf\u00e9 1234"), "cafe\u0301 1234"))
    }
}
