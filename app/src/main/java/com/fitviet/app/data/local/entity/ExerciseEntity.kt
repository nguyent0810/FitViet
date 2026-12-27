package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds

/** An exercise from the library, shown on 1d and logged during the 1e workout flow. */
@Entity(
    tableName = "exercises",
    indices = [Index(value = ["uuid"], unique = true), Index(value = ["familyKey"])],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameVi: String,
    val nameEn: String,
    /** Placeholder gif filename — swapped for a real asset later (free-exercise-db / wger.de). */
    val gifAsset: String,
    val primaryMuscle: String,
    val secondaryMuscles: List<String>,
    /** Feature #9 (Gate 44) — editorial estimates of each displayed muscle's share of this
     * exercise's effort, primary muscle first then [secondaryMuscles] in order. Empty is the
     * explicit "hide the involvement card" signal (mismatch #8) for exercises where a clean
     * per-muscle split would be misleading (pure cardio, stretching, loaded carries/strongman
     * movements) — not an omission. See [com.fitviet.app.domain.MuscleInvolvement] for the
     * validation contract every non-empty list here must satisfy. */
    val involvementPercents: List<Int> = emptyList(),
    val equipment: String,
    val instructions: List<String>,
    val suggestedSetsMin: Int,
    val suggestedSetsMax: Int,
    val suggestedRepsMin: Int,
    val suggestedRepsMax: Int,
    val suggestedRestSeconds: Int,
    /** Stable classification codes ([com.fitviet.app.domain.MuscleGroup]/[com.fitviet.app.domain.MovementType]
     * `.name`), distinct from the free-text [primaryMuscle] display string above — for future
     * charts that need to group reliably regardless of locale/copy. */
    val muscleGroupCode: String,
    val movementType: String,
    /** [com.fitviet.app.domain.ExerciseDifficulty] `.name` — backs the Handbook's (Gate 25)
     * exercise-library-by-level grouping, same stable-code convention as [muscleGroupCode]. */
    val difficultyCode: String,
    /** P1-7: created by the user (not seed content). */
    val isCustom: Boolean = false,
    /** v30 — stable slug of a catalog exercise (null for custom ones). Never changes once shipped,
     * so per-exercise data that lives outside the database (animation overrides, media) can key on it. */
    val catalogKey: String? = null,
    /** v30 — [com.fitviet.app.domain.MovementPattern] `.name`, "" when unknown (custom exercises). */
    val movementPattern: String = "",
    /** v30 — [com.fitviet.app.domain.Laterality] `.name`, "" when unknown. */
    val laterality: String = "",
    /** v30 — [com.fitviet.app.domain.EquipmentType] `.name`s, main implement first, then supports
     * (bench, rack…). [equipment] stays the Vietnamese display text the plan generator matches on. */
    val equipmentCodes: List<String> = emptyList(),
    /** v30 — [com.fitviet.app.domain.BodyPosition] `.name`, "" when unknown. */
    val bodyPosition: String = "",
    /** v30 — [com.fitviet.app.domain.GripType] `.name`, null when the hands hold nothing relevant. */
    val gripType: String? = null,
    /** v30 — [com.fitviet.app.domain.GripWidth] `.name`. */
    val gripWidth: String? = null,
    /** v30 — [com.fitviet.app.domain.StanceWidth] `.name`. */
    val stanceWidth: String? = null,
    /** v30 — bench/torso angle in degrees (incline > 0, decline < 0, flat 0), null when not meaningful. */
    val inclineDeg: Int? = null,
    /** v30 — variants: every member of a family (same movement, different angle/grip/implement/
     * stance) shares this key, which is the [catalogKey] of the family's base exercise. Null for a
     * standalone exercise. History stays per row: a variant is a full exercise of its own. */
    val familyKey: String? = null,
    /** v30 — short chip label telling family members apart ("Tạ đơn", "Ghế nghiêng"…). */
    val variantLabelVi: String? = null,
    val variantLabelEn: String? = null,
    /** v30 — English instructions, same structure as [instructions] (see [com.fitviet.app.domain.ExerciseInstructions]). */
    val instructionsEn: List<String> = emptyList(),
    /** v30 — other English names (Hevy/Strong names, free-exercise-db names) for search and import matching. */
    val aliases: List<String> = emptyList(),
    /** v30 — false keeps a catalog exercise out of generated plans (niche variants, drills, stretches
     * the generator should not pick); it stays in the library. Custom exercises are always true. */
    val planEligible: Boolean = true,
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
)
