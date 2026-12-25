package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.AppLimit
import com.oushnikbhaduri.jivanos.domain.AppUsage
import com.oushnikbhaduri.jivanos.domain.UsageEvent
import com.oushnikbhaduri.jivanos.domain.longestQuiet
import com.oushnikbhaduri.jivanos.domain.openApp
import com.oushnikbhaduri.jivanos.domain.timePerApp
import com.oushnikbhaduri.jivanos.domain.toLocal
import com.oushnikbhaduri.jivanos.domain.toMillis
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "daily_usage", indices = [Index("day", "app", unique = true)])
data class DailyUsageEntity(
    @PrimaryKey val id: String,
    val day: String,
    val app: String,
    val millis: Long,
    val complete: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "app_limits", indices = [Index("app", unique = true)])
data class AppLimitEntity(
    @PrimaryKey val id: String,
    val app: String,
    val minutes: Int,
    val warnMinutes: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface UsageDao {
    @Query("SELECT * FROM daily_usage WHERE deletedAt IS NULL")
    fun observeUsage(): Flow<List<DailyUsageEntity>>

    @Query("SELECT * FROM app_limits WHERE deletedAt IS NULL")
    fun observeLimits(): Flow<List<AppLimitEntity>>

    @Upsert
    suspend fun upsertUsage(rows: List<DailyUsageEntity>)

    @Upsert
    suspend fun upsertLimit(row: AppLimitEntity)
}

/** What Android knows about app use. Nothing is read without the user's access. */
interface UsageSource {
    fun hasAccess(): Boolean

    fun events(from: Long, until: Long): List<UsageEvent>

    fun nameOf(app: String): String

    /** Apps that are not really used, such as the home screen, and JivanOS itself. */
    fun ignoredApps(): Set<String>
}

class UsageRepository(
    private val dao: UsageDao,
    private val source: UsageSource,
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    fun observeUsage(): Flow<List<AppUsage>> = dao.observeUsage().map { rows ->
        rows.map { AppUsage(LocalDate.parse(it.day), it.app, it.millis, it.complete) }
    }

    fun observeLimits(): Flow<List<AppLimit>> =
        dao.observeLimits().map { rows -> rows.map { AppLimit(it.app, it.minutes, it.warnMinutes) } }

    fun hasAccess() = source.hasAccess()

    fun nameOf(app: String) = source.nameOf(app)

    /** Saves daily totals, because Android forgets the details after some days. */
    suspend fun refresh() {
        if (!source.hasAccess()) return
        val time = now()
        val today = time.toLocal(zone()).toLocalDate()
        val finished = observeUsage().first().filter { it.complete }.map { it.day }.toSet()
        val first = today.minusDays(DAYS_KEPT_BY_ANDROID)
        val events = source.events(first.minusDays(1).start(), time)
        val oldest = events.minOfOrNull { it.at } ?: return
        generateSequence(first) { it.plusDays(1) }.takeWhile { it <= today }.filter { it !in finished }.forEach { day ->
            val until = minOf(day.plusDays(1).start(), time)
            if (until <= oldest) return@forEach
            // Without anything from before midnight, the start of the day may be missing.
            val complete = day < today && oldest <= day.start()
            val rows = (events.timePerApp(day.start(), until) - source.ignoredApps()).map { (app, millis) ->
                DailyUsageEntity(
                    UUID.nameUUIDFromBytes("$day/$app".encodeToByteArray()).toString(),
                    day.toString(), app, millis, complete, time, time, null,
                )
            }
            dao.upsertUsage(rows)
        }
    }

    /** Yesterday's time up to the same moment as now, or null if it is not fully known. */
    fun yesterdayByNow(): Long? {
        if (!source.hasAccess()) return null
        val current = now().toLocal(zone())
        val day = current.toLocalDate().minusDays(1)
        val events = source.events(day.minusDays(1).start(), day.atTime(current.toLocalTime()).toMillis(zone()))
        if ((events.minOfOrNull { it.at } ?: return null) > day.start()) return null
        val until = day.atTime(current.toLocalTime()).toMillis(zone())
        return (events.timePerApp(day.start(), until) - source.ignoredApps()).values.sum()
    }

    /** The app on screen, from the last few seconds of events and what was open [before]. */
    fun openApp(before: String?, since: Long): String? = source.events(since, now()).openApp(before)

    /** The longest time without the phone, or null without access or a clear answer. Used by Nidra. */
    fun longestQuiet(from: Long, until: Long): LongRange? =
        if (source.hasAccess()) source.events(from, until).longestQuiet(from, until) else null

    fun usedToday(app: String): Long {
        val time = now()
        val start = time.toLocal(zone()).toLocalDate().start()
        return source.events(start, time).timePerApp(start, time)[app] ?: 0
    }

    /** Null removes the limit. */
    suspend fun setLimit(app: String, limit: AppLimit?) {
        val time = now()
        dao.upsertLimit(
            AppLimitEntity(
                UUID.nameUUIDFromBytes("limit/$app".encodeToByteArray()).toString(), app,
                limit?.minutes ?: 0, limit?.warnMinutes ?: 0, time, time, time.takeIf { limit == null },
            ),
        )
    }

    private fun LocalDate.start() = atStartOfDay().toMillis(zone())

    private companion object {
        const val DAYS_KEPT_BY_ANDROID = 6L
    }
}
