package com.pagewords.app.data

import com.pagewords.app.data.local.Book
import com.pagewords.app.data.local.BookDao
import com.pagewords.app.data.local.SavedWord
import com.pagewords.app.data.local.SavedWordDao
import kotlinx.coroutines.flow.Flow

/**
 * Single access point for book and saved word data.
 * The repository trims input, rejects empty book names and sets timestamps.
 */
class BookRepository(
    private val bookDao: BookDao,
    private val savedWordDao: SavedWordDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeBooks(): Flow<List<Book>> = bookDao.observeAll()

    fun observeBook(id: Long): Flow<Book?> = bookDao.observeById(id)

    suspend fun getBook(id: Long): Book? = bookDao.findById(id)

    /** The first book in the same order as the book list (used when no book was picked yet). */
    suspend fun getFirstBook(): Book? = bookDao.findFirst()

    /** Returns the new book id, or null when the trimmed name is empty. */
    suspend fun createBook(rawName: String): Long? {
        val name = rawName.trim()
        if (name.isEmpty()) return null
        return bookDao.insert(Book(name = name, createdAt = clock()))
    }

    /** Returns true when the name was saved, false when the trimmed name is empty. */
    suspend fun renameBook(id: Long, rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        bookDao.rename(id, name)
        return true
    }

    /** Deletes the book and, by cascade, all of its saved words. */
    suspend fun deleteBook(id: Long) = bookDao.deleteById(id)

    fun observeWords(bookId: Long): Flow<List<SavedWord>> = savedWordDao.observeForBook(bookId)

    /**
     * Saves a word to a book. Returns the new row id, or -1 when the word
     * already exists in that book.
     */
    suspend fun saveWord(
        bookId: Long,
        word: String,
        meaning: String,
        partOfSpeech: String,
        contextSentence: String,
        pageNumber: Int? = null,
    ): Long = savedWordDao.insert(
        SavedWord(
            bookId = bookId,
            word = word.trim(),
            meaning = meaning.trim(),
            partOfSpeech = partOfSpeech.trim(),
            contextSentence = contextSentence,
            pageNumber = pageNumber,
            createdAt = clock(),
        ),
    )

    /** Updates the context sentence (and page number, when given) of a word already saved in the book. */
    suspend fun updateWordContext(
        bookId: Long,
        word: String,
        contextSentence: String,
        pageNumber: Int? = null,
    ) = savedWordDao.updateContext(bookId, word, contextSentence, pageNumber)

    suspend fun deleteWord(word: SavedWord) = savedWordDao.deleteById(word.id)

    /** Puts a deleted word back, with the same id, for Undo. */
    suspend fun restoreWord(word: SavedWord): Long = savedWordDao.insert(word)
}
