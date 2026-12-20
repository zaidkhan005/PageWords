package com.pagewords.app.data.dictionary

import java.util.Locale

/** Word cleaning shared by the dictionary lookup. Pure Kotlin, easy to unit test. */
object WordForms {

    /**
     * Lowercases the word and strips punctuation at both ends. Punctuation inside the
     * word (apostrophe, hyphen) stays, so "don't" and "self-esteem" still match.
     */
    fun normalize(raw: String): String {
        val lower = raw.lowercase(Locale.ROOT)
        var start = 0
        var end = lower.length
        while (start < end && !lower[start].isLetterOrDigit()) start++
        while (end > start && !lower[end - 1].isLetterOrDigit()) end--
        return lower.substring(start, end)
    }
}

/**
 * Suffix fallback for words that are not in the dictionary and not in the lemma
 * table. For each ending (-s, -es, -ies, -ed, -ing, -ly) it builds the likely base
 * word or words, most likely first.
 */
object SuffixStemmer {

    /** Candidate base words for [word] (already lowercase and stripped), most likely first. */
    fun candidates(word: String): List<String> {
        val result = LinkedHashSet<String>()
        fun add(candidate: String) {
            if (candidate.length >= 2 && candidate != word) result.add(candidate)
        }

        // -ies -> -y: studies -> study
        if (word.endsWith("ies") && word.length > 3) {
            add(word.dropLast(3) + "y")
        }

        // -es -> drop "es" (boxes -> box) or drop "s" (makes -> make)
        if (word.endsWith("es") && word.length > 2) {
            add(word.dropLast(2))
            add(word.dropLast(1))
        }

        // -s -> drop "s" (cats -> cat). Words ending in "ss" (class) are left alone.
        if (word.endsWith("s") && !word.endsWith("ss") && word.length > 2) {
            add(word.dropLast(1))
        }

        // -ed -> drop "ed" (walked -> walk), add "e" (loved -> love),
        // undouble the last consonant (stopped -> stop), -ied -> -y (carried -> carry)
        if (word.endsWith("ed") && word.length > 3) {
            val stem = word.dropLast(2)
            add(stem)
            add(stem + "e")
            addUndoubled(stem, ::add)
            if (word.endsWith("ied")) add(word.dropLast(3) + "y")
        }

        // -ing -> drop "ing" (walking -> walk), add "e" (making -> make),
        // undouble the last consonant (running -> run), -ying -> -ie (lying -> lie)
        if (word.endsWith("ing") && word.length > 4) {
            val stem = word.dropLast(3)
            add(stem)
            add(stem + "e")
            addUndoubled(stem, ::add)
            if (word.endsWith("ying")) add(word.dropLast(4) + "ie")
        }

        // -ly -> drop "ly" (quickly -> quick), -ily -> -y (happily -> happy),
        // -ly -> -le (simply -> simple)
        if (word.endsWith("ly") && word.length > 4) {
            val stem = word.dropLast(2)
            add(stem)
            add(stem + "le")
            if (word.endsWith("ily")) add(word.dropLast(3) + "y")
        }

        return result.toList()
    }

    private fun addUndoubled(stem: String, add: (String) -> Unit) {
        if (stem.length >= 2 && stem[stem.lastIndex] == stem[stem.lastIndex - 1]) {
            add(stem.dropLast(1))
        }
    }
}
