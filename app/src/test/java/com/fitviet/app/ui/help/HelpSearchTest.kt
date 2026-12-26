package com.fitviet.app.ui.help

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W3-E — help search: accent-insensitive, prefix matching, every word required, title first. */
class HelpSearchTest {

    private val vi = HelpSearch(HelpContentParser.parse(File("src/main/assets/help/help_vi.json").readText()))
    private val en = HelpSearch(HelpContentParser.parse(File("src/main/assets/help/help_en.json").readText()))

    private fun HelpSearch.topIds(query: String, n: Int = 3) = search(query).take(n).map { it.article.id }

    @Test
    fun `typing without accents finds the Vietnamese article`() {
        assertEquals("streak-pause", vi.topIds("tam nghi").first())
        assertTrue(vi.topIds("sao luu").contains("data-backup"))
        assertEquals(vi.search("sao lưu").map { it.article.id }, vi.search("sao luu").map { it.article.id })
    }

    @Test
    fun `case and punctuation do not matter`() {
        assertEquals("progress-1rm", vi.topIds("1RM").first())
        assertEquals("progress-1rm", vi.topIds("  1rm?? ").first())
    }

    @Test
    fun `a word matches while it is still being typed`() {
        assertTrue(vi.topIds("khoi dong", 5).contains("workout-warmup-plates"))
        assertTrue(vi.topIds("khoi", 10).contains("workout-warmup-plates"))
    }

    @Test
    fun `every query word must occur in the article`() {
        val hits = vi.search("hevy strong")
        assertTrue(hits.isNotEmpty())
        hits.forEach { hit ->
            val text = HelpSearch.normalize(hit.article.title + " " + hit.article.keywords.joinToString(" ") + " " + hit.article.body)
            assertTrue(hit.article.id, text.contains("hevy") && text.contains("strong"))
        }
        assertEquals("data-import", hits.first().article.id)
    }

    @Test
    fun `nonsense and blank queries return nothing`() {
        assertTrue(vi.search("zzqxw").isEmpty())
        assertTrue(vi.search("").isEmpty())
        assertTrue(vi.search("   ").isEmpty())
        assertTrue(vi.search("?!").isEmpty())
    }

    @Test
    fun `common questions land on the right article`() {
        assertEquals("data-new-phone", vi.topIds("doi may").first())
        assertTrue(vi.topIds("chuoi tuan").contains("streak-week"))
        assertTrue(vi.topIds("calo").contains("nutrition-targets"))
        assertTrue(vi.topIds("superset").contains("workout-superset"))
        assertTrue(vi.topIds("widget").contains("start-widgets"))
        assertTrue(vi.topIds("health connect").contains("data-health-connect"))
        assertTrue(vi.topIds("csv").contains("data-csv"))
    }

    @Test
    fun `English content is searchable too`() {
        assertEquals("streak-pause", en.topIds("pause").first())
        assertTrue(en.topIds("backup").contains("data-backup"))
        assertTrue(en.topIds("new phone").contains("data-new-phone"))
    }

    @Test
    fun `a title hit outranks a body-only hit`() {
        val content = HelpContent(
            categories = listOf(HelpCategory("c", "Chủ đề", "", "")),
            articles = listOf(
                HelpArticle("body", "c", "Một bài khác", emptyList(), "Ở đây có nhắc tới bánh tạ một lần.", emptyList()),
                HelpArticle("title", "c", "Bánh tạ", emptyList(), "Nội dung.", emptyList()),
            ),
        )
        assertEquals(listOf("title", "body"), HelpSearch(content).search("banh ta").map { it.article.id })
    }

    @Test
    fun `ties keep file order`() {
        val content = HelpContent(
            categories = listOf(HelpCategory("c", "C", "", "")),
            articles = listOf(
                HelpArticle("a", "c", "Chuỗi", emptyList(), "", emptyList()),
                HelpArticle("b", "c", "Chuỗi", emptyList(), "", emptyList()),
            ),
        )
        assertEquals(listOf("a", "b"), HelpSearch(content).search("chuoi").map { it.article.id })
    }

    @Test
    fun `the snippet is a body sentence holding the query`() {
        val snippet = vi.search("epley").first().snippet
        assertNotNull(snippet)
        assertTrue(snippet!!, HelpSearch.normalize(snippet).contains("epley"))
    }

    @Test
    fun `results are capped`() {
        assertTrue(vi.search("a").size <= HelpSearch.MAX_RESULTS)
    }
}
