package com.fitviet.app.ui.share

import org.junit.Assert.assertTrue
import org.junit.Test

/** Plan W1-A: the smallest text on a 1080-px card is at least 28 px. The card is drawn at density 1,
 * so a style's sp value is its pixel size. */
class ShareCardTypeTest {
    @Test
    fun `every card text style is at least 28 px`() {
        val styles = ShareCardType::class.java.declaredMethods
            .filter { it.name.startsWith("get") && it.returnType == androidx.compose.ui.text.TextStyle::class.java && it.parameterCount == 0 }
        assertTrue("found no styles", styles.size >= 10)
        styles.forEach { getter ->
            val style = getter.invoke(ShareCardType) as androidx.compose.ui.text.TextStyle
            assertTrue("${getter.name} is ${style.fontSize}", style.fontSize.value >= ShareCardType.MIN_PX)
        }
    }

    @Test
    fun `multi-line text styles leave room for stacked Vietnamese marks`() {
        listOf(ShareCardType.title, ShareCardType.titleCompact, ShareCardType.label, ShareCardType.prName, ShareCardType.statLabel).forEach { style ->
            assertTrue("${style.fontSize} / ${style.lineHeight}", style.lineHeight.value >= style.fontSize.value * 1.2f)
        }
    }
}
