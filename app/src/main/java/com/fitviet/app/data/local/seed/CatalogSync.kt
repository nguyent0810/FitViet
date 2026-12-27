package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity

/**
 * R2 — what [DatabaseSeeder] writes to bring the `exercises` table in step with the bundled catalog,
 * worked out without touching the database so the rules can be tested on plain JVM.
 *
 * Every catalog row is matched to at most one existing seed row, in this order:
 *  1. the same [ExerciseEntity.catalogKey] (installs seeded since v30);
 *  2. the same `nameVi` (rows seeded before v30 carry no key until this sync stamps it);
 *  3. one of the row's former names (a controlled rename, see [SeedExerciseNames.FORMER_NAMES] and
 *     the catalog's `formerVi`), so a renamed exercise keeps its row — id, uuid, history — on an
 *     install seeded under the old name, whether that install predates v30 or not.
 * A name match never claims a row that already belongs to another catalog key.
 *
 * Unmatched catalog rows are inserted. A matched row is rewritten only when something differs:
 * its catalog-owned content when [plan]'s `refreshContent` is set (see [withCatalogContent]), and
 * its `nameVi` when the row still has a former name of that exercise. Custom exercises are never
 * matched, renamed or rewritten, and a row's identity and `updatedAt` never change here.
 */
internal object CatalogSync {

    data class Plan(val inserts: List<ExerciseEntity>, val updates: List<ExerciseEntity>) {
        val isEmpty: Boolean get() = inserts.isEmpty() && updates.isEmpty()
    }

    fun plan(
        existing: List<ExerciseEntity>,
        catalog: List<ExerciseEntity>,
        formerNames: Map<String, Collection<String>>,
        refreshContent: Boolean,
    ): Plan {
        val seeded = existing.filterNot { it.isCustom }
        val byKey = seeded.filter { it.catalogKey != null }.associateBy { it.catalogKey }
        // First row wins when an old install somehow holds two rows with one name.
        val byName = seeded.groupBy { it.nameVi }.mapValues { it.value.first() }
        val claimed = HashSet<Long>()
        val matches = arrayOfNulls<ExerciseEntity>(catalog.size)

        fun claim(index: Int, candidate: ExerciseEntity?) {
            if (candidate == null || matches[index] != null) return
            val row = catalog[index]
            val compatible = candidate.catalogKey == null || row.catalogKey == null || candidate.catalogKey == row.catalogKey
            if (compatible && claimed.add(candidate.id)) matches[index] = candidate
        }
        catalog.forEachIndexed { i, row -> claim(i, row.catalogKey?.let { byKey[it] }) }
        catalog.forEachIndexed { i, row -> claim(i, byName[row.nameVi]) }
        catalog.forEachIndexed { i, row ->
            formerNames[row.nameVi].orEmpty().forEach { name -> claim(i, byName[name]) }
        }

        val inserts = ArrayList<ExerciseEntity>()
        val updates = ArrayList<ExerciseEntity>()
        catalog.forEachIndexed { i, seed ->
            val current = matches[i]
            if (current == null) {
                inserts += seed
                return@forEachIndexed
            }
            var next = current
            if (refreshContent && !sameCatalogContent(current, seed)) next = withCatalogContent(current, seed)
            if (current.nameVi != seed.nameVi && current.nameVi in formerNames[seed.nameVi].orEmpty()) next = next.copy(nameVi = seed.nameVi)
            if (next != current) updates += next
        }
        return Plan(inserts, updates)
    }

    /** [SeedExerciseNames.FORMER_NAMES] merged with the catalog's own `formerVi` lists. */
    fun formerNames(catalog: ExerciseCatalog?): Map<String, List<String>> {
        val merged = LinkedHashMap<String, MutableList<String>>()
        (SeedExerciseNames.FORMER_NAMES.entries + catalog?.formerNames?.entries.orEmpty()).forEach { (current, former) ->
            val list = merged.getOrPut(current) { ArrayList() }
            former.filterTo(list) { it !in list }
        }
        return merged
    }
}
