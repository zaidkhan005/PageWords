package com.pagewords.app.data.scan

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Stores the page photo that the review screen works on in the app cache folder.
 * Only one scan is kept at a time: a new photo removes the old one.
 */
object ScanFiles {
    private const val SCAN_DIR = "scans"
    private const val JPEG_SUFFIX = ".jpg"

    fun scanDir(context: Context): File = File(context.cacheDir, SCAN_DIR)

    /** Creates a new empty scan file and deletes the old scan files. */
    fun newScanFile(context: Context): File {
        val dir = scanDir(context).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        return File(dir, "scan_${System.currentTimeMillis()}$JPEG_SUFFIX")
    }

    /** Resolves a scan file name from navigation. Only the plain file name is used. */
    fun scanFile(context: Context, fileName: String): File = File(scanDir(context), File(fileName).name)

    /** Copies a photo picked from the gallery into the cache folder. Returns null on failure. */
    suspend fun copyUriToScanFile(context: Context, uri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val file = newScanFile(context)
            input.use { source ->
                file.outputStream().use { target -> source.copyTo(target) }
            }
            file
        } catch (e: Exception) {
            null
        }
    }
}
