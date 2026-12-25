package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.fitviet.app.data.local.entity.CommunityPostEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CommunityPostDao {
    /** Newest first. The user's own posts come before the seeded demo posts, whose times are fixed
     * text; those keep their insertion order, which already is newest first. (SQLite sorts NULL
     * last in descending order.) */
    @Query("SELECT * FROM community_posts ORDER BY createdAtMillis DESC, postType = 3 DESC, id")
    fun observeAll(): Flow<List<CommunityPostEntity>>

    @Query("SELECT COUNT(*) FROM community_posts")
    suspend fun count(): Int

    @Insert
    suspend fun insertAll(posts: List<CommunityPostEntity>)

    @Insert
    suspend fun insert(post: CommunityPostEntity): Long

    @Query("UPDATE community_posts SET likedByUser = :liked WHERE id = :id")
    suspend fun setLiked(id: Long, liked: Boolean)

    /** Redesign Gate 6b — the destructive "reset app data" settings action. Safe to clear
     * unconditionally (including the 3 seeded demo posts): `DatabaseSeeder.seedMissingCommunityPosts()`
     * re-inserts them on the next launch, the same `count() == 0` backfill check every other
     * "Missing" seeder uses. */
    @Query("DELETE FROM community_posts")
    suspend fun deleteAll()
}
