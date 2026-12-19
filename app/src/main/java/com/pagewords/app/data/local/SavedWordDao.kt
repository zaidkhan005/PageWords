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
}
