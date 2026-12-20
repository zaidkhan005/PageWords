package com.pagewords.app.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.pagewords.app.data.local.SavedWord
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * Exports a book's word list as CSV or plain text to cacheDir/exports and shares it
 * with the Android share sheet through a FileProvider. No storage permission is needed.
 */
object WordExporter {

    private const val EXPORT_DIR = "exports"
    private val HEADER = listOf("word", "meaning", "part of speech", "context", "page", "date")

    /** CSV text (RFC 4180 style quoting), one row per word. */
    fun buildCsv(words: List<SavedWord>): String {
        val builder = StringBuilder()
        builder.append(HEADER.joinToString(",") { csvField(it) }).append("\r\n")
        words.forEach { word ->
            builder.append(
                listOf(
                    word.word,
                    word.meaning,
                    word.partOfSpeech,
                    word.contextSentence,
                    word.pageNumber?.toString().orEmpty(),
                    formatDate(word.createdAt),
                ).joinToString(",") { csvField(it) },
            ).append("\r\n")
        }
        return builder.toString()
    }

    /** Readable plain text with one block per word. */
    fun buildText(bookName: String, words: List<SavedWord>): String {
        val builder = StringBuilder()
        builder.append(bookName.ifBlank { "Words" }).append(" — PageWords word list\r\n")
        builder.append("=".repeat(40)).append("\r\n\r\n")
        words.forEachIndexed { index, word ->
            builder.append("${index + 1}. ${word.word}")
            if (word.partOfSpeech.isNotBlank()) builder.append(" (${word.partOfSpeech})")
            builder.append("\r\n")
            builder.append("   Meaning: ${word.meaning.ifBlank { "No definition found" }}\r\n")
            if (word.contextSentence.isNotBlank()) {
                builder.append("   Context: \"${word.contextSentence}\"\r\n")
            }
            word.pageNumber?.let { builder.append("   Page: $it\r\n") }
            builder.append("   Saved: ${formatDate(word.createdAt)}\r\n\r\n")
        }
        return builder.toString()
    }

    fun writeCsv(context: Context, bookName: String, words: List<SavedWord>): File {
        val file = exportFile(context, bookName, "csv")
        file.writeText(buildCsv(words), Charsets.UTF_8)
        return file
    }

    fun writeText(context: Context, bookName: String, words: List<SavedWord>): File {
        val file = exportFile(context, bookName, "txt")
        file.writeText(buildText(bookName, words), Charsets.UTF_8)
        return file
    }

    /** Opens the share sheet for an exported file. */
    fun share(context: Context, file: File, mimeType: String, bookName: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "PageWords word list: $bookName")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }

    private fun exportFile(context: Context, bookName: String, extension: String): File {
        val dir = File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val safeName = bookName.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "book" }
        return File(dir, "${safeName}_words.$extension")
    }

    private fun csvField(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    private fun formatDate(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
}
