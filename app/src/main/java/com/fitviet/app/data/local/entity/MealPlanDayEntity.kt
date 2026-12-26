package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds

/** One repeating weekday within a [UserMealPlanEntity] — `dayOfWeek` (1=Monday..7=Sunday, same
 * ISO convention as [ProgramDayEntity]) repeats every week, unlike [MonthlyPlanDayEntity]'s
 * real-calendar-date model; see [UserMealPlanEntity]'s doc comment for why. */
@Entity(
    tableName = "meal_plan_days",
    foreignKeys = [
        ForeignKey(
            entity = UserMealPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["userMealPlanId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("userMealPlanId"), Index(value = ["uuid"], unique = true)],
)
data class MealPlanDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userMealPlanId: Long,
    val dayOfWeek: Int,
    val totalKcalTarget: Int,
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
)
