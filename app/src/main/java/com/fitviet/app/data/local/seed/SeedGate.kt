package com.fitviet.app.data.local.seed

import android.content.Context

/**
 * P1-13 start-up work: decides whether [DatabaseSeeder] has to run at this app start.
 *
 * Seeding used to run on every launch: parse the 277 KB food dataset JSON, then load every exercise,
 * food and program row to diff them against the seed lists. The result only changes when the bundled
 * content changes, which needs either a new food dataset `version` or a new app install/update.
 * So a successful seed records a stamp of both, and the next start skips everything while the stamp
 * still matches and the catalog is present.
 *
 * Things that must force a re-seed and how they are covered:
 * - new food dataset: its `version` is in the stamp (bump `version` in vn_foods.json when editing it);
 * - new seed exercises/programs/recipes in code: shipped by an app update, and the package's
 *   `lastUpdateTime` is in the stamp (also covers reinstalling a debug build);
 * - a seeding logic change that must re-run on unchanged content: bump [SEED_REVISION];
 * - a restored backup: FitVietDatabase clears the stamp when it swaps the restored file in;
 * - an empty or wiped database (cloud restore copies preferences but not the database, which the
 *   stamp file is excluded from anyway): `catalogPresent` is false.
 */
object SeedGate {
    /** Bump to make every install seed once more on its next start. */
    // 2: R2 exercise catalog (taxonomy + refresh of seed rows).
    // 3: controlled renames by former name (CatalogSync).
    const val SEED_REVISION = 3

    /** How much of the food dataset is read to find its `version` (it is the first key). */
    const val DATASET_HEADER_CHARS = 512

    private val VERSION_KEY = Regex("\"version\"\\s*:\\s*(\\d+)")

    fun stamp(datasetVersion: Int?, appUpdateTime: Long): String =
        "r$SEED_REVISION;foods=${datasetVersion ?: "none"};app=$appUpdateTime"

    fun shouldSeed(storedStamp: String?, currentStamp: String, catalogPresent: Boolean): Boolean =
        !catalogPresent || storedStamp != currentStamp

    /** The dataset `version` from the start of the JSON, without parsing the whole file. */
    fun peekDatasetVersion(header: String?): Int? =
        header?.let { VERSION_KEY.find(it)?.groupValues?.get(1)?.toIntOrNull() }
}

/** Where the last successful seed's stamp is kept. An interface so the gate is testable without Android. */
interface SeedStampStore {
    fun read(): String?
    fun write(stamp: String)
}

/** What [DatabaseSeeder.seedIfNeeded] needs to apply [SeedGate]. */
class SeedGateInput(
    val store: SeedStampStore,
    /** Start of the bundled food dataset ([SeedGate.DATASET_HEADER_CHARS] chars), or null. */
    val datasetHeader: () -> String?,
    /** `PackageInfo.lastUpdateTime` of the installed app. */
    val appUpdateTime: Long,
)

/** `seed_state.xml`. Excluded from cloud backup (see res/xml*): it describes this device's database. */
class SharedPreferencesSeedStampStore(context: Context) : SeedStampStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(KEY_STAMP, null)

    override fun write(stamp: String) {
        prefs.edit().putString(KEY_STAMP, stamp).apply()
    }

    companion object {
        const val PREFS_NAME = "seed_state"
        private const val KEY_STAMP = "catalog_stamp"

        /** Forces a full seed on the next start (after a backup restore replaced the database). */
        fun clear(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }
}
