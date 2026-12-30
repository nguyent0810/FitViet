package com.fitviet.app.data.backup

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PickedDocumentTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val temp: File by lazy { File(folder.root, "export.tmp") }

    /** [content] is null once deleted. */
    private class FakeDocument(
        var content: String?,
        private val failOpen: Boolean = false,
        private val failWrite: Boolean = false,
    ) : PickedDocument {
        override fun isEmpty() = content.isNullOrEmpty()

        override fun openForReplace(): OutputStream {
            if (failOpen) throw IOException("open")
            content = ""
            return object : ByteArrayOutputStream() {
                override fun write(b: ByteArray, off: Int, len: Int) {
                    if (failWrite) {
                        content = "half"
                        throw IOException("write")
                    }
                    super.write(b, off, len)
                }

                override fun close() {
                    if (!failWrite) content = toString("UTF-8")
                }
            }
        }

        override fun delete() {
            content = null
        }
    }

    @Test
    fun `replaces what the document held`() {
        val document = FakeDocument("old backup")
        document.replaceWith(temp) { it.writeText("new backup") }
        assertEquals("new backup", document.content)
        assertFalse(temp.exists())
    }

    @Test
    fun `keeps an existing file when preparing fails`() {
        val document = FakeDocument("old backup")
        assertThrows(IOException::class.java) {
            document.replaceWith(temp) {
                it.writeText("partial")
                throw IOException("database busy")
            }
        }
        assertEquals("old backup", document.content)
        assertFalse(temp.exists())
    }

    @Test
    fun `keeps an existing file when it cannot be opened`() {
        val document = FakeDocument("old backup", failOpen = true)
        assertThrows(IOException::class.java) { document.replaceWith(temp) { it.writeText("new") } }
        assertEquals("old backup", document.content)
    }

    @Test
    fun `removes the empty file the picker created when preparing fails`() {
        val document = FakeDocument("")
        assertThrows(IOException::class.java) { document.replaceWith(temp) { throw IOException("database busy") } }
        assertNull(document.content)
    }

    @Test
    fun `removes a half-written file`() {
        val document = FakeDocument("old backup", failWrite = true)
        assertThrows(IOException::class.java) { document.replaceWith(temp) { it.writeText("new") } }
        assertNull(document.content)
    }
}
