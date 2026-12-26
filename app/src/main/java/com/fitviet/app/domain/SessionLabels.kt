package com.fitviet.app.domain

/** The session names [MonthlyPlanGenerator] and the built-in programs write into the database. */
enum class SessionLabelKey(val stored: String) {
    PUSH("Push"),
    PULL("Pull"),
    LEGS("Legs"),
    UPPER("Upper"),
    LOWER("Lower"),
    FULL_BODY("Full Body"),
    UPPER_BODY("Upper Body"),
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    ARMS("Arms"),
    POWER_UPPER("Power Upper"),
    POWER_LOWER("Power Lower"),
    HYPERTROPHY_UPPER("Hypertrophy Upper"),
    HYPERTROPHY_LOWER("Hypertrophy Lower"),
    GLUTES_HAMSTRINGS("Glutes & Hamstrings"),
    GLUTES_QUADS("Glutes & Quads"),
    GLUTES_CORE("Glutes & Core"),
    CIRCUIT("Circuit"),
}

/** A recognised stored label: the key plus an optional rotation letter ("Upper A" → UPPER, "A"). */
data class SessionLabel(val key: SessionLabelKey, val variant: String?)

/**
 * W1-F — reads the English session names stored in `monthly_plan_days.sessionType` (and copied
 * into `workout_sessions.dayLabel`) so the UI can show them in the user's language at display time.
 * Nothing stored changes: plans generated before this, on any device, display localized too.
 * Anything it doesn't recognise (a custom split's own day names, Vietnamese seed names) is shown
 * as written.
 */
object SessionLabels {
    private val byStored: Map<String, SessionLabelKey> =
        SessionLabelKey.entries.associateBy { it.stored.lowercase() }
    private val variantSuffix = Regex("^(.+) ([A-Z])$")

    fun parse(raw: String?): SessionLabel? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        byStored[text.lowercase()]?.let { return SessionLabel(it, null) }
        val match = variantSuffix.matchEntire(text) ?: return null
        val key = byStored[match.groupValues[1].lowercase()] ?: return null
        return SessionLabel(key, match.groupValues[2])
    }
}
