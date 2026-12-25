package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** The owner's name, as he wants to be greeted. There is at most one row. */
@Serializable
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE deletedAt IS NULL ORDER BY createdAt, id")
    fun observe(): Flow<List<ProfileEntity>>

    @Upsert
    suspend fun upsert(row: ProfileEntity)
}

class ProfileRepository(private val dao: ProfileDao, private val now: () -> Long = System::currentTimeMillis) {
    /** Empty until the owner writes a name. */
    val name: Flow<String> = dao.observe().map { it.firstOrNull()?.name.orEmpty() }

    suspend fun setName(name: String) {
        val time = now()
        val row = dao.observe().first().firstOrNull() ?: ProfileEntity(UUID.randomUUID().toString(), "", time, time, null)
        dao.upsert(row.copy(name = name.trim(), updatedAt = time))
    }
}
