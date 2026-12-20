package com.pagewords.app.ui.words

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pagewords.app.PageWordsApplication
import com.pagewords.app.data.BookRepository
import com.pagewords.app.data.local.SavedWord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

enum class WordSort { DATE, ALPHABETICAL }

data class WordListUiState(
    val bookName: String = "",
    /** Words after search and sort; shown in the list. */
    val words: List<SavedWord> = emptyList(),
    /** All words of the book, sorted; used for export. */
    val allWords: List<SavedWord> = emptyList(),
    val totalCount: Int = 0,
    val query: String = "",
    val sort: WordSort = WordSort.DATE,
    val isLoading: Boolean = true,
)

class WordListViewModel(
    private val bookId: Long,
    private val repository: BookRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val query = MutableStateFlow(savedStateHandle.get<String>(KEY_QUERY).orEmpty())
    private val sort = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SORT)
            ?.let { stored -> WordSort.entries.firstOrNull { it.name == stored } }
            ?: WordSort.DATE,
    )

    val uiState: StateFlow<WordListUiState> = combine(
        repository.observeBook(bookId),
        repository.observeWords(bookId),
        query,
        sort,
    ) { book, words, currentQuery, currentSort ->
        val sortedAll = sortWords(words, currentSort)
        val needle = currentQuery.trim()
        val filtered = if (needle.isEmpty()) {
            sortedAll
        } else {
            sortedAll.filter { word ->
                word.word.contains(needle, ignoreCase = true) ||
                    word.meaning.contains(needle, ignoreCase = true) ||
                    word.contextSentence.contains(needle, ignoreCase = true)
            }
        }
        WordListUiState(
            bookName = book?.name.orEmpty(),
            words = filtered,
            allWords = sortedAll,
            totalCount = words.size,
            query = currentQuery,
            sort = currentSort,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WordListUiState(query = query.value, sort = sort.value),
    )

    fun setQuery(value: String) {
        savedStateHandle[KEY_QUERY] = value
        query.value = value
    }

    fun toggleSort() {
        val next = if (sort.value == WordSort.DATE) WordSort.ALPHABETICAL else WordSort.DATE
        savedStateHandle[KEY_SORT] = next.name
        sort.value = next
    }

    fun deleteWord(word: SavedWord) {
        viewModelScope.launch { repository.deleteWord(word) }
    }

    /** Undo: puts the deleted word back with the same id. */
    fun restoreWord(word: SavedWord) {
        viewModelScope.launch { repository.restoreWord(word) }
    }

    private fun sortWords(words: List<SavedWord>, sort: WordSort): List<SavedWord> =
        when (sort) {
            WordSort.DATE -> words.sortedWith(
                compareByDescending<SavedWord> { it.createdAt }.thenByDescending { it.id },
            )
            WordSort.ALPHABETICAL -> words.sortedWith(
                compareBy<SavedWord> { it.word.lowercase(Locale.getDefault()) }.thenBy { it.id },
            )
        }

    companion object {
        private const val KEY_QUERY = "wordListQuery"
        private const val KEY_SORT = "wordListSort"

        fun factory(bookId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PageWordsApplication
                WordListViewModel(
                    bookId = bookId,
                    repository = application.bookRepository,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}
