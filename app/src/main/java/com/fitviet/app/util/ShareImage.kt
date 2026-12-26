package com.fitviet.app.util

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Gate D3 — saves [bitmap] as a PNG under `cacheDir/images/` (matches `file_paths.xml`'s
 * `<cache-path name="images" path="images/" />` entry) and returns a `content://` URI for it via
 * [FileProvider] — a raw `file://` URI can't be granted to another app's share target since
 * Android 7 (`FileUriExposedException`). Overwrites the same filename each call rather than
 * accumulating one file per share (this is a throwaway export, not something the user manages).
 */
fun saveBitmapForSharing(context: Context, bitmap: Bitmap, fileName: String): Uri {
    val imagesDir = File(context.cacheDir, "images")
    check(imagesDir.exists() || imagesDir.mkdirs()) { "Could not create $imagesDir" }
    val file = File(imagesDir, fileName)
    FileOutputStream(file).use { out -> check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compression failed" } }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/**
 * The image counterpart of [shareProgramIntent]. W1-A: the image is also set as the intent's
 * [ClipData], which is what lets the Android 10+ share sheet show a thumbnail of it, and grants the
 * read permission through the chooser.
 */
fun shareImageIntent(imageUri: Uri, chooserTitle: String): Intent {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        clipData = ClipData.newRawUri(null, imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(sendIntent, chooserTitle)
}

/** Saving to the gallery needs no permission from Android 10 (API 29). Below that the app offers
 * share only (the share sheet still has "save to Photos/Drive"), so it never asks for storage. */
val canSaveToGallery: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

/** Album the saved cards go to, under Pictures/. */
const val GALLERY_ALBUM = "FitViet"

/**
 * W1-A — writes [bitmap] as a PNG into `Pictures/FitViet` through MediaStore (no permission on API
 * 29+). The entry stays pending (hidden from other apps) until the bytes are written, and is removed
 * again if writing fails, so the gallery never shows a broken image. Returns the new image's URI.
 */
@RequiresApi(Build.VERSION_CODES.Q)
fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Uri {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$GALLERY_ALBUM")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val uri = checkNotNull(resolver.insert(collection, values)) { "MediaStore insert failed" }
    try {
        val stream = checkNotNull(resolver.openOutputStream(uri)) { "No output stream for $uri" }
        stream.use { out -> check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compression failed" } }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
    return uri
}
