package com.fitviet.app.data.photos

/** File side of progress photos, behind an interface so the repository's lifecycle rules (file first,
 * row second; row gone before file) are testable with a fake. Importing is not part of it: that
 * needs a content Uri, so callers pass it to the repository as a lambda. */
interface PhotoFileStore {
    suspend fun delete(relativePath: String)

    suspend fun deleteAll()

    suspend fun listFileNames(): List<String>

    suspend fun deleteFileNames(names: Collection<String>)
}
