package com.pagewords.app.export

import com.pagewords.app.data.export.WordExporter
import com.pagewords.app.data.local.SavedWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WordExporterTest {

    private fun epochOf(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val words = listOf(
        SavedWord(
            id = 1,
            bookId = 1,
            word = "serendipity",
            meaning = "the occurrence of happy events, by chance",
            partOfSpeech = "noun",
            contextSentence = "It was \"pure\" serendipity.",
            pageNumber = 12,
            createdAt = epochOf(LocalDate.of(2026, 12, 20)),
        ),
        SavedWord(
            id = 2,
            bookId = 1,
            word = "zxqvbn",
            meaning = "",
            partOfSpeech = "",
            contextSentence = "He said zxqvbn aloud.",
            pageNumber = null,
            createdAt = epochOf(LocalDate.of(2026, 12, 19)),
        ),
    )

    @Test
    fun csvHasHeaderAndEscapesFields() {
        val csv = WordExporter.buildCsv(words)
        val lines = csv.split("\r\n")
        assertEquals("word,meaning,part of speech,context,page,date", lines[0])
        assertEquals(
            "serendipity,\"the occurrence of happy events, by chance\",noun," +
                "\"It was \"\"pure\"\" serendipity.\",12,2026-12-20",
            lines[1],
        )
        assertEquals("zxqvbn,,,He said zxqvbn aloud.,,2026-12-19", lines[2])
        assertEquals("", lines[3])
    }

    @Test
    fun textHasAllFieldsAndPlaceholderForMissingMeaning() {
        val text = WordExporter.buildText("My Book", words)
        assertTrue(text.contains("My Book — PageWords word list"))
        assertTrue(text.contains("1. serendipity (noun)"))
        assertTrue(text.contains("   Meaning: the occurrence of happy events, by chance"))
        assertTrue(text.contains("   Context: \"It was \"pure\" serendipity.\""))
        assertTrue(text.contains("   Page: 12"))
        assertTrue(text.contains("   Saved: 2026-12-20"))
        assertTrue(text.contains("2. zxqvbn\r\n   Meaning: No definition found"))
    }

    @Test
    fun textUsesFallbackTitleForBlankBookName() {
        assertTrue(WordExporter.buildText("  ", emptyList()).startsWith("Words — PageWords word list"))
    }
}
