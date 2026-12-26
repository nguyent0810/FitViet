package com.fitviet.app.domain.achievements

import java.time.LocalDate

/** One badge as the screen shows it. */
data class AchievementItem(
    val progress: AchievementProgress,
    /** The recorded unlock day (stable once stored), null while locked. */
    val unlockedOn: LocalDate?,
    /** Unlocked but not yet seen on the badge screen. */
    val isNew: Boolean,
) {
    val achievement: Achievement get() = progress.achievement
    val isUnlocked: Boolean get() = unlockedOn != null
}

data class AchievementBoard(
    val items: List<AchievementItem>,
    /** Unlocks to persist: badges history proves but preferences have no day for yet. */
    val freshUnlocks: Map<String, LocalDate>,
) {
    val unlockedCount: Int get() = items.count { it.isUnlocked }
    val total: Int get() = items.size
    val newItems: List<AchievementItem> get() = items.filter { it.isNew }

    /** The locked badge closest to unlocking (ignores ones that cannot be measured yet). */
    val nextUp: AchievementItem?
        get() = items.filter { !it.isUnlocked && !it.progress.needsBodyWeight && it.progress.fraction > 0.0 }
            .maxWithOrNull(compareBy({ it.progress.fraction }, { -it.achievement.target }))

    fun group(group: AchievementGroup): List<AchievementItem> = items.filter { it.achievement.group == group }

    companion object {
        /**
         * Merges computed progress with what preferences remember. A badge is unlocked only while
         * history still proves it (so "Đặt lại ứng dụng" or deleting the only session takes it
         * away); its day is the stored one when there is one, else the computed backfill day.
         */
        fun of(progress: List<AchievementProgress>, stored: Map<String, LocalDate>, seen: Set<String>): AchievementBoard {
            val fresh = LinkedHashMap<String, LocalDate>()
            val items = progress.map { p ->
                val id = p.achievement.id
                val day = p.achievedOn?.let { computed -> stored[id] ?: computed.also { fresh[id] = it } }
                AchievementItem(progress = p, unlockedOn = day, isNew = day != null && id !in seen)
            }
            return AchievementBoard(items, fresh)
        }
    }
}
