package com.fitviet.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.domain.ProgramFileContent
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.ProgramTransfer
import com.fitviet.app.domain.ProgramTransferData
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/** Far above any real export (a full week of exercises is a few KB). */
const val MAX_PROGRAM_FILE_BYTES = 1024 * 1024

/** W2-I — the extension exported program files carry, so Zalo/Files show them as FitViet files and
 * the intent filter in the manifest can pick them out of generic downloads. */
const val PROGRAM_FILE_EXTENSION = ".fitviet.json"

/** W2-I — the outcome of reading a program file someone sent, before anything is imported. */
sealed interface ProgramFileReadResult {
    data class Ready(val data: ProgramTransferData) : ProgramFileReadResult

    /** Larger than [MAX_PROGRAM_FILE_BYTES]: never read into memory. */
    data object TooLarge : ProgramFileReadResult

    /** The file could not be opened (revoked permission, deleted, I/O error). */
    data object Unreadable : ProgramFileReadResult

    /** Not a FitViet program, or a damaged one. */
    data object Invalid : ProgramFileReadResult

    /** Made by a newer FitViet: the user needs to update before importing. */
    data class NewerVersion(val version: Int) : ProgramFileReadResult
}

/** W2-I — reads and checks a program file. [open] returns null when the file can't be opened.
 * Pure apart from the stream, so every outcome is unit-tested. */
fun readProgramFile(maxBytes: Int = MAX_PROGRAM_FILE_BYTES, open: () -> InputStream?): ProgramFileReadResult {
    val text = try {
        val stream = open() ?: return ProgramFileReadResult.Unreadable
        stream.use { it.readTextUpTo(maxBytes) } ?: return ProgramFileReadResult.TooLarge
    } catch (e: IOException) {
        return ProgramFileReadResult.Unreadable
    } catch (e: SecurityException) {
        return ProgramFileReadResult.Unreadable
    }
    return when (val content = ProgramTransfer.inspect(text)) {
        is ProgramFileContent.Valid -> ProgramFileReadResult.Ready(content.data)
        is ProgramFileContent.NewerVersion -> ProgramFileReadResult.NewerVersion(content.version)
        ProgramFileContent.Invalid -> ProgramFileReadResult.Invalid
    }
}

/**
 * W2-I — the program in [existing] that [data] would duplicate, if any: the same built-in program
 * (by preset key, from the file or from its storage title), or a program with the same title
 * (case and accents ignored) and the same number of sessions per week.
 */
fun findDuplicateProgram(data: ProgramTransferData, existing: List<ProgramEntity>): ProgramEntity? {
    val fileKey = data.presetKey ?: ProgramPresets.forTitle(data.titleVi)?.key
    if (fileKey != null) {
        existing.firstOrNull { ProgramPresets.keyOf(it) == fileKey }?.let { return it }
    }
    val title = VietnameseText.normalize(data.titleVi).trim()
    return existing.firstOrNull { program ->
        VietnameseText.normalize(program.titleVi).trim() == title && program.sessionsPerWeek == data.sessionsPerWeek
    }
}

/** W2-I — "Giáo án (2)", "Giáo án (3)"… the first title not already in [existingTitles]. */
fun nextCopyTitle(title: String, existingTitles: Collection<String>): String {
    val base = title.replace(Regex("""\s*\(\d+\)$"""), "").trim().ifEmpty { title }
    val taken = existingTitles.toSet()
    var n = 2
    while ("$base ($n)" in taken) n++
    return "$base ($n)"
}

/** W2-I — the program file an outside app handed us: the data of an ACTION_VIEW (Zalo, Files,
 * Gmail "Open with") or the stream of an ACTION_SEND ("Share to FitViet"). Null for any other
 * intent, including the launcher's. */
fun programFileUri(intent: Intent?): Uri? {
    intent ?: return null
    return when (intent.action) {
        Intent.ACTION_VIEW -> intent.data?.takeIf { it.scheme == "content" || it.scheme == "file" }
        Intent.ACTION_SEND -> {
            @Suppress("DEPRECATION")
            (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)?.takeIf { it.scheme == "content" }
        }
        else -> null
    }
}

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
    title.replace(Regex("""[\\/:*?"<>|\s\p{Cntrl}]+"""), " ").trim().take(60).trim().ifEmpty { "FitViet" } + PROGRAM_FILE_EXTENSION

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
