package com.pagewords.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_words",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        // One word is saved only once per book.
        Index(value = ["bookId", "word"], unique = true),
    ],
)
data class SavedWord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val bookId: Long,
    val word: String,
    val meaning: String,
    val partOfSpeech: String,
    val contextSentence: String,
    val pageNumber: Int? = null,
    val createdAt: Long,
)
