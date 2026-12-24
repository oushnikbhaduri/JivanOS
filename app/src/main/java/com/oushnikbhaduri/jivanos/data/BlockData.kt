package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.AppBlock
import com.oushnikbhaduri.jivanos.domain.BlockOverride
import com.oushnikbhaduri.jivanos.domain.BlockReason
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "app_blocks", indices = [Index("app", unique = true)])
data class AppBlockEntity(
    @PrimaryKey val id: String,
    val app: String,
    val duringFocus: Boolean,
    val afterLimit: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "block_overrides")
data class BlockOverrideEntity(
    @PrimaryKey val id: String,
    val app: String,
    val reason: BlockReason,
    val at: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface BlockDao {
    @Query("SELECT * FROM app_blocks WHERE deletedAt IS NULL")
    fun observeBlocks(): Flow<List<AppBlockEntity>>

    @Query("SELECT * FROM block_overrides WHERE deletedAt IS NULL ORDER BY at DESC")
    fun observeOverrides(): Flow<List<BlockOverrideEntity>>

    @Upsert
    suspend fun upsertBlock(row: AppBlockEntity)

    @Upsert
    suspend fun upsertOverride(row: BlockOverrideEntity)
}

class BlockRepository(private val dao: BlockDao, private val now: () -> Long = System::currentTimeMillis) {
    fun observeBlocks(): Flow<List<AppBlock>> =
        dao.observeBlocks().map { rows -> rows.map { AppBlock(it.app, it.duringFocus, it.afterLimit) } }

    fun observeOverrides(): Flow<List<BlockOverride>> =
        dao.observeOverrides().map { rows -> rows.map { BlockOverride(it.app, it.reason, it.at) } }

    /** A rule that never applies is removed. */
    suspend fun save(block: AppBlock) {
        val time = now()
        val id = UUID.nameUUIDFromBytes("block/${block.app}".encodeToByteArray()).toString()
        val unused = !block.duringFocus && !block.afterLimit
        dao.upsertBlock(
            AppBlockEntity(id, block.app, block.duringFocus, block.afterLimit, time, time, time.takeIf { unused }),
        )
    }

    suspend fun recordOverride(app: String, reason: BlockReason) {
        val time = now()
        dao.upsertOverride(BlockOverrideEntity(UUID.randomUUID().toString(), app, reason, time, time, time, null))
    }
}
