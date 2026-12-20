package com.pagewords.app.data.dictionary

import android.content.Context
import kotlinx.coroutines.CancellationException
import java.io.IOException

/**
 * Read-only access to the offline dictionary.
 *
 * The database is opened lazily on the first lookup, so a missing or broken
 * dictionary.db never stops the app from starting. When the file is missing or
 * Room cannot open it (for example when the schema does not match), [lookup]
 * returns [LookupResult.Unavailable] and the UI shows a clear message.
 */
class DictionaryRepository(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    private var unavailable = false

    private val database: DictionaryDatabase? by lazy {
        if (!hasDictionaryAsset()) {
            unavailable = true
            null
        } else {
            try {
                DictionaryDatabase.getInstance(appContext)
            } catch (e: Exception) {
                unavailable = true
                null
            }
        }
    }

    suspend fun lookup(rawWord: String): LookupResult {
        val db = database
        if (db == null || unavailable) return LookupResult.Unavailable
        return try {
            val dao = db.dictionaryDao()
            DictionaryMatcher.lookup(
                rawWord = rawWord,
                findEntries = { word -> dao.findEntries(word).map { it.toSense() } },
                findLemmas = { form -> dao.findLemmas(form) },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Room opens and validates the asset database on the first query.
            unavailable = true
            LookupResult.Unavailable
        }
    }

    private fun hasDictionaryAsset(): Boolean = try {
        appContext.assets.open(DictionaryDatabase.ASSET_NAME).use { true }
    } catch (e: IOException) {
        false
    }

    private fun DictionaryEntry.toSense() = DictionarySense(
        partOfSpeech = pos,
        definition = definition,
        example = example,
    )
}
