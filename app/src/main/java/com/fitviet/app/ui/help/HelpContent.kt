package com.fitviet.app.ui.help

import org.json.JSONArray
import org.json.JSONObject

/**
 * W3-E — the in-app help center's content, read from `assets/help/help_<lang>.json`.
 *
 * The JSON is written by hand; `help_vi.json` and `help_en.json` must list the same categories,
 * articles and links (HelpContentAssetsTest). Each article body is "markdown-lite": paragraphs separated by a blank line, `- ` bullets, `1. ` steps,
 * `## ` sub-headings and `**bold**` inside a line. [HelpMarkdown] turns it into blocks.
 */
data class HelpContent(
    val categories: List<HelpCategory>,
    val articles: List<HelpArticle>,
    /** Ids of the "Hay được hỏi" articles, in display order (unknown ids are dropped). */
    val popularIds: List<String> = emptyList(),
) {
    private val articlesById = articles.associateBy { it.id }
    private val categoriesById = categories.associateBy { it.id }

    fun article(id: String): HelpArticle? = articlesById[id]
    fun category(id: String): HelpCategory? = categoriesById[id]
    val popular: List<HelpArticle> get() = popularIds.mapNotNull { articlesById[it] }

    fun articlesIn(categoryId: String): List<HelpArticle> = articles.filter { it.categoryId == categoryId }

    /** Other articles of the same category, in file order, for "Bài liên quan". */
    fun related(article: HelpArticle, limit: Int = 3): List<HelpArticle> =
        articlesIn(article.categoryId).filter { it.id != article.id }.take(limit)

    companion object {
        val EMPTY = HelpContent(emptyList(), emptyList())
    }
}

data class HelpCategory(
    val id: String,
    val title: String,
    val summary: String,
    /** Key of a [FitVietIcons] glyph, mapped in [helpIcon]. */
    val icon: String,
)

data class HelpArticle(
    val id: String,
    val categoryId: String,
    val title: String,
    val keywords: List<String>,
    val body: String,
    /** Screens this article can open ([HelpLink] keys); unknown keys are dropped when parsing. */
    val links: List<HelpLink>,
)

object HelpContentParser {

    /** Parses a help asset. Throws [org.json.JSONException] on malformed JSON; articles whose
     * category does not exist are dropped so a typo can never show an orphan. */
    fun parse(json: String): HelpContent {
        val root = JSONObject(json)
        val categories = root.getJSONArray("categories").objects().map { c ->
            HelpCategory(
                id = c.getString("id"),
                title = c.getString("title"),
                summary = c.optString("summary"),
                icon = c.optString("icon"),
            )
        }
        val categoryIds = categories.map { it.id }.toSet()
        val articles = root.getJSONArray("articles").objects().mapNotNull { a ->
            val categoryId = a.getString("category")
            if (categoryId !in categoryIds) return@mapNotNull null
            HelpArticle(
                id = a.getString("id"),
                categoryId = categoryId,
                title = a.getString("title"),
                keywords = a.optJSONArray("keywords")?.strings().orEmpty(),
                // A body is either one string or, more readable in the file, an array of lines.
                body = a.optJSONArray("body")?.strings()?.joinToString("\n") ?: a.getString("body"),
                links = a.optJSONArray("links")?.strings().orEmpty().mapNotNull(HelpLink::fromKey),
            )
        }
        val popular = root.optJSONArray("popular")?.strings().orEmpty()
        return HelpContent(categories, articles, popular)
    }

    /** Raw link keys as written in the file, for the content test (unknown keys included). */
    fun rawLinkKeys(json: String): List<String> =
        JSONObject(json).getJSONArray("articles").objects().flatMap { it.optJSONArray("links")?.strings().orEmpty() }
}

internal fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
internal fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }

/** One block of an article body. */
sealed interface HelpBlock {
    data class Heading(val text: String) : HelpBlock
    data class Paragraph(val text: String) : HelpBlock
    data class Bullets(val items: List<String>) : HelpBlock
    data class Steps(val items: List<String>) : HelpBlock
}

/** A run of text, bold or not, inside one line (`**bold**`). */
data class HelpSpan(val text: String, val bold: Boolean)

object HelpMarkdown {
    private val STEP = Regex("^\\d+\\.\\s+")

    fun blocks(body: String): List<HelpBlock> {
        val out = mutableListOf<HelpBlock>()
        val paragraph = mutableListOf<String>()
        val bullets = mutableListOf<String>()
        val steps = mutableListOf<String>()

        fun flush() {
            if (paragraph.isNotEmpty()) out += HelpBlock.Paragraph(paragraph.joinToString(" "))
            if (bullets.isNotEmpty()) out += HelpBlock.Bullets(bullets.toList())
            if (steps.isNotEmpty()) out += HelpBlock.Steps(steps.toList())
            paragraph.clear(); bullets.clear(); steps.clear()
        }

        body.lines().map { it.trim() }.forEach { line ->
            when {
                line.isEmpty() -> flush()
                line.startsWith("## ") -> { flush(); out += HelpBlock.Heading(line.removePrefix("## ").trim()) }
                line.startsWith("- ") -> {
                    if (paragraph.isNotEmpty() || steps.isNotEmpty()) flush()
                    bullets += line.removePrefix("- ").trim()
                }
                STEP.containsMatchIn(line) -> {
                    if (paragraph.isNotEmpty() || bullets.isNotEmpty()) flush()
                    steps += line.replaceFirst(STEP, "").trim()
                }
                else -> {
                    if (bullets.isNotEmpty() || steps.isNotEmpty()) flush()
                    paragraph += line
                }
            }
        }
        flush()
        return out
    }

    /** Splits `**bold**` runs. An unmatched `**` is kept as literal text. */
    fun spans(line: String): List<HelpSpan> {
        val out = mutableListOf<HelpSpan>()
        var rest = line
        while (rest.isNotEmpty()) {
            val open = rest.indexOf("**")
            val close = if (open >= 0) rest.indexOf("**", open + 2) else -1
            if (open < 0 || close < 0) {
                out += HelpSpan(rest, bold = false)
                break
            }
            if (open > 0) out += HelpSpan(rest.substring(0, open), bold = false)
            out += HelpSpan(rest.substring(open + 2, close), bold = true)
            rest = rest.substring(close + 2)
        }
        return out.filter { it.text.isNotEmpty() }
    }

    /** The body as plain text (no markers), for search and snippets. */
    fun plainText(body: String): String = blocks(body).joinToString("\n") { block ->
        when (block) {
            is HelpBlock.Heading -> block.text
            is HelpBlock.Paragraph -> block.text
            is HelpBlock.Bullets -> block.items.joinToString("\n")
            is HelpBlock.Steps -> block.items.joinToString("\n")
        }
    }.replace("**", "")
}
