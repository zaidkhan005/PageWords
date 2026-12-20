package com.pagewords.app

import android.app.Application
import com.pagewords.app.data.BookRepository
import com.pagewords.app.data.dictionary.DictionaryRepository
import com.pagewords.app.data.local.PageWordsDatabase
import com.pagewords.app.data.scan.ActiveBookStore
import com.pagewords.app.data.scan.PageRecognizer

class PageWordsApplication : Application() {
    private val database by lazy { PageWordsDatabase.getInstance(this) }

    val bookRepository: BookRepository by lazy {
        BookRepository(
            bookDao = database.bookDao(),
            savedWordDao = database.savedWordDao(),
        )
    }

    val activeBookStore: ActiveBookStore by lazy { ActiveBookStore(this) }

    val pageRecognizer: PageRecognizer by lazy { PageRecognizer() }

    val dictionaryRepository: DictionaryRepository by lazy { DictionaryRepository(this) }
}
