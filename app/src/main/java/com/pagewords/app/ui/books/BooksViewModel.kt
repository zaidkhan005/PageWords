package com.pagewords.app.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pagewords.app.PageWordsApplication
import com.pagewords.app.data.BookRepository
import com.pagewords.app.data.local.Book
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BooksUiState(
    val books: List<Book> = emptyList(),
    val isLoading: Boolean = true,
)

class BooksViewModel(private val repository: BookRepository) : ViewModel() {

    val uiState: StateFlow<BooksUiState> = repository.observeBooks()
        .map { books -> BooksUiState(books = books, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BooksUiState(),
        )

    fun createBook(name: String) {
        viewModelScope.launch { repository.createBook(name) }
    }

    fun renameBook(id: Long, name: String) {
        viewModelScope.launch { repository.renameBook(id, name) }
    }

    fun deleteBook(id: Long) {
        viewModelScope.launch { repository.deleteBook(id) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PageWordsApplication
                BooksViewModel(application.bookRepository)
            }
        }
    }
}
