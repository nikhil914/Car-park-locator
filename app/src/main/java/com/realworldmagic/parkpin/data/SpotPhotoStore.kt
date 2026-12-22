package com.realworldmagic.parkpin.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Deletes spot photos from the app-private photos folder once no spot uses them. */
class SpotPhotoStore(private val dir: File) {

    /** [photoUri] is the FileProvider URI (or file path) stored on the spot. */
    suspend fun delete(photoUri: String?) {
        // The last path segment is the file name in both forms; only files inside [dir] are touched.
        val name = photoUri?.let { Uri.parse(it).lastPathSegment }?.let { File(it).name }
        if (name.isNullOrEmpty()) return
        withContext(Dispatchers.IO) {
            File(dir, name).takeIf { it.isFile }?.delete()
        }
    }

    suspend fun deleteAll() {
        withContext(Dispatchers.IO) {
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    companion object {
        const val DIR_NAME = "photos"
    }
}
