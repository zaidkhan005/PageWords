package com.pagewords.app.scan

import com.pagewords.app.data.scan.ContextBuilder
import com.pagewords.app.data.scan.DetectedWord
import org.junit.Assert.assertEquals
import org.junit.Test

class ContextBuilderTest {

    private fun word(text: String, left: Float, top: Float, right: Float, bottom: Float) =
        DetectedWord(text, BoxF(left, top, right, bottom))

    private val words = listOf(
        word("The", 10f, 10f, 30f, 30f),
        word("cat", 40f, 11f, 70f, 31f),
        word("sat", 80f, 9f, 110f, 29f),
        word("On", 10f, 50f, 35f, 70f),
        word("the", 45f, 51f, 75f, 71f),
        word("mat", 85f, 50f, 115f, 70f),
    )

    @Test
    fun groupsWordsIntoLines() {
        val lines = ContextBuilder.buildLines(words)
        assertEquals(listOf(listOf(0, 1, 2), listOf(3, 4, 5)), lines)
    }

    @Test
    fun contextSentenceIsTheWholeLine() {
        assertEquals("The cat sat", ContextBuilder.contextSentence(1, words))
        assertEquals("On the mat", ContextBuilder.contextSentence(5, words))
    }

    @Test
    fun outOfRangeIndexGivesEmptyString() {
        assertEquals("", ContextBuilder.contextSentence(99, words))
        assertEquals("", ContextBuilder.contextSentence(0, emptyList()))
    }

    @Test
    fun wordsAreOrderedLeftToRightInsideALine() {
        val shuffled = listOf(
            word("world", 80f, 10f, 120f, 30f),
            word("hello", 10f, 10f, 50f, 30f),
        )
        assertEquals("hello world", ContextBuilder.contextSentence(0, shuffled))
    }
}
