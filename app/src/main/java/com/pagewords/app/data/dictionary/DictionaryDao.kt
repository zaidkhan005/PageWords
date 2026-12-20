package com.pagewords.app.data.dictionary

import androidx.room.Dao
import androidx.room.Query

@Dao
interface DictionaryDao {

    /** Top 3 senses of an exact word, in frequency order (lowest id first). */
    @Query("SELECT * FROM entries WHERE word = :word ORDER BY id ASC LIMIT 3")
    suspend fun findEntries(word: String): List<DictionaryEntry>

    /** Base words for an inflected form from the lemma table. */
    @Query("SELECT lemma FROM lemmas WHERE form = :form ORDER BY lemma ASC")
    suspend fun findLemmas(form: String): List<String>
}
