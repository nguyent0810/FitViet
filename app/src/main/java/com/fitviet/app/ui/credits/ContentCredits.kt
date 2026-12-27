package com.fitviet.app.ui.credits

/**
 * Exercise illustrations: none are bundled any more. Every exercise visual is drawn at runtime by FitViet's
 * own motion engine (ui/exercise/motion), so there is no third-party image to attribute; the credits screen
 * says so in one line. Assets under `assets/credits/` list only files that still ship (sounds).
 */
const val SOUND_CREDITS_ASSET = "credits/sounds.json"

/** R2 — the exercise dataset whose text (not images) part of the library was compiled from. */
const val FREE_EXERCISE_DB_NAME = "free-exercise-db · Unlicense"
const val FREE_EXERCISE_DB_URL = "https://github.com/yuhonas/free-exercise-db"

/** A bundled font and its licence. Font names and copyright lines are proper nouns, not translated. */
data class FontCredit(val name: String, val copyright: String, val projectUrl: String)

const val OFL_NAME = "SIL Open Font License 1.1"
const val OFL_URL = "https://openfontlicense.org/"

/** Mirrors licenses/fonts/OFL-*.txt (the full licence texts ship in the repo). */
val BUNDLED_FONTS: List<FontCredit> = listOf(
    FontCredit("Archivo", "Copyright 2020 The Archivo Project Authors", "https://github.com/Omnibus-Type/Archivo"),
    FontCredit("Bricolage Grotesque", "Copyright 2022 The Bricolage Grotesque Project Authors", "https://github.com/ateliertriay/bricolage"),
)
