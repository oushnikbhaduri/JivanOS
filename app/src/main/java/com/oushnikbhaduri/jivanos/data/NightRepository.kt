package com.oushnikbhaduri.jivanos.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.Feeling
import com.oushnikbhaduri.jivanos.domain.Night
import com.oushnikbhaduri.jivanos.domain.sleepProblem
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** One sleep. [upAt] is empty while the owner is in bed. */
@Serializable
@Entity(tableName = "nights")
data class NightEntity(
    @PrimaryKey val id: String,
    val bedAt: Long,
    val upAt: Long?,
    val feeling: Feeling?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface NightDao {
    @Query("SELECT * FROM nights WHERE deletedAt IS NULL ORDER BY bedAt DESC")
    fun observe(): Flow<List<NightEntity>>

    @Query("SELECT * FROM nights WHERE id = :id")
    suspend fun find(id: String): NightEntity?

    @Upsert
    suspend fun upsert(row: NightEntity)
}

class NightRepository(private val dao: NightDao, private val now: () -> Long = System::currentTimeMillis) {
    /** Newest first. */
    fun observeNights(): Flow<List<Night>> = dao.observe().map { rows -> rows.map { Night(it.id, it.bedAt, it.upAt, it.feeling) } }

    suspend fun isAsleep(): Boolean = observeNights().first().any { it.upAt == null }

    /** Does nothing when a night is already running. */
    suspend fun goToBed(): Night? {
        if (isAsleep()) return null
        return Night(UUID.randomUUID().toString(), now(), null).also { store(it) }
    }

    /** Saves a finished sleep. Returns the reason when it cannot be saved, and then changes nothing. */
    suspend fun save(night: Night): String? {
        val upAt = requireNotNull(night.upAt)
        return sleepProblem(night.id, night.bedAt, upAt, observeNights().first(), now()) ?: null.also { store(night) }
    }

    /** Puts a record back as it was, for Undo. */
    suspend fun putBack(night: Night) = store(night)

    suspend fun setDeleted(id: String, deleted: Boolean) {
        val time = now()
        dao.find(id)?.let { dao.upsert(it.copy(updatedAt = time, deletedAt = time.takeIf { deleted })) }
    }

    private suspend fun store(night: Night) {
        val time = now()
        dao.upsert(NightEntity(night.id, night.bedAt, night.upAt, night.feeling, dao.find(night.id)?.createdAt ?: time, time, null))
    }
}

data class SleepSettings(
    val goalMinutes: Int = 8 * 60,
    val suggest: Boolean = true,
    /** The day whose suggestion was declined. */
    val declined: LocalDate? = null,
)

/** Choices of this phone. The nights themselves are in the database and in every backup. */
class SleepStore(context: Context) {
    private val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
    private val current = MutableStateFlow(
        SleepSettings(
            stored.getInt("goal", SleepSettings().goalMinutes),
            stored.getBoolean("suggest", true),
            stored.getString("declined", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        ),
    )
    val settings = current.asStateFlow()

    fun set(settings: SleepSettings) {
        stored.edit().putInt("goal", settings.goalMinutes).putBoolean("suggest", settings.suggest)
            .putString("declined", settings.declined?.toString()).apply()
        current.value = settings
    }

    companion object {
        const val NAME = "sleep"
    }
}
