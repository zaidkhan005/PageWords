package com.pagewords.app.data.scan

import android.content.Context

/** Remembers the last book the reader picked on the Scan screen. */
class ActiveBookStore(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var lastBookId: Long?
        get() = prefs.getLong(KEY_LAST_BOOK_ID, NO_BOOK).takeIf { it != NO_BOOK }
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_LAST_BOOK_ID) else putLong(KEY_LAST_BOOK_ID, value)
            }.apply()
        }

    private companion object {
        const val PREFS_NAME = "pagewords_scan"
        const val KEY_LAST_BOOK_ID = "last_book_id"
        const val NO_BOOK = -1L
    }
}
