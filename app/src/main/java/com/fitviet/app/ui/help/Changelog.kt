package com.fitviet.app.ui.help

import org.json.JSONObject

/**
 * W3-E — "Có gì mới": the release notes in `assets/help/changelog_<lang>.json`, newest first.
 *
 * A release's [Release.id] is a plain counter that only goes up. It is what the one-time sheet
 * remembers (not versionName/versionCode: CI sets the version code, and a patch release with no new
 * notes must not show the sheet again).
 */
data class Changelog(val releases: List<Release>) {
    val latest: Release? get() = releases.maxByOrNull { it.id }

    companion object {
        val EMPTY = Changelog(emptyList())

        /** Throws [org.json.JSONException] on malformed JSON. Releases come out newest first. */
        fun parse(json: String): Changelog {
            val releases = JSONObject(json).getJSONArray("releases").objects().map { r ->
                Release(
                    id = r.getInt("id"),
                    label = r.getString("label"),
                    date = r.optString("date"),
                    title = r.getString("title"),
                    summary = r.optString("summary"),
                    highlights = r.optJSONArray("highlights")?.objects().orEmpty().map { h ->
                        Highlight(
                            icon = h.optString("icon"),
                            title = h.getString("title"),
                            body = h.getString("body"),
                            link = if (h.isNull("link")) null else h.optString("link").let(HelpLink::fromKey),
                        )
                    },
                    groups = r.optJSONArray("groups")?.objects().orEmpty().map { g ->
                        ChangeGroup(title = g.getString("title"), items = g.getJSONArray("items").strings())
                    },
                )
            }
            return Changelog(releases.sortedByDescending { it.id })
        }
    }
}

data class Release(
    val id: Int,
    /** Short name shown as a chip, e.g. "Tháng 12/2026". */
    val label: String,
    /** ISO date, informational. */
    val date: String,
    val title: String,
    val summary: String,
    /** The few headline changes; the sheet shows the first [WhatsNewPolicy.MAX_HIGHLIGHTS]. */
    val highlights: List<Highlight>,
    val groups: List<ChangeGroup>,
)

data class Highlight(val icon: String, val title: String, val body: String, val link: HelpLink?)

data class ChangeGroup(val title: String, val items: List<String>)
