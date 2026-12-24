package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.Goal
import com.oushnikbhaduri.jivanos.domain.GoalLink
import com.oushnikbhaduri.jivanos.domain.GoalStatus
import com.oushnikbhaduri.jivanos.domain.GoalTerm
import com.oushnikbhaduri.jivanos.domain.LinkType
import com.oushnikbhaduri.jivanos.domain.Milestone
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val term: GoalTerm,
    val targetDate: String?,
    val status: GoalStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "milestones", indices = [Index("goalId")])
data class MilestoneEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val title: String,
    val day: String?,
    val doneAt: Long?,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "goal_links", indices = [Index("goalId")])
data class GoalLinkEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val milestoneId: String?,
    val type: LinkType,
    val itemId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE deletedAt IS NULL ORDER BY createdAt")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM milestones WHERE deletedAt IS NULL ORDER BY sortOrder")
    fun observeMilestones(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM goal_links WHERE deletedAt IS NULL")
    fun observeLinks(): Flow<List<GoalLinkEntity>>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun find(id: String): GoalEntity?

    @Upsert suspend fun upsertGoal(row: GoalEntity)
    @Upsert suspend fun upsertMilestones(rows: List<MilestoneEntity>)
    @Upsert suspend fun upsertLink(row: GoalLinkEntity)

    @Transaction
    suspend fun save(goal: GoalEntity, milestones: List<MilestoneEntity>) {
        upsertGoal(goal)
        upsertMilestones(milestones)
    }
}

class GoalRepository(private val dao: GoalDao, private val now: () -> Long = System::currentTimeMillis) {
    fun observeGoals(): Flow<List<Goal>> =
        combine(dao.observeGoals(), dao.observeMilestones(), dao.observeLinks()) { goals, milestones, links ->
            val milestonesOf = milestones.groupBy { it.goalId }
            val linksOf = links.groupBy { it.goalId }
            goals.map { row ->
                val own = milestonesOf[row.id].orEmpty()
                val ids = own.map { it.id }.toSet()
                Goal(
                    row.id, row.title, row.description, row.term, row.targetDate?.let(LocalDate::parse), row.status,
                    own.map { Milestone(it.id, it.title, it.day?.let(LocalDate::parse), it.doneAt) },
                    // A link to a removed milestone stays with the goal itself.
                    linksOf[row.id].orEmpty().map { GoalLink(it.type, it.itemId, it.milestoneId?.takeIf(ids::contains)) },
                )
            }
        }

    /** Saves the goal and its milestones. Links are changed only by [setLink]. */
    suspend fun save(goal: Goal) {
        val time = now()
        val stored = dao.observeMilestones().first().filter { it.goalId == goal.id }.associateBy { it.id }
        val current = goal.milestones.mapIndexed { index, item ->
            MilestoneEntity(
                item.id, goal.id, item.title.trim(), item.day?.toString(), item.doneAt, index,
                stored[item.id]?.createdAt ?: time, time, null,
            )
        }
        val removed = (stored - current.map { it.id }.toSet()).values.map { it.copy(updatedAt = time, deletedAt = time) }
        val row = GoalEntity(
            goal.id, goal.title.trim(), goal.description.trim(), goal.term, goal.targetDate?.toString(), goal.status,
            dao.find(goal.id)?.createdAt ?: time, time, null,
        )
        dao.save(row, current + removed)
    }

    /** One item has at most one link to a goal. Linking again moves it, for example to a milestone. */
    suspend fun setLink(goalId: String, link: GoalLink, linked: Boolean) {
        val time = now()
        val id = UUID.nameUUIDFromBytes("$goalId/${link.type}/${link.itemId}".encodeToByteArray()).toString()
        dao.upsertLink(
            GoalLinkEntity(id, goalId, link.milestoneId, link.type, link.itemId, time, time, time.takeIf { !linked }),
        )
    }

    /** Hides the goal with its milestones and links. The linked items are never touched. */
    suspend fun setDeleted(id: String, deleted: Boolean) {
        val time = now()
        dao.find(id)?.let { dao.upsertGoal(it.copy(updatedAt = time, deletedAt = time.takeIf { deleted })) }
    }
}
