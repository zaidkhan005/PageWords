package com.pagewords.app.dictionary

import com.pagewords.app.data.dictionary.SuffixStemmer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuffixStemmerTest {

    @Test
    fun pluralS() {
        assertEquals(listOf("cat"), SuffixStemmer.candidates("cats"))
        assertEquals(listOf("dog"), SuffixStemmer.candidates("dogs"))
    }

    @Test
    fun pluralEs() {
        assertEquals(listOf("box", "boxe"), SuffixStemmer.candidates("boxes"))
        assertEquals(listOf("mak", "make"), SuffixStemmer.candidates("makes"))
        assertEquals("watch", SuffixStemmer.candidates("watches").first())
    }

    @Test
    fun pluralIes() {
        assertEquals("study", SuffixStemmer.candidates("studies").first())
        assertTrue("study" in SuffixStemmer.candidates("studies"))
        assertTrue("try" in SuffixStemmer.candidates("tries"))
    }

    @Test
    fun pastEd() {
        assertTrue("walk" in SuffixStemmer.candidates("walked"))
        assertTrue("love" in SuffixStemmer.candidates("loved"))
        assertTrue("stop" in SuffixStemmer.candidates("stopped"))
        assertTrue("carry" in SuffixStemmer.candidates("carried"))
    }

    @Test
    fun presentParticipleIng() {
        assertTrue("walk" in SuffixStemmer.candidates("walking"))
        assertTrue("make" in SuffixStemmer.candidates("making"))
        assertTrue("run" in SuffixStemmer.candidates("running"))
        assertTrue("lie" in SuffixStemmer.candidates("lying"))
    }

    @Test
    fun adverbLy() {
        assertTrue("quick" in SuffixStemmer.candidates("quickly"))
        assertTrue("happy" in SuffixStemmer.candidates("happily"))
        assertTrue("simple" in SuffixStemmer.candidates("simply"))
    }

    @Test
    fun doesNotStripSsEndingOrShortWords() {
        assertFalse("clas" in SuffixStemmer.candidates("class"))
        assertTrue(SuffixStemmer.candidates("class").isEmpty())
        assertTrue(SuffixStemmer.candidates("is").isEmpty())
        assertTrue(SuffixStemmer.candidates("king").isEmpty())
        assertTrue(SuffixStemmer.candidates("ring").isEmpty())
    }

    @Test
    fun neverReturnsTheWordItself() {
        for (word in listOf("cats", "boxes", "studies", "walked", "walking", "quickly")) {
            assertFalse(word in SuffixStemmer.candidates(word))
        }
    }
}
