package com.fitviet.app.ui.help

import com.fitviet.app.util.VietnameseText

/** One search result: the article, why it ranked, and a sentence of its body to show under it. */
data class HelpHit(val article: HelpArticle, val score: Int, val snippet: String?)

/**
 * W3-E — accent-insensitive search over the help articles ("sao luu" finds "Sao lưu", "1rm" finds
 * "1RM"). Every query word must occur somewhere in the article (title, keywords, category or body);
 * a word counts when an article word starts with it, so "khoi" matches "khởi động" while typing.
 * Ranking: title hits weigh most, then keywords, then category, then body; the whole query found in
 * the title adds a bonus. Ties keep the file order, which puts the more basic article first.
 */
class HelpSearch(private val content: HelpContent) {

    private class Indexed(
        val article: HelpArticle,
        val order: Int,
        val title: List<String>,
        val titleText: String,
        val keywords: List<String>,
        val category: List<String>,
        val body: List<String>,
        val sentences: List<Pair<String, List<String>>>,
    )

    private val index: List<Indexed> = content.articles.mapIndexed { i, article ->
        val plain = HelpMarkdown.plainText(article.body)
        Indexed(
            article = article,
            order = i,
            title = words(article.title),
            titleText = normalize(article.title),
            keywords = article.keywords.flatMap(::words),
            category = words(content.category(article.categoryId)?.title.orEmpty()),
            body = words(plain),
            sentences = SENTENCE_END.split(plain).map { it.trim() }.filter { it.isNotEmpty() }.map { it to words(it) },
        )
    }

    fun search(query: String, limit: Int = MAX_RESULTS): List<HelpHit> {
        val terms = words(query).distinct()
        if (terms.isEmpty()) return emptyList()
        val phrase = normalize(query)
        return index.mapNotNull { item ->
            var score = 0
            for (term in terms) {
                val termScore = TITLE_WEIGHT * item.title.count { it.startsWith(term) } +
                    KEYWORD_WEIGHT * item.keywords.count { it.startsWith(term) } +
                    CATEGORY_WEIGHT * item.category.count { it.startsWith(term) } +
                    item.body.count { it.startsWith(term) }.coerceAtMost(BODY_CAP)
                if (termScore == 0) return@mapNotNull null
                score += termScore
            }
            if (terms.size > 1 && item.titleText.contains(phrase)) score += PHRASE_BONUS
            Triple(item, score, snippetFor(item, terms))
        }
            .sortedWith(compareByDescending<Triple<Indexed, Int, String?>> { it.second }.thenBy { it.first.order })
            .take(limit)
            .map { (item, score, snippet) -> HelpHit(item.article, score, snippet) }
    }

    /** The first body sentence holding the most query words, or null if only the title matched. */
    private fun snippetFor(item: Indexed, terms: List<String>): String? =
        item.sentences
            .map { (text, sentenceWords) -> text to terms.count { term -> sentenceWords.any { it.startsWith(term) } } }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first
            ?.let { if (it.length > SNIPPET_MAX) it.take(SNIPPET_MAX).substringBeforeLast(' ') + "…" else it }

    companion object {
        const val MAX_RESULTS = 30
        private const val TITLE_WEIGHT = 8
        private const val KEYWORD_WEIGHT = 5
        private const val CATEGORY_WEIGHT = 2
        private const val BODY_CAP = 3
        private const val PHRASE_BONUS = 10
        private const val SNIPPET_MAX = 140
        private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
        private val SENTENCE_END = Regex("(?<=[.!?])\\s+|\\n+")

        internal fun normalize(text: String): String = VietnameseText.normalize(text).replace(NON_WORD, " ").trim()
        internal fun words(text: String): List<String> = normalize(text).split(' ').filter { it.isNotEmpty() }
    }
}
