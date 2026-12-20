package com.pagewords.app.data.dictionary

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Separate, read-only Room database for the offline dictionary.
 *
 * The file is copied from `assets/dictionary.db` with createFromAsset. Room checks
 * that the asset schema matches the entities below, so build_dictionary.py must
 * produce exactly this schema (version 1). The app only ever reads from it.
 */
@Database(
    entities = [DictionaryEntry::class, LemmaEntry::class],
    version = 1,
    exportSchema = true,
)
abstract class DictionaryDatabase : RoomDatabase() {
    abstract fun dictionaryDao(): DictionaryDao

    companion object {
        const val ASSET_NAME = "dictionary.db"
        private const val DATABASE_NAME = "dictionary.db"

        @Volatile
        private var instance: DictionaryDatabase? = null

        fun getInstance(context: Context): DictionaryDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DictionaryDatabase::class.java,
                    DATABASE_NAME,
                )
                    .createFromAsset(ASSET_NAME)
                    .build()
                    .also { instance = it }
            }
    }
}
