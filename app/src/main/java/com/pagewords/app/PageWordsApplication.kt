package com.pagewords.app

import android.app.Application
import com.pagewords.app.data.BookRepository
import com.pagewords.app.data.local.PageWordsDatabase

class PageWordsApplication : Application() {
    private val database by lazy { PageWordsDatabase.getInstance(this) }

    val bookRepository: BookRepository by lazy {
        BookRepository(
            bookDao = database.bookDao(),
            savedWordDao = database.savedWordDao(),
        )
    }
}
