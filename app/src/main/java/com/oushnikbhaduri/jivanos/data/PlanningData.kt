package com.oushnikbhaduri.jivanos.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.oushnikbhaduri.jivanos.domain.PlanTemplate
import com.oushnikbhaduri.jivanos.domain.TemplateItem
import com.oushnikbhaduri.jivanos.domain.WorkDay
import java.time.DayOfWeek
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "working_hours", indices = [Index("weekday", unique = true)])
data class WorkingHoursEntity(
    @PrimaryKey val id: String,
    val weekday: String,
    val isOn: Boolean,
    val startMinute: Int,
    val endMinute: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "plan_templates")
data class PlanTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** 1 for a day or 7 for a week. */
    val days: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
@Entity(tableName = "plan_template_items", indices = [Index("templateId")])
data class PlanTemplateItemEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val title: String,
    val category: String?,
    val dayOffset: Int,
    val startMinute: Int,
    val minutes: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

/** [taskId] waits until [dependsOnId] is done. */
@Serializable
@Entity(tableName = "task_links", indices = [Index("taskId"), Index("dependsOnId")])
data class TaskLinkEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val dependsOnId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Dao
interface PlanningDao {
    @Query("SELECT * FROM working_hours WHERE deletedAt IS NULL")
    fun observeHours(): Flow<List<WorkingHoursEntity>>

    @Query("SELECT * FROM working_hours WHERE id = :id")
    suspend fun findHours(id: String): WorkingHoursEntity?

    @Upsert
    suspend fun upsertHours(hours: WorkingHoursEntity)

    @Query("SELECT * FROM plan_templates WHERE deletedAt IS NULL ORDER BY name")
    fun observeTemplates(): Flow<List<PlanTemplateEntity>>

    @Query("SELECT * FROM plan_template_items WHERE deletedAt IS NULL ORDER BY dayOffset, startMinute")
    fun observeItems(): Flow<List<PlanTemplateItemEntity>>

    @Upsert
    suspend fun upsertTemplate(template: PlanTemplateEntity)

    @Upsert
    suspend fun upsertItems(items: List<PlanTemplateItemEntity>)

    @Query("UPDATE plan_templates SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setTemplateDeleted(id: String, deletedAt: Long?, now: Long)

    @Transaction
    suspend fun saveTemplate(template: PlanTemplateEntity, items: List<PlanTemplateItemEntity>) {
        upsertTemplate(template)
        upsertItems(items)
    }
}

class PlanningRepository(private val dao: PlanningDao, private val now: () -> Long = System::currentTimeMillis) {
    /** Every weekday, with the usual hours where nothing was saved. */
    fun observeWorkDays(): Flow<Map<DayOfWeek, WorkDay>> = dao.observeHours().map { rows ->
        val saved = rows.associateBy { it.weekday }
        DayOfWeek.entries.associateWith { day ->
            saved[day.name]?.let { WorkDay(day, it.isOn, it.startMinute, it.endMinute) } ?: WorkDay.default(day)
        }
    }

    suspend fun saveWorkDay(day: WorkDay) {
        require(day.end > day.start)
        val time = now()
        val id = "work-${day.day.name}"
        val created = dao.findHours(id)?.createdAt ?: time
        dao.upsertHours(WorkingHoursEntity(id, day.day.name, day.isOn, day.start, day.end, created, time, null))
    }

    fun observeTemplates(): Flow<List<PlanTemplate>> =
        combine(dao.observeTemplates(), dao.observeItems()) { templates, items ->
            val byTemplate = items.groupBy { it.templateId }
            templates.map { template ->
                val lines = byTemplate[template.id].orEmpty().map {
                    TemplateItem(it.title, it.category, it.dayOffset, it.startMinute, it.minutes)
                }
                PlanTemplate(template.id, template.name, template.days, lines)
            }
        }

    suspend fun createTemplate(name: String, days: Int, items: List<TemplateItem>) {
        val time = now()
        val id = UUID.randomUUID().toString()
        dao.saveTemplate(
            PlanTemplateEntity(id, name.trim(), days, time, time, null),
            items.map {
                PlanTemplateItemEntity(
                    UUID.randomUUID().toString(), id, it.title, it.category, it.dayOffset, it.startMinute, it.minutes,
                    time, time, null,
                )
            },
        )
    }

    suspend fun setTemplateDeleted(id: String, deleted: Boolean) =
        now().let { dao.setTemplateDeleted(id, it.takeIf { deleted }, it) }
}
