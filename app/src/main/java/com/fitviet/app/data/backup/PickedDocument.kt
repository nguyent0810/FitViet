package com.fitviet.app.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** The document an export writes to. The user may have picked an existing file to overwrite, so it
 * can already hold something worth keeping, such as last week's backup. */
interface PickedDocument {
    fun isEmpty(): Boolean

    /** Opens the document for writing. Whatever it held is gone once this returns. */
    fun openForReplace(): OutputStream

    fun delete()
}

/**
 * Replaces the document's content with what [prepare] writes to [temp].
 *
 * Everything that can fail on the app's side happens in [prepare], before the document is touched,
 * so a file picked for overwriting survives it. On failure the document is deleted only when it holds
 * nothing useful: still empty (the picker just created it) or partly overwritten.
 */
internal inline fun PickedDocument.replaceWith(temp: File, prepare: (File) -> Unit) {
    var overwritten = false
    try {
        prepare(temp)
        openForReplace().use { output ->
            overwritten = true
            temp.inputStream().use { it.copyTo(output) }
        }
    } catch (e: Throwable) {
        if (overwritten || isEmpty()) delete()
        throw e
    } finally {
        temp.delete()
    }
}

/** [PickedDocument] for a Storage Access Framework [uri]. */
class SafDocument(private val context: Context, private val uri: Uri) : PickedDocument {
    /** False when it can't be told: better to leave an empty file behind than to delete a full one. */
    override fun isEmpty(): Boolean = try {
        context.contentResolver.openInputStream(uri)?.use { it.read() == -1 } ?: false
    } catch (e: Exception) {
        Log.w(TAG, "Could not check the picked document", e)
        false
    }

    // "wt": plain "w" does not shorten a longer existing file on every provider.
    override fun openForReplace(): OutputStream =
        context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Provider returned no output stream")

    override fun delete() {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (e: Exception) {
            Log.w(TAG, "Could not remove the incomplete document", e)
        }
    }

    private companion object {
        const val TAG = "SafDocument"
    }
}
