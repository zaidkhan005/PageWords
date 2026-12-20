package com.pagewords.app.dictionary

import com.pagewords.app.data.dictionary.DictionaryMatcher
import com.pagewords.app.data.dictionary.DictionarySense
import com.pagewords.app.data.dictionary.LookupResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryMatcherTest {

    private fun sense(word: String, definition: String = "meaning of $word") =
        DictionarySense(partOfSpeech = "noun", definition = definition, example = null)

    private fun lookup(
        rawWord: String,
        entries: Map<String, List<DictionarySense>>,
        lemmas: Map<String, List<String>> = emptyMap(),
    ): LookupResult = runBlocking {
        DictionaryMatcher.lookup(
            rawWord = rawWord,
            findEntries = { word -> entries[word].orEmpty() },
            findLemmas = { form -> lemmas[form].orEmpty() },
        )
    }

    @Test
    fun exactMatchIsFoundIgnoringCaseAndPunctuation() = runBlocking {
        val entries = mapOf("book" to listOf(sense("book", "a set of pages")))
        val result = lookup("\u201CBook,\u201D", entries)
        assertTrue(result is LookupResult.Found)
        result as LookupResult.Found
        assertEquals("book", result.matchedWord)
        assertEquals(listOf("a set of pages"), result.senses.map { it.definition })
    }

    @Test
    fun returnsAtMostThreeSensesInOrder() = runBlocking {
        val entries = mapOf(
            "run" to listOf(
                sense("run", "one"),
                sense("run", "two"),
                sense("run", "three"),
                sense("run", "four"),
            ),
        )
        val result = lookup("run", entries) as LookupResult.Found
        assertEquals(listOf("one", "two", "three"), result.senses.map { it.definition })
    }

    @Test
    fun lemmaTableFindsBaseWord() = runBlocking {
        val entries = mapOf("run" to listOf(sense("run")))
        val lemmas = mapOf("ran" to listOf("run"))
        val result = lookup("ran", entries, lemmas) as LookupResult.Found
        assertEquals("run", result.matchedWord)
    }

    @Test
    fun exactMatchWinsOverLemmaAndSuffix() = runBlocking {
        val entries = mapOf(
            "leaves" to listOf(sense("leaves", "exact")),
            "leaf" to listOf(sense("leaf", "base")),
            "leave" to listOf(sense("leave", "suffix")),
        )
        val lemmas = mapOf("leaves" to listOf("leaf"))
        val result = lookup("leaves", entries, lemmas) as LookupResult.Found
        assertEquals("leaves", result.matchedWord)
        assertEquals(listOf("exact"), result.senses.map { it.definition })
    }

    @Test
    fun lemmaWinsOverSuffixFallback() = runBlocking {
        val entries = mapOf(
            "leave" to listOf(sense("leave", "suffix")),
            "leaf" to listOf(sense("leaf", "lemma")),
        )
        val lemmas = mapOf("leaves" to listOf("leaf"))
        val result = lookup("leaves", entries, lemmas) as LookupResult.Found
        assertEquals("leaf", result.matchedWord)
    }

    @Test
    fun suffixFallbackFindsBaseWord() = runBlocking {
        val entries = mapOf(
            "study" to listOf(sense("study")),
            "box" to listOf(sense("box")),
            "walk" to listOf(sense("walk")),
            "make" to listOf(sense("make")),
            "run" to listOf(sense("run")),
            "quick" to listOf(sense("quick")),
            "happy" to listOf(sense("happy")),
        )
        assertEquals("study", (lookup("studies", entries) as LookupResult.Found).matchedWord)
        assertEquals("box", (lookup("boxes", entries) as LookupResult.Found).matchedWord)
        assertEquals("walk", (lookup("walked", entries) as LookupResult.Found).matchedWord)
        assertEquals("make", (lookup("making", entries) as LookupResult.Found).matchedWord)
        assertEquals("run", (lookup("running", entries) as LookupResult.Found).matchedWord)
        assertEquals("quick", (lookup("quickly", entries) as LookupResult.Found).matchedWord)
        assertEquals("happy", (lookup("happily", entries) as LookupResult.Found).matchedWord)
    }

    @Test
    fun unknownWordIsNotFound() = runBlocking {
        val entries = mapOf("book" to listOf(sense("book")))
        assertEquals(LookupResult.NotFound, lookup("zxqvbn", entries))
        assertEquals(LookupResult.NotFound, lookup("...", entries))
        assertEquals(LookupResult.NotFound, lookup("", entries))
    }
}
