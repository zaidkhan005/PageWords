package com.pagewords.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Book::class, SavedWord::class],
    version = 1,
    exportSchema = true,
)
abstract class PageWordsDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    abstract fun savedWordDao(): SavedWordDao

    companion object {
        private const val DATABASE_NAME = "pagewords.db"

        @Volatile
        private var instance: PageWordsDatabase? = null

        fun getInstance(context: Context): PageWordsDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PageWordsDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
    }
}
