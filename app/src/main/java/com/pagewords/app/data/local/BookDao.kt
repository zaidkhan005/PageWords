package com.pagewords.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeAll(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE id = :id")
    fun observeById(id: Long): Flow<Book?>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun findById(id: Long): Book?

    @Query("SELECT * FROM books ORDER BY name COLLATE NOCASE ASC, id ASC LIMIT 1")
    suspend fun findFirst(): Book?

    @Insert
    suspend fun insert(book: Book): Long

    @Query("UPDATE books SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteById(id: Long)
}
