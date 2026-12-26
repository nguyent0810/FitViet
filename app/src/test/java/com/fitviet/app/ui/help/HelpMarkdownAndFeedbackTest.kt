package com.fitviet.app.ui.help

import java.net.URI
import java.net.URLDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** W3-E — article markup and the prefilled GitHub issue link. */
class HelpMarkdownAndFeedbackTest {

    @Test
    fun `body lines become headings, paragraphs, bullets and steps`() {
        val blocks = HelpMarkdown.blocks(
            listOf("## Tiêu đề", "Dòng một", "dòng hai.", "", "- a", "- b", "1. bước một", "2. bước hai", "Kết.").joinToString("\n"),
        )
        assertEquals(
            listOf(
                HelpBlock.Heading("Tiêu đề"),
                HelpBlock.Paragraph("Dòng một dòng hai."),
                HelpBlock.Bullets(listOf("a", "b")),
                HelpBlock.Steps(listOf("bước một", "bước hai")),
                HelpBlock.Paragraph("Kết."),
            ),
            blocks,
        )
    }

    @Test
    fun `bold runs are split and an unmatched marker stays literal`() {
        assertEquals(
            listOf(HelpSpan("Chạm ", false), HelpSpan("Tạm nghỉ", true), HelpSpan(" ngay", false)),
            HelpMarkdown.spans("Chạm **Tạm nghỉ** ngay"),
        )
        assertEquals(listOf(HelpSpan("a ** b", false)), HelpMarkdown.spans("a ** b"))
        assertEquals("Chạm Tạm nghỉ", HelpMarkdown.plainText("Chạm **Tạm nghỉ**"))
    }

    @Test
    fun `first sentence for list rows`() {
        assertEquals("Câu một.", firstSentence("Câu một. Câu hai."))
        assertEquals("Chỉ một dòng", firstSentence("Chỉ một dòng"))
        assertEquals("62,5 kg là được.", firstSentence("62,5 kg là được. Tiếp."))
    }

    private val env = FeedbackEnvironment("0.1.0", 42L, "12", 31, "vi")
    private val labels = FeedbackLink.EnvironmentLabels("Phiên bản FitViet", "Android", "Ngôn ngữ")

    @Test
    fun `the environment footer holds the app and Android version only`() {
        assertEquals(
            "Phiên bản FitViet: 0.1.0 (42)\nAndroid: 12 (API 31)\nNgôn ngữ: vi",
            FeedbackLink.environmentLines(env, labels),
        )
    }

    @Test
    fun `the issue link targets the public repository with an encoded title and body`() {
        val body = "### Chuyện gì đã xảy ra?\n\n" + FeedbackLink.environmentLines(env, labels)
        val url = FeedbackLink.newIssueUrl("[Lỗi] Đồng hồ nghỉ & thông báo", body)
        assertTrue(url.startsWith("https://github.com/nguyent0810/FitViet/issues/new?title="))
        assertFalse("spaces must not become '+'", url.contains('+'))
        assertFalse(url.contains(' '))
        assertFalse(url.contains('\n'))
        URI(url) // a valid URI
        val query = url.substringAfter('?').split('&').associate { it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), Charsets.UTF_8) }
        assertEquals(setOf("title", "body"), query.keys)
        assertEquals("[Lỗi] Đồng hồ nghỉ & thông báo", query["title"])
        assertEquals(body, query["body"])
    }

    @Test
    fun `a plus sign in the text survives the round trip`() {
        val url = FeedbackLink.newIssueUrl("+15 giây", "a+b")
        val title = URLDecoder.decode(url.substringAfter("title=").substringBefore('&'), Charsets.UTF_8)
        assertEquals("+15 giây", title)
    }
}
