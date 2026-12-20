package com.pagewords.app.data.dictionary

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One sense of a word in the offline dictionary (table `entries`).
 * The schema must match build_dictionary.py exactly (see DictionaryDatabase).
 */
@Entity(
    tableName = "entries",
    indices = [Index(value = ["word"], name = "index_entries_word")],
)
data class DictionaryEntry(
    @PrimaryKey val id: Long,
    val word: String,
    val pos: String,
    val definition: String,
    val example: String?,
)

/** Maps an inflected form to its base word (table `lemmas`). */
@Entity(
    tableName = "lemmas",
    primaryKeys = ["form", "lemma"],
    indices = [Index(value = ["form"], name = "index_lemmas_form")],
)
data class LemmaEntry(
    val form: String,
    val lemma: String,
)
