package com.fitviet.app.data.importer

import java.text.Normalizer

/** One exercise of FitViet's library as the matcher sees it. */
data class LibraryExercise(
    val id: Long,
    val nameVi: String,
    val nameEn: String,
    /** R2 — other English names of the exercise (Hevy/Strong and free-exercise-db names). */
    val aliases: List<String> = emptyList(),
)

sealed interface ExerciseMatch {
    /** Confident: same words (or a known alias), imported without asking. */
    data class Exact(val exerciseId: Long) : ExerciseMatch

    /** Probably this one; preselected but shown for the user to confirm. */
    data class Suggested(val exerciseId: Long, val score: Double) : ExerciseMatch

    data object None : ExerciseMatch
}

/**
 * W3-G — matches exercise names from Hevy/Strong ("Bench Press (Barbell)") to the library's
 * English names ("Barbell Bench Press").
 *
 * Names are compared as word sets after normalizing: lowercase, accents and punctuation dropped,
 * simple plurals folded ("Curls" = "Curl"), joined forms unified ("Pull Up" = "Pullups"). The
 * equipment in brackets is ignored when the library name names no equipment ("Leg Press (Machine)"
 * = "Leg Press"), but two different pieces of equipment never match. [ALIASES] covers names that
 * differ by more than word order; since R2 every catalog exercise also carries its own [LibraryExercise.aliases]
 * (the names Hevy/Strong and free-exercise-db use), matched like names. Anything else gets the closest name (Jaccard ≥ 0.5) as a
 * suggestion, or [ExerciseMatch.None].
 */
class ExerciseMatcher(library: List<LibraryExercise>) {
    private data class Entry(val exercise: LibraryExercise, val tokens: Set<String>, val core: Set<String>, val equipment: Set<String>)

    private fun entry(exercise: LibraryExercise, name: String): Entry {
        val tokens = tokens(name)
        return Entry(exercise, tokens, tokens - EQUIPMENT, tokens intersect EQUIPMENT)
    }

    // Custom exercises carry the user's own name in both fields; match either.
    private val nameEntries: List<Entry> = library.flatMap { exercise ->
        listOf(exercise.nameEn, exercise.nameVi).distinct().map { entry(exercise, it) }
    }
    private val aliasEntries: List<Entry> = library.flatMap { exercise ->
        exercise.aliases.filter { it.isNotBlank() }.map { entry(exercise, it) }
    }
    private val entries: List<Entry> = nameEntries + aliasEntries

    /** An exercise's own name always wins over another exercise's alias with the same words. */
    private val byKey: Map<String, LibraryExercise> =
        aliasEntries.associate { key(it.tokens) to it.exercise } + nameEntries.associate { key(it.tokens) to it.exercise }

    fun match(importedName: String): ExerciseMatch {
        val tokens = tokens(importedName)
        if (tokens.isEmpty()) return ExerciseMatch.None
        byKey[key(tokens)]?.let { return ExerciseMatch.Exact(it.id) }
        ALIASES[key(tokens)]?.let { alias -> byKey[key(tokens(alias))]?.let { return ExerciseMatch.Exact(it.id) } }

        val equipment = tokens intersect EQUIPMENT
        val core = tokens - EQUIPMENT
        // Same movement, and the library name doesn't specify equipment.
        entries.firstOrNull { it.equipment.isEmpty() && it.core == core && core.isNotEmpty() }
            ?.let { return ExerciseMatch.Exact(it.exercise.id) }

        var best: Entry? = null
        var bestScore = 0.0
        for (entry in entries) {
            if (equipment.isNotEmpty() && entry.equipment.isNotEmpty() && (equipment intersect entry.equipment).isEmpty()) continue
            val union = (core union entry.core).size
            if (union == 0) continue
            val score = (core intersect entry.core).size.toDouble() / union
            if (score > bestScore) {
                bestScore = score
                best = entry
            }
        }
        return if (best != null && bestScore >= SUGGEST_THRESHOLD) ExerciseMatch.Suggested(best.exercise.id, bestScore) else ExerciseMatch.None
    }

    companion object {
        const val SUGGEST_THRESHOLD = 0.5

        private val EQUIPMENT = setOf("barbell", "dumbbell", "cable", "machine", "smith", "kettlebell", "band", "ezbar", "bodyweight", "plate", "weighted", "assisted")
        private val STOP_WORDS = setOf("the", "a", "with", "and", "of", "on", "version", "medium")
        private val JOINED = listOf(
            "pull up" to "pullup", "push up" to "pushup", "chin up" to "chinup", "sit up" to "situp",
            "step up" to "stepup", "ez bar" to "ezbar", "t bar" to "tbar", "pull down" to "pulldown",
            "push down" to "pushdown", "skull crusher" to "skullcrusher",
        )
        private val SYNONYMS = mapOf(
            "db" to "dumbbell", "bb" to "barbell", "kb" to "kettlebell", "flye" to "fly", "bicep" to "biceps",
            "tricep" to "triceps", "ohp" to "overhead", "bodyweight" to "bodyweight", "abs" to "ab",
            "hyperextension" to "hyperextension", "skullcrushers" to "skullcrusher",
        )

        /** Hevy/Strong name (any word order) → library English name. Keys are normalized. Only used when
         * no library name or catalog alias has the same words; R2 fix: targets point at the specific
         * catalog exercise (Smith, trap bar, machine, dumbbell variants) now that the library has it, and
         * `ExerciseMatcherCatalogTest` checks every target exists. "Air Bike" needs no entry: it is the
         * fan bike's own English name. */
        internal val ALIAS_SOURCE = mapOf(
            "Lat Pulldown (Cable)" to "Wide-Grip Lat Pulldown",
            "Lat Pulldown (Machine)" to "Machine Lat Pulldown",
            "Lat Pulldown" to "Wide-Grip Lat Pulldown",
            "Overhead Press (Barbell)" to "Standing Military Press",
            "Overhead Press (Dumbbell)" to "Dumbbell Shoulder Press",
            "Seated Overhead Press (Dumbbell)" to "Dumbbell Shoulder Press",
            "Military Press (Barbell)" to "Standing Military Press",
            "Bicep Curl (Barbell)" to "Barbell Curl",
            "Incline Bench Press (Barbell)" to "Barbell Incline Bench Press - Medium Grip",
            "Incline Bench Press (Dumbbell)" to "Incline Dumbbell Press",
            "Decline Bench Press (Barbell)" to "Decline Barbell Bench Press",
            "Decline Bench Press (Dumbbell)" to "Decline Dumbbell Bench Press",
            "Chest Fly (Dumbbell)" to "Dumbbell Flyes",
            "Incline Chest Fly (Dumbbell)" to "Incline Dumbbell Flyes",
            "Chest Fly (Machine)" to "Butterfly",
            "Pec Deck (Machine)" to "Butterfly",
            "Cable Fly Crossovers" to "Cable Fly",
            "Cable Crossover" to "Cable Fly",
            "Chest Dip" to "Dips - Chest Version",
            "Triceps Dip" to "Dips - Triceps Version",
            "Bench Dip" to "Bench Dips",
            "Skullcrusher (Barbell)" to "EZ-Bar Skullcrusher",
            "Skullcrusher (EZ Bar)" to "EZ-Bar Skullcrusher",
            "Lying Triceps Extension (Barbell)" to "EZ-Bar Skullcrusher",
            "Triceps Rope Pushdown" to "Triceps Pushdown - Rope Attachment",
            "Overhead Triceps Extension (Cable)" to "Triceps Overhead Extension with Rope",
            "Triceps Kickback (Dumbbell)" to "Tricep Dumbbell Kickback",
            "EZ Bar Biceps Curl" to "EZ-Bar Curl",
            "Hammer Curl (Cable)" to "Cable Hammer Curls - Rope Attachment",
            "Bicep Curl (Cable)" to "Standing Biceps Cable Curl",
            "Bicep Curl (Machine)" to "Machine Bicep Curl",
            "Seated Cable Row - V Grip (Cable)" to "Seated Cable Rows",
            "Seated Row (Cable)" to "Seated Cable Rows",
            "Seated Row (Machine)" to "Seated Machine Row",
            "Dumbbell Row" to "One-Arm Dumbbell Row",
            "Bent Over Row (Dumbbell)" to "Bent-Over Dumbbell Row",
            "T Bar Row" to "T-Bar Row with Handle",
            "Front Squat (Barbell)" to "Front Squat (Clean Grip)",
            "Squat (Smith Machine)" to "Smith Machine Squat",
            "Hip Thrust (Barbell)" to "Barbell Hip Thrust",
            "Glute Bridge" to "Butt Lift (Bridge)",
            "Hip Abduction (Machine)" to "Thigh Abductor",
            "Hip Adduction (Machine)" to "Thigh Adductor",
            "Hip Abductor (Machine)" to "Thigh Abductor",
            "Hip Adductor (Machine)" to "Thigh Adductor",
            "Back Extension" to "Hyperextensions (Back Extensions)",
            "Back Extension (Hyperextension)" to "Hyperextensions (Back Extensions)",
            "Hyperextension" to "Hyperextensions (Back Extensions)",
            "Calf Raise (Standing)" to "Standing Calf Raises",
            "Standing Calf Raise (Machine)" to "Standing Calf Raises",
            "Seated Calf Raise (Machine)" to "Seated Calf Raise",
            "Leg Curl (Lying)" to "Lying Leg Curls",
            "Leg Curl (Seated)" to "Seated Leg Curl",
            "Lunge (Dumbbell)" to "Dumbbell Lunges",
            "Walking Lunge (Dumbbell)" to "Dumbbell Walking Lunge",
            "Lunge (Barbell)" to "Barbell Lunge",
            "Rear Delt Reverse Fly (Dumbbell)" to "Bent-Over Dumbbell Reverse Fly",
            "Rear Delt Reverse Fly (Cable)" to "Cable Rear Delt Fly",
            "Reverse Fly (Dumbbell)" to "Reverse Flyes",
            "Upright Row (Barbell)" to "Upright Barbell Row",
            "Front Raise (Dumbbell)" to "Front Dumbbell Raise",
            "Front Raise (Cable)" to "Front Cable Raise",
            "Lateral Raise (Cable)" to "Single-Arm Cable Lateral Raise",
            "Arnold Press (Dumbbell)" to "Arnold Dumbbell Press",
            "Crunch" to "Crunches",
            "Crunch (Machine)" to "Ab Crunch Machine",
            "Crunch (Cable)" to "Cable Crunch",
            "Decline Crunch" to "Decline Crunch",
            "Ab Wheel" to "Ab Roller",
            "Side Plank" to "Side Bridge",
            "Farmers Walk" to "Farmer's Walk",
            "Rack Pull" to "Rack Pulls",
            "Shrug (Barbell)" to "Barbell Shrug",
            "Shrug (Dumbbell)" to "Dumbbell Shrug",
            "Inverted Row" to "Inverted Row",
            "Close Grip Bench Press (Barbell)" to "Close-Grip Barbell Bench Press",
            "Bench Press - Close Grip (Barbell)" to "Close-Grip Barbell Bench Press",
            "Bench Press (Smith Machine)" to "Smith Machine Bench Press",
            "Chest Press (Machine)" to "Machine Bench Press",
            "Shoulder Press (Machine)" to "Machine Shoulder Press",
            "Triceps Extension (Machine)" to "Machine Triceps Extension",
            "Deadlift (Trap Bar)" to "Trap Bar Deadlift",
            "Romanian Deadlift (Dumbbell)" to "Dumbbell Romanian Deadlift",
            "Straight Leg Deadlift" to "Stiff-Leg Deadlift",
            "Jump Rope" to "Rope Jumping",
            "Assault Bike" to "Air Bike",
            "Deadlift (Kettlebell)" to "Kettlebell Deadlift",
            "Push Up (Wide)" to "Push-Up Wide",
            "Incline Push Up" to "Incline Push-Up",
        )

        private val ALIASES: Map<String, String> = ALIAS_SOURCE.mapKeys { (name, _) -> key(tokens(name)) }

        private fun key(tokens: Set<String>): String = tokens.sorted().joinToString(" ")

        /** Normalized word set of [name]; see the class doc. */
        fun tokens(name: String): Set<String> {
            var text = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
                .replace('đ', 'd').replace('Đ', 'D')
                .lowercase()
                .replace("'", "")
                .replace(Regex("[^a-z0-9]+"), " ")
                .trim()
            for ((from, to) in JOINED) text = text.replace(Regex("\\b$from\\b"), to)
            return text.split(' ')
                .filter { it.isNotEmpty() }
                .map { stem(it) }
                .map { SYNONYMS[it] ?: it }
                .filter { it !in STOP_WORDS }
                .toSet()
        }

        private fun stem(word: String): String = when {
            word.length <= 3 -> word
            word.endsWith("sses") -> word.dropLast(2)
            word.endsWith("ches") || word.endsWith("shes") -> word.dropLast(2)
            word.endsWith("ss") || word.endsWith("us") || word == "biceps" || word == "triceps" -> word
            word.endsWith("s") -> word.dropLast(1)
            else -> word
        }
    }
}
