package com.pagewords.app.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pagewords.app.PageWordsApplication
import com.pagewords.app.data.BookRepository
import com.pagewords.app.data.local.Book
import com.pagewords.app.data.scan.ActiveBookStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ScanUiState(
    val books: List<Book> = emptyList(),
    val selectedBook: Book? = null,
    val isLoading: Boolean = true,
)

class ScanViewModel(
    repository: BookRepository,
    private val activeBookStore: ActiveBookStore,
) : ViewModel() {

    private val selectedBookId = MutableStateFlow(activeBookStore.lastBookId)

    val uiState: StateFlow<ScanUiState> =
        combine(repository.observeBooks(), selectedBookId) { books, selectedId ->
            // Use the remembered book when it still exists, else the first book.
            val selected = books.firstOrNull { it.id == selectedId } ?: books.firstOrNull()
            ScanUiState(books = books, selectedBook = selected, isLoading = false)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ScanUiState(),
        )

    fun selectBook(book: Book) {
        activeBookStore.lastBookId = book.id
        selectedBookId.value = book.id
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PageWordsApplication
                ScanViewModel(application.bookRepository, application.activeBookStore)
            }
        }
    }
}
