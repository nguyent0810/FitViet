package com.fitviet.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

/** Far above any real export (a full week of exercises is a few KB). */
const val MAX_PROGRAM_FILE_BYTES = 1024 * 1024

/** Everything in this stream as UTF-8 text, or null as soon as it turns out longer than [maxBytes]. */
fun InputStream.readTextUpTo(maxBytes: Int): String? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    while (true) {
        val read = read(buffer)
        if (read < 0) return out.toString(Charsets.UTF_8.name())
        if (out.size() + read > maxBytes) return null
        out.write(buffer, 0, read)
    }
}

/** A file name the receiver can recognise, without the characters file systems reject. */
fun programFileName(title: String): String =
    title.replace(Regex("""[\\/:*?"<>|\s\p{Cntrl}]+"""), " ").trim().take(60).trim().ifEmpty { "FitViet" } + ".json"

/** Writes [json] under `cacheDir/programs/` (see `file_paths.xml`) and returns a shareable URI. */
fun saveProgramForSharing(context: Context, title: String, json: String): Uri {
    val dir = File(context.cacheDir, "programs")
    check(dir.exists() || dir.mkdirs()) { "Could not create $dir" }
    val file = File(dir, programFileName(title))
    file.writeText(json)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Shares the program as a file, because a file is what the import button takes: sent as message
 * text, the receiver had no way to import it. */
fun shareProgramIntent(uri: Uri, title: String, chooserTitle: String): Intent {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(sendIntent, chooserTitle)
}
