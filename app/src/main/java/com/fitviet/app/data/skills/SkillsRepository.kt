package com.fitviet.app.data.skills

import android.content.Context
import androidx.core.content.edit
import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.dao.SetLogDao
import com.fitviet.app.domain.skills.SkillBoard
import com.fitviet.app.domain.skills.SkillCatalog
import com.fitviet.app.domain.skills.SkillEvaluator
import com.fitviet.app.domain.skills.SkillSet
import com.fitviet.app.domain.skills.StepProgress
import com.fitviet.app.domain.skills.TreeProgress
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Key/value backing for [SkillsPreferences]; an interface so it is testable without Android. */
interface SkillsStore {
    fun readAcknowledged(): Set<String>
    fun writeAcknowledged(ids: Set<String>)
}

/**
 * W3-F — the only state the skill trees keep outside the training log: which mastered steps were
 * already celebrated (SharedPreferences `skills.xml`, no schema change). Progress itself is always
 * recomputed from logged sets. Cleared by "Đặt lại ứng dụng"; like the badge marks it is not in the
 * database backup, and after a restore the restored history simply celebrates once more.
 */
class SkillsPreferences(private val store: SkillsStore) {
    constructor(context: Context) : this(SharedPreferencesSkillsStore(context))

    private val _acknowledged = MutableStateFlow(store.readAcknowledged())
    val acknowledged: StateFlow<Set<String>> = _acknowledged.asStateFlow()

    fun acknowledge(ids: Collection<String>) = save { it + ids }

    fun reset() = save { emptySet() }

    private fun save(change: (Set<String>) -> Set<String>) {
        _acknowledged.update { current ->
            val next = change(current)
            if (next != current) store.writeAcknowledged(next)
            next
        }
    }
}

private class SharedPreferencesSkillsStore(context: Context) : SkillsStore {
    private val prefs = context.applicationContext.getSharedPreferences("skills", Context.MODE_PRIVATE)

    override fun readAcknowledged(): Set<String> = prefs.getStringSet(KEY_ACKNOWLEDGED, null)?.toSet().orEmpty()

    override fun writeAcknowledged(ids: Set<String>) {
        prefs.edit { putStringSet(KEY_ACKNOWLEDGED, ids) }
    }

    private companion object {
        const val KEY_ACKNOWLEDGED = "acknowledged_steps"
    }
}

/** Everything the skill screens show. */
data class SkillsSnapshot(
    val trees: List<TreeProgress>,
    /** Seed exercise id by `nameVi`, for "Xem cách tập" and "Thêm vào buổi hôm nay". */
    val exerciseIds: Map<String, Long>,
    /** Mastered steps not celebrated yet, newest first. */
    val newlyMastered: List<StepProgress>,
) {
    val focus: TreeProgress? get() = SkillBoard.focus(trees)
}

/**
 * Derives skill-tree progress from the log through existing queries only: the counted-set breakdown
 * (done, not warm-up, not deleted, finished sessions; the same counting rules as every other stat)
 * and the exercise list. Sets of custom exercises never count, even with a seed name.
 */
class SkillsRepository(
    private val setLogDao: SetLogDao,
    private val exerciseDao: ExerciseDao,
    private val preferences: SkillsPreferences,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    fun observe(): Flow<SkillsSnapshot> {
        val seedIds = exerciseDao.observeAll()
            .map { all -> all.filter { !it.isCustom && it.nameVi in SkillCatalog.exerciseNames }.associate { it.nameVi to it.id } }
            .distinctUntilChanged()
        val progress = combine(seedIds, setLogDao.observeCompletedSetBreakdown(0L)) { ids, rows ->
            val nameById = ids.entries.associate { (name, id) -> id to name }
            val sets = rows.mapNotNull { row -> nameById[row.exerciseId]?.let { SkillSet(it, row.reps, row.completedAt) } }
            ids to SkillEvaluator.evaluateAll(sets, zone)
        }
        return combine(progress, preferences.acknowledged) { (ids, trees), acknowledged ->
            SkillsSnapshot(trees = trees, exerciseIds = ids, newlyMastered = SkillBoard.newlyMastered(trees, acknowledged))
        }.flowOn(Dispatchers.Default)
    }

    /** After the celebration: never celebrate these trees' done steps again. */
    fun acknowledge(trees: List<TreeProgress>) = preferences.acknowledge(SkillBoard.doneStepIds(trees))
}
