package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.EquipmentType
import com.fitviet.app.domain.MuscleMapCalculator

/**
 * The catalog fields an animation is derived from (one library row, see ExerciseTaxonomy.kt). Built
 * from an [ExerciseEntity] at runtime and from the catalog in tests; values are the taxonomy enum
 * names (`SQUAT`, `STANDING`, `BARBELL`…), empty / null when unknown.
 */
data class MotionRow(
    val key: String,
    val nameVi: String = "",
    val pattern: String,
    val position: String = "",
    val equipment: List<String> = emptyList(),
    val gripType: String? = null,
    val gripWidth: String? = null,
    val stance: String? = null,
    val incline: Int? = null,
    val laterality: String = "",
    val familyKey: String? = null,
    val primaryMuscle: String = "",
    val secondaryMuscles: List<String> = emptyList(),
    val muscleGroupCode: String = "",
) {
    /** The row's key and its family base's key: keyword rules look at both, the row's own first. */
    val keys: List<String> get() = listOfNotNull(key, familyKey?.takeIf { it != key })

    /** True when the row's own key (or else its family key) contains any of [words]. */
    fun named(vararg words: String): Boolean = words.any { w -> key.contains(w) } || words.any { w -> familyKey?.contains(w) == true }

    fun hasEquipment(code: String) = code in equipment

    companion object {
        fun of(e: ExerciseEntity): MotionRow? {
            val key = e.catalogKey ?: return null
            if (e.movementPattern.isEmpty()) return null
            return MotionRow(
                key = key,
                nameVi = e.nameVi,
                pattern = e.movementPattern,
                position = e.bodyPosition,
                equipment = e.equipmentCodes,
                gripType = e.gripType,
                gripWidth = e.gripWidth,
                stance = e.stanceWidth,
                incline = e.inclineDeg,
                laterality = e.laterality,
                familyKey = e.familyKey,
                primaryMuscle = e.primaryMuscle,
                secondaryMuscles = e.secondaryMuscles,
                muscleGroupCode = e.muscleGroupCode,
            )
        }
    }
}

/**
 * Resolves the animation request for a catalog row (design doc §5): data first, overrides second.
 *
 * 1. **Derived** from the row: pattern ← `movementPattern`, position ← `bodyPosition`, implement ←
 *    the main equipment code, generic params (`grip`, `gripType`, `stance`, `incline`, `side`), the
 *    template `variant` from the pattern family's keyword rules, muscles from the row's labels.
 * 2. **Family**: when the row's family base (`familyKey`) has an explicit entry, its params, camera
 *    and muscles apply, then the row's *distinguishing* fields win again (a non-default grip width,
 *    stance, incline, a unilateral / alternating side, a different implement): a wide-grip variant
 *    of an authored bench press keeps the authored tuning but widens the grip.
 * 3. **Explicit**: the row's own entry in `assets/motion/specs/` (any field it sets wins).
 */
object MotionDerivation {

    fun resolve(row: MotionRow, explicit: Map<String, MotionEntry>): PatternRequest? {
        val pattern = MovementPattern.of(row.pattern.lowercase()) ?: return null
        val position = BodyPosition.of(row.position.lowercase())
        val implement = EquipmentType.primaryOf(row.equipment)?.let { Implement.of(it.name.lowercase()) }
        val equipment = row.equipment.mapNotNullTo(LinkedHashSet()) { Implement.of(it.lowercase()) }
        val (generic, distinguishing) = genericParams(row)
        val variant = MotionPatterns.variantOf(row, pattern)
        val (primary, secondary) = muscles(row)
        var req = PatternRequest(
            id = row.key,
            pattern = pattern,
            position = position,
            implement = implement,
            params = MotionParams(generic + listOfNotNull(variant?.let { "variant" to it })),
            primary = primary,
            secondary = secondary,
            equipment = equipment,
        )
        val family = row.familyKey?.takeIf { it != row.key }?.let { explicit[it] }?.request
        if (family != null && family.pattern == pattern) {
            req = req.copy(
                position = req.position ?: family.position,
                implement = if (implement != null && implement != family.implement) implement else family.implement ?: implement,
                params = req.params.with(familyParams(family.params, distinguishing)).with(distinguishing).let { p ->
                    // The variant word of the row's own key beats the family's, when the rules found one.
                    if (variant != null && MotionPatterns.variantOf(row.copy(familyKey = null), pattern) != null) p.with(mapOf("variant" to variant)) else p
                },
                camera = family.camera,
                primary = family.primary ?: req.primary,
                secondary = family.secondary ?: req.secondary,
            )
        }
        val own = explicit[row.key]?.request ?: return req
        return own.copy(
            id = own.id,
            position = own.position ?: req.position,
            implement = own.implement ?: req.implement,
            params = req.params.with(own.params),
            primary = own.primary ?: req.primary,
            secondary = own.secondary ?: req.secondary,
            camera = own.camera ?: req.camera,
            equipment = own.equipment.ifEmpty { req.equipment },
        )
    }

    /** The family base's params minus the numbers a distinguishing word of the variant replaces. */
    private fun familyParams(family: MotionParams, distinguishing: Map<String, Any?>): MotionParams {
        val drop = buildSet {
            if ("grip" in distinguishing) add("gripWidth")
            if ("stance" in distinguishing) add("stanceWidth")
        }
        return MotionParams(family.map.filterKeys { it !in drop })
    }

    /** Generic params from the row, and the subset that distinguishes a variant from its family base. */
    internal fun genericParams(row: MotionRow): Pair<Map<String, Any?>, Map<String, Any?>> {
        val all = LinkedHashMap<String, Any?>()
        val distinct = LinkedHashMap<String, Any?>()
        row.gripWidth?.lowercase()?.let { all["grip"] = it; if (it != "shoulder") distinct["grip"] = it }
        row.gripType?.lowercase()?.let { all["gripType"] = it }
        row.stance?.lowercase()?.let { all["stance"] = it; if (it !in setOf("hip", "shoulder")) distinct["stance"] = it }
        row.incline?.let { all["incline"] = it.toFloat(); if (it != 0) distinct["incline"] = it.toFloat() }
        val side = when (row.laterality) {
            "UNILATERAL" -> "one"
            "ALTERNATING" -> "alternate"
            else -> "both"
        }
        all["side"] = side
        if (side != "both") distinct["side"] = side
        return all to distinct
    }

    private fun muscles(row: MotionRow) =
        if (row.primaryMuscle.isBlank()) {
            null to null
        } else {
            val (p, s) = MuscleMapCalculator.exerciseRegions(row.primaryMuscle, row.secondaryMuscles, row.muscleGroupCode)
            (p.takeIf { it.isNotEmpty() }) to (if (p.isEmpty()) null else s)
        }
}
