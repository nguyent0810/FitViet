package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds
import com.fitviet.app.domain.MealEntryType

/** A logged meal entry shown on the 1g nutrition screen. */
@Entity(
    tableName = "meals",
    indices = [Index("epochDay"), Index(value = ["uuid"], unique = true)],
)
data class MealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Day this meal was logged on, as an epoch day (java.time.LocalDate#toEpochDay). */
    val epochDay: Long,
    val slot: String,
    val nameVi: String,
    val kcal: Int,
    val proteinG: Int,
    val carbG: Int,
    val fatG: Int,
    /** P1-5: a [MealEntryType] name. FOOD entries carry [foodId] + [grams] (or [servings] of the
     * food's serving), RECIPE entries [recipeId] + [servings], MANUAL entries only the typed values.
     * [kcal] and the macros are always the logged snapshot, so editing a food never rewrites history. */
    val entryType: String = MealEntryType.MANUAL.name,
    val foodId: Long? = null,
    val recipeId: Long? = null,
    val grams: Double? = null,
    val servings: Double? = null,
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
)
