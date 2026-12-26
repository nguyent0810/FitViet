package com.fitviet.app.ui.help

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W3-E — the bundled help and changelog files: they parse, the two languages agree, links exist. */
class HelpContentAssetsTest {

    private fun read(name: String) = File("src/main/assets/help/$name").readText()

    private val viJson = read("help_vi.json")
    private val enJson = read("help_en.json")
    private val vi = HelpContentParser.parse(viJson)
    private val en = HelpContentParser.parse(enJson)
    private val changelogVi = Changelog.parse(read("changelog_vi.json"))
    private val changelogEn = Changelog.parse(read("changelog_en.json"))

    @Test
    fun `both languages have the same topics and articles in the same order`() {
        assertEquals(vi.categories.map { it.id }, en.categories.map { it.id })
        assertEquals(vi.categories.map { it.icon }, en.categories.map { it.icon })
        assertEquals(vi.articles.map { it.id }, en.articles.map { it.id })
        assertEquals(vi.articles.map { it.categoryId }, en.articles.map { it.categoryId })
        assertEquals(vi.articles.map { it.links }, en.articles.map { it.links })
        assertEquals(vi.popularIds, en.popularIds)
    }

    @Test
    fun `nothing was dropped while parsing`() {
        // An article with an unknown category or link key would be silently dropped by the parser.
        assertEquals(Regex("\"category\"\\s*:").findAll(viJson).count(), vi.articles.size)
        val rawKeys = HelpContentParser.rawLinkKeys(viJson) + HelpContentParser.rawLinkKeys(enJson)
        rawKeys.forEach { assertNotNull("unknown link key '$it'", HelpLink.fromKey(it)) }
    }

    @Test
    fun `ids are unique and every topic has articles`() {
        listOf(vi, en).forEach { content ->
            assertEquals(content.articles.size, content.articles.map { it.id }.toSet().size)
            assertEquals(content.categories.size, content.categories.map { it.id }.toSet().size)
            content.categories.forEach { assertTrue(it.id, content.articlesIn(it.id).isNotEmpty()) }
            assertEquals(content.popularIds.size, content.popular.size)
        }
    }

    @Test
    fun `every article is complete and its markup is balanced`() {
        listOf(vi, en).forEach { content ->
            content.articles.forEach { a ->
                assertTrue(a.id, a.title.isNotBlank() && a.body.isNotBlank())
                assertTrue("${a.id} needs keywords", a.keywords.isNotEmpty())
                assertTrue("${a.id} has unbalanced **", a.body.lines().all { Regex("\\*\\*").findAll(it).count() % 2 == 0 })
                assertTrue("${a.id} renders nothing", HelpMarkdown.blocks(a.body).isNotEmpty())
                assertTrue("${a.id} links to too many screens", a.links.size <= 2)
            }
            content.categories.forEach { assertTrue(it.id, helpIconKnown(it.icon)) }
        }
    }

    @Test
    fun `the help covers every feature area on master`() {
        // One article per feature the help center promises to explain (W3-E brief).
        val required = listOf(
            "start-setup", "start-shortcuts", "workout-start", "workout-logging", "workout-rest", "workout-live", "workout-warmup-plates",
            "workout-superset", "workout-free-backdated", "workout-templates", "plan-monthly", "plan-programs",
            "library-browse", "library-custom", "nutrition-log", "nutrition-targets", "progress-hub", "progress-1rm",
            "progress-body", "streak-week", "streak-pause", "motivation-achievements", "motivation-recaps",
            "motivation-share", "start-widgets", "data-backup", "data-new-phone", "data-csv", "data-import",
            "data-health-connect", "data-crash", "data-privacy", "start-display",
        )
        required.forEach { assertNotNull("missing article $it", vi.article(it)) }
    }

    @Test
    fun `the Vietnamese help has no English-only session names`() {
        // Owner decision: Vietnamese gym words first ("Thân trên A", not "Upper A").
        listOf("Upper A", "Lower A", "plan tháng", "Tạo plan").forEach { word ->
            assertFalse(word, viJson.contains(word))
        }
    }

    @Test
    fun `both changelogs list the same releases, newest first`() {
        assertEquals(changelogVi.releases.map { it.id }, changelogEn.releases.map { it.id })
        assertEquals(changelogVi.releases.map { it.id }.sortedDescending(), changelogVi.releases.map { it.id })
        assertEquals(changelogVi.releases.map { it.highlights.size }, changelogEn.releases.map { it.highlights.size })
        assertEquals(changelogVi.releases.map { r -> r.highlights.map { it.link } }, changelogEn.releases.map { r -> r.highlights.map { it.link } })
        assertEquals(changelogVi.releases.map { r -> r.groups.map { it.items.size } }, changelogEn.releases.map { r -> r.groups.map { it.items.size } })
    }

    @Test
    fun `the latest release has enough highlights for the sheet`() {
        listOf(changelogVi, changelogEn).forEach { log ->
            val latest = log.latest!!
            assertEquals(log.releases.first(), latest)
            assertTrue(latest.highlights.size >= WhatsNewPolicy.MAX_HIGHLIGHTS)
            latest.highlights.forEach { assertTrue(it.title, it.title.isNotBlank() && it.body.isNotBlank() && helpIconKnown(it.icon)) }
            assertEquals(log.releases.size, log.releases.map { it.id }.toSet().size)
            assertTrue(log.releases.all { it.id > 0 })
        }
    }

    @Test
    fun `changelog link keys all resolve`() {
        listOf("changelog_vi.json", "changelog_en.json").forEach { name ->
            Regex("\"link\"\\s*:\\s*\"([^\"]+)\"").findAll(read(name)).forEach { m ->
                assertNotNull("unknown link '${m.groupValues[1]}' in $name", HelpLink.fromKey(m.groupValues[1]))
            }
        }
    }

    @Test
    fun `link keys and routes are unique`() {
        assertEquals(HelpLink.entries.size, HelpLink.entries.map { it.key }.toSet().size)
        assertEquals(HelpLink.entries.size, HelpLink.entries.map { it.route }.toSet().size)
        assertEquals("workout?mode=hub", HelpLink.WORKOUT_HUB.route)
    }

    private fun helpIconKnown(key: String) = key in setOf(
        "play", "barbell", "plan", "muscle", "nutrition", "progress", "flame", "shield", "trophy", "bell", "timer",
        "calendar", "spark", "camera", "heart", "scale", "template", "repeat", "bolt", "comment",
    )
}
