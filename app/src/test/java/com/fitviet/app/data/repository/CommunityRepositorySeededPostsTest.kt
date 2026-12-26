package com.fitviet.app.data.repository

import com.fitviet.app.data.local.entity.CommunityPostEntity
import com.fitviet.app.data.local.entity.CommunityPostType
import org.junit.Assert.assertEquals
import org.junit.Test

class CommunityRepositorySeededPostsTest {
    private fun post(author: String, type: Int, id: Long) = CommunityPostEntity(
        id = id,
        authorInitial = author.take(1),
        authorName = author,
        timeLabel = "",
        postType = type,
        bodyText = "body",
        baseLikeCount = 0,
        commentCount = 0,
    )

    @Test
    fun `drops the three old seeded demo posts`() {
        val posts = listOf(
            post("Hùng Trần", CommunityPostType.PROGRESS, 1),
            post("Lan Phạm", CommunityPostType.QA, 2),
            post("Tuấn Vũ", CommunityPostType.SHARE, 3),
            post("Minh", CommunityPostType.WORKOUT_SHARE, 4),
        )
        assertEquals(listOf(4L), posts.withoutSeededDemoPosts().map { it.id })
    }

    @Test
    fun `keeps a real workout share even when the user's name matches a demo author`() {
        val posts = listOf(post("Lan Phạm", CommunityPostType.WORKOUT_SHARE, 7))
        assertEquals(listOf(7L), posts.withoutSeededDemoPosts().map { it.id })
    }
}
