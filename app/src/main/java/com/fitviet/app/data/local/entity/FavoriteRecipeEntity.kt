package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds

/** A user-favorited recipe. No `userId` — single local user (same reasoning as
 * [UserMealPlanEntity]'s doc comment). Unique index on [recipeId] enforces "favorite once".
 * Gate 5c dropped Recipe Detail's ♡ toggle (confirmed write-only) — this entity, its DAO, and
 * [com.fitviet.app.data.repository.RecipeRepository]'s favorite methods are left in place,
 * unread, as a "compiling but unreached, cheap to resurrect" call rather than a schema removal. */
@Entity(
    tableName = "favorite_recipes",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipeId", unique = true), Index(value = ["uuid"], unique = true)],
)
data class FavoriteRecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val createdAtEpochMillis: Long,
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
)
