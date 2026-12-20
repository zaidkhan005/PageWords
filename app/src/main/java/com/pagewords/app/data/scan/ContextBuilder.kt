package com.pagewords.app.data.scan

/**
 * Builds the context sentence for a saved word from the OCR words around it.
 * Words come from ML Kit in reading order (top to bottom, left to right).
 * A line is a run of words whose boxes overlap vertically by at least half.
 */
object ContextBuilder {

    /** Groups word indices into lines, top to bottom; each line is sorted left to right. */
    fun buildLines(words: List<DetectedWord>): List<List<Int>> {
        val lines = mutableListOf<MutableList<Int>>()
        var lineTop = 0f
        var lineBottom = 0f
        words.forEachIndexed { index, word ->
            val box = word.box
            val height = box.bottom - box.top
            val lineHeight = lineBottom - lineTop
            val overlap = minOf(box.bottom, lineBottom) - maxOf(box.top, lineTop)
            val sameLine = lines.isNotEmpty() &&
                height > 0f &&
                lineHeight > 0f &&
                overlap >= 0.5f * minOf(height, lineHeight)
            if (sameLine) {
                lines.last().add(index)
                lineTop = minOf(lineTop, box.top)
                lineBottom = maxOf(lineBottom, box.bottom)
            } else {
                lines.add(mutableListOf(index))
                lineTop = box.top
                lineBottom = box.bottom
            }
        }
        return lines.map { line -> line.sortedBy { words[it].box.left } }
    }

    /** Text of the OCR line that contains the word at [index], or "" when out of range. */
    fun contextSentence(index: Int, words: List<DetectedWord>): String {
        if (index !in words.indices) return ""
        val line = buildLines(words).firstOrNull { index in it } ?: return words[index].text
        return line.joinToString(" ") { words[it].text }
    }
}
