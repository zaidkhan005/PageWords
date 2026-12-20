package com.pagewords.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedWordDao {
    @Query("SELECT * FROM saved_words WHERE bookId = :bookId ORDER BY createdAt DESC, id DESC")
    fun observeForBook(bookId: Long): Flow<List<SavedWord>>

    /**
     * Returns the new row id, or -1 if the same word is already saved in this book
     * (the unique index on bookId + word rejects the duplicate).
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(word: SavedWord): Long

    /**
     * Replaces the context sentence of an existing word. When [pageNumber] is null
     * the old page number is kept.
     */
    @Query(
        "UPDATE saved_words SET contextSentence = :contextSentence, " +
            "pageNumber = COALESCE(:pageNumber, pageNumber) " +
            "WHERE bookId = :bookId AND word = :word",
    )
    suspend fun updateContext(
        bookId: Long,
        word: String,
        contextSentence: String,
        pageNumber: Int?,
    )

    @Query("DELETE FROM saved_words WHERE id = :id")
    suspend fun deleteById(id: Long)
}
