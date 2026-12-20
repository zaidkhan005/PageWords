package com.pagewords.app.data.dictionary

/** One meaning of a word. */
data class DictionarySense(
    val partOfSpeech: String,
    val definition: String,
    val example: String?,
)

sealed interface LookupResult {
    /** Found senses, most common first (up to [DictionaryMatcher.MAX_SENSES]). */
    data class Found(val matchedWord: String, val senses: List<DictionarySense>) : LookupResult

    /** The word is not in the dictionary. The UI shows "No definition found". */
    data object NotFound : LookupResult

    /** dictionary.db is missing or cannot be opened. The UI shows a clear message. */
    data object Unavailable : LookupResult
}

/**
 * Finds the senses of a word, in this order:
 *  1. exact match (lowercase, punctuation at the ends removed),
 *  2. lemma table (inflected form -> base word),
 *  3. suffix fallback (-s, -es, -ies, -ed, -ing, -ly).
 *
 * The dictionary access is passed in as two functions, so this logic is pure Kotlin
 * and easy to unit test.
 */
object DictionaryMatcher {

    const val MAX_SENSES = 3

    suspend fun lookup(
        rawWord: String,
        findEntries: suspend (word: String) -> List<DictionarySense>,
        findLemmas: suspend (form: String) -> List<String>,
    ): LookupResult {
        val word = WordForms.normalize(rawWord)
        if (word.isEmpty()) return LookupResult.NotFound

        // 1. Exact match.
        findEntries(word).takeIf { it.isNotEmpty() }?.let { senses ->
            return LookupResult.Found(matchedWord = word, senses = senses.take(MAX_SENSES))
        }

        // 2. Lemma table from the WordNet exception lists.
        for (lemma in findLemmas(word)) {
            if (lemma == word) continue
            val senses = findEntries(lemma)
            if (senses.isNotEmpty()) {
                return LookupResult.Found(matchedWord = lemma, senses = senses.take(MAX_SENSES))
            }
        }

        // 3. Suffix fallback rules.
        for (candidate in SuffixStemmer.candidates(word)) {
            val senses = findEntries(candidate)
            if (senses.isNotEmpty()) {
                return LookupResult.Found(matchedWord = candidate, senses = senses.take(MAX_SENSES))
            }
        }

        return LookupResult.NotFound
    }
}
