package com.pagewords.app.dictionary

import com.pagewords.app.data.dictionary.WordForms
import org.junit.Assert.assertEquals
import org.junit.Test

class WordFormsTest {

    @Test
    fun normalizeLowercasesAndStripsEdgePunctuation() {
        assertEquals("hello", WordForms.normalize("Hello"))
        assertEquals("word", WordForms.normalize("  WORD  "))
        assertEquals("book", WordForms.normalize("(Book)."))
        assertEquals("hello", WordForms.normalize("\u201CHello,\u201D"))
        assertEquals("word", WordForms.normalize("\"word!\"?"))
        assertEquals("cat", WordForms.normalize("--cat--"))
    }

    @Test
    fun normalizeKeepsInnerApostropheAndHyphen() {
        assertEquals("don't", WordForms.normalize("Don't!"))
        assertEquals("self-esteem", WordForms.normalize("\"self-esteem\""))
        assertEquals("o'clock", WordForms.normalize("o'clock,"))
    }

    @Test
    fun normalizeReturnsEmptyForPunctuationOnly() {
        assertEquals("", WordForms.normalize("..."))
        assertEquals("", WordForms.normalize("“”"))
        assertEquals("", WordForms.normalize(""))
    }
}
