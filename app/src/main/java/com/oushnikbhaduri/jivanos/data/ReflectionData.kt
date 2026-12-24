package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.JournalEntry
import com.oushnikbhaduri.jivanos.domain.Reflection
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "daily_reflections", indices = [Index("day", unique = true)])
data class ReflectionEntity(
    @PrimaryKey val id: String,
    val day: String,
    val intention: String,
    val wentWell: String,
    val wasHard: String,
    val comesNext: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val day: String,
    val text: String,
    val tags: List<String>,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface ReflectionDao {
    @Query("SELECT * FROM daily_reflections WHERE deletedAt IS NULL")
    fun observeReflections(): Flow<List<ReflectionEntity>>

    @Query("SELECT * FROM journal_entries WHERE deletedAt IS NULL ORDER BY day DESC, createdAt DESC")
    fun observeEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE id = :id")
    suspend fun findEntry(id: String): JournalEntryEntity?

    @Upsert
    suspend fun upsertReflection(row: ReflectionEntity)

    @Upsert
    suspend fun upsertEntry(row: JournalEntryEntity)
}

class ReflectionRepository(private val dao: ReflectionDao, private val now: () -> Long = System::currentTimeMillis) {
    fun observeReflections(): Flow<List<Reflection>> = dao.observeReflections().map { rows ->
        rows.map { Reflection(LocalDate.parse(it.day), it.intention, it.wentWell, it.wasHard, it.comesNext) }
    }

    fun observeEntries(): Flow<List<JournalEntry>> = dao.observeEntries().map { rows ->
        rows.map { JournalEntry(it.id, LocalDate.parse(it.day), it.text, it.tags) }
    }

    suspend fun save(reflection: Reflection) {
        val time = now()
        val day = reflection.day.toString()
        val stored = dao.observeReflections().first().find { it.day == day }
        dao.upsertReflection(
            ReflectionEntity(
                stored?.id ?: UUID.nameUUIDFromBytes("reflection/$day".encodeToByteArray()).toString(), day,
                reflection.intention, reflection.wentWell, reflection.wasHard, reflection.comesNext,
                stored?.createdAt ?: time, time, null,
            ),
        )
    }

    /** An entry that was never given any text is not stored. */
    suspend fun save(entry: JournalEntry) {
        val stored = dao.findEntry(entry.id)
        if (stored == null && entry.text.isBlank()) return
        val time = now()
        dao.upsertEntry(
            JournalEntryEntity(
                entry.id, entry.day.toString(), entry.text, entry.tags, stored?.createdAt ?: time, time, stored?.deletedAt,
            ),
        )
    }

    suspend fun setEntryDeleted(id: String, deleted: Boolean) {
        val time = now()
        dao.findEntry(id)?.let { dao.upsertEntry(it.copy(updatedAt = time, deletedAt = time.takeIf { deleted })) }
    }
}
