package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.fitviet.app.data.local.entity.FavoriteRecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteRecipeDao {
    @Query("SELECT * FROM favorite_recipes WHERE deletedAt IS NULL ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<FavoriteRecipeEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_recipes WHERE recipeId = :recipeId AND deletedAt IS NULL)")
    fun observeIsFavorite(recipeId: Long): Flow<Boolean>

    @Query("SELECT * FROM favorite_recipes WHERE recipeId = :recipeId AND deletedAt IS NULL")
    suspend fun getForRecipe(recipeId: Long): FavoriteRecipeEntity?

    /** The row for [recipeId] even when soft-deleted: `recipeId` is unique, so favouriting again
     * restores that row ([restore]) instead of inserting a second one. */
    @Query("SELECT * FROM favorite_recipes WHERE recipeId = :recipeId")
    suspend fun getForRecipeIncludingDeleted(recipeId: Long): FavoriteRecipeEntity?

    @Query("UPDATE favorite_recipes SET deletedAt = NULL, createdAtEpochMillis = :nowMillis, updatedAt = :nowMillis WHERE recipeId = :recipeId")
    suspend fun restore(recipeId: Long, nowMillis: Long)

    @Insert
    suspend fun insert(favorite: FavoriteRecipeEntity)

    /** P1-12 — un-favouriting is a soft delete. */
    @Query("UPDATE favorite_recipes SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE recipeId = :recipeId AND deletedAt IS NULL")
    suspend fun softDeleteForRecipe(recipeId: Long, nowMillis: Long)
}
