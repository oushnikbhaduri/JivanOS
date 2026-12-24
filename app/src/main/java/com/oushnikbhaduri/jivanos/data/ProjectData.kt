package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.Project
import com.oushnikbhaduri.jivanos.domain.ProjectStatus
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val status: ProjectStatus,
    val startDate: String?,
    val dueDate: String?,
    val archivedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE deletedAt IS NULL ORDER BY createdAt")
    fun observe(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun find(id: String): ProjectEntity?

    @Upsert
    suspend fun upsert(project: ProjectEntity)
}

/** Deleting or archiving a project never touches its tasks. */
class ProjectRepository(
    private val dao: ProjectDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observeProjects(): Flow<List<Project>> = dao.observe().map { rows ->
        rows.map {
            Project(
                it.id, it.name, it.description, it.status,
                it.startDate?.let(LocalDate::parse), it.dueDate?.let(LocalDate::parse), it.archivedAt,
            )
        }
    }

    suspend fun save(project: Project) {
        val time = now()
        dao.upsert(
            ProjectEntity(
                id = project.id,
                name = project.name.trim(),
                description = project.description.trim(),
                status = project.status,
                startDate = project.startDate?.toString(),
                dueDate = project.dueDate?.toString(),
                archivedAt = project.archivedAt,
                createdAt = dao.find(project.id)?.createdAt ?: time,
                updatedAt = time,
                deletedAt = null,
            ),
        )
    }

    suspend fun setArchived(id: String, archived: Boolean) = change(id) { row, time -> row.copy(archivedAt = time.takeIf { archived }) }

    suspend fun setDeleted(id: String, deleted: Boolean) = change(id) { row, time -> row.copy(deletedAt = time.takeIf { deleted }) }

    private suspend fun change(id: String, edit: (ProjectEntity, Long) -> ProjectEntity) {
        val time = now()
        dao.find(id)?.let { dao.upsert(edit(it, time).copy(updatedAt = time)) }
    }
}
