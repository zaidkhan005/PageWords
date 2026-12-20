package com.pagewords.app.ui.review

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pagewords.app.PageWordsApplication
import com.pagewords.app.data.BookRepository
import com.pagewords.app.data.dictionary.DictionaryRepository
import com.pagewords.app.data.dictionary.LookupResult
import com.pagewords.app.data.dictionary.WordForms
import com.pagewords.app.data.local.Book
import com.pagewords.app.data.scan.ActiveBookStore
import com.pagewords.app.data.scan.BitmapRegionReader
import com.pagewords.app.data.scan.ContextBuilder
import com.pagewords.app.data.scan.DetectedWord
import com.pagewords.app.data.scan.ImageLoader
import com.pagewords.app.data.scan.PageRecognizer
import com.pagewords.app.data.scan.PaperEstimator
import com.pagewords.app.scan.BlurDetector
import com.pagewords.app.scan.MarkDetector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ReviewUiState {
    data object Loading : ReviewUiState

    data object Error : ReviewUiState

    data class Ready(
        val bitmap: Bitmap,
        val words: List<DetectedWord>,
        val blurScore: Float,
        val isBlurry: Boolean,
        val acceptedBlurry: Boolean = false,
    ) : ReviewUiState {
        /** Show the Retake prompt while the photo is blurry and not accepted yet. */
        val showBlurPrompt: Boolean get() = isBlurry && !acceptedBlurry

        /** Show "No text found" only when there is no blur prompt in the way. */
        val showNoText: Boolean get() = !showBlurPrompt && words.isEmpty()
    }
}

/** State of the bottom sheet that shows the meaning of a tapped word. */
sealed interface WordLookupUiState {
    val word: String

    data class Loading(override val word: String) : WordLookupUiState

    data class Loaded(override val word: String, val result: LookupResult) : WordLookupUiState
}

/** One selected word on its way into the book word list. */
data class PendingSavedWord(
    val word: String,
    val meaning: String,
    val partOfSpeech: String,
    val contextSentence: String,
    val pageNumber: Int?,
)

/** Result of a save action. Non-empty [conflicts] means those words are already in the book. */
data class SaveOutcome(
    val bookName: String,
    val savedCount: Int,
    val conflicts: List<PendingSavedWord>,
    val updatedCount: Int = 0,
)

class ReviewViewModel(
    private val imagePath: String,
    private val recognizer: PageRecognizer,
    private val dictionary: DictionaryRepository,
    private val bookRepository: BookRepository,
    private val activeBookStore: ActiveBookStore,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReviewUiState>(ReviewUiState.Loading)
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    private val _wordLookup = MutableStateFlow<WordLookupUiState?>(null)
    val wordLookup: StateFlow<WordLookupUiState?> = _wordLookup.asStateFlow()

    private val _activeBook = MutableStateFlow<Book?>(null)
    val activeBook: StateFlow<Book?> = _activeBook.asStateFlow()

    private val _saveOutcome = MutableStateFlow<SaveOutcome?>(null)
    val saveOutcome: StateFlow<SaveOutcome?> = _saveOutcome.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private var lookupJob: Job? = null
    private var pendingConflicts: List<PendingSavedWord> = emptyList()
    private var pendingBookId: Long? = null

    init {
        viewModelScope.launch { _activeBook.value = resolveActiveBook() }
        viewModelScope.launch {
            analyze()
            // After process death, reopen the meaning sheet for the same word.
            savedStateHandle.get<String>(KEY_SHEET_WORD)?.let { word -> startLookup(word) }
        }
    }

    /** The reader chose to keep a blurry photo: show the detected words. */
    fun usePhotoAnyway() {
        savedStateHandle[KEY_ACCEPTED_BLURRY] = true
        val current = _uiState.value
        if (current is ReviewUiState.Ready) {
            _uiState.value = current.copy(acceptedBlurry = true)
        }
    }

    /** Opens the bottom sheet for a tapped word and looks up its meaning. */
    fun onWordTapped(word: String) {
        savedStateHandle[KEY_SHEET_WORD] = word
        startLookup(word)
    }

    fun dismissWordLookup() {
        savedStateHandle[KEY_SHEET_WORD] = null
        lookupJob?.cancel()
        _wordLookup.value = null
    }

    /**
     * Saves the selected words to the active book. Each word gets the meaning from the
     * dictionary (empty when the word is not in the dictionary), its part of speech and a
     * context sentence from the OCR line around it. Words that already exist in the book
     * are reported in [SaveOutcome.conflicts] so the reader can choose to update them.
     */
    fun saveSelectedWords(indices: Set<Int>, pageNumber: Int?) {
        val ready = _uiState.value as? ReviewUiState.Ready ?: return
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val book = _activeBook.value ?: resolveActiveBook().also { _activeBook.value = it }
                val bookId = book?.id ?: return@launch
                val saved = mutableListOf<String>()
                val conflicts = mutableListOf<PendingSavedWord>()
                indices.sorted().forEach { index ->
                    val detected = ready.words.getOrNull(index) ?: return@forEach
                    val word = WordForms.normalize(detected.text)
                    if (word.isEmpty()) return@forEach
                    var meaning = ""
                    var partOfSpeech = ""
                    val lookup = dictionary.lookup(detected.text)
                    if (lookup is LookupResult.Found) {
                        val top = lookup.senses.firstOrNull()
                        meaning = top?.definition.orEmpty()
                        partOfSpeech = top?.partOfSpeech.orEmpty()
                    }
                    val pending = PendingSavedWord(
                        word = word,
                        meaning = meaning,
                        partOfSpeech = partOfSpeech,
                        contextSentence = ContextBuilder.contextSentence(index, ready.words),
                        pageNumber = pageNumber,
                    )
                    val rowId = bookRepository.saveWord(
                        bookId = bookId,
                        word = pending.word,
                        meaning = pending.meaning,
                        partOfSpeech = pending.partOfSpeech,
                        contextSentence = pending.contextSentence,
                        pageNumber = pending.pageNumber,
                    )
                    if (rowId == -1L) conflicts += pending else saved += pending.word
                }
                pendingConflicts = conflicts
                pendingBookId = bookId
                _saveOutcome.value = SaveOutcome(
                    bookName = book.name,
                    savedCount = saved.size,
                    conflicts = conflicts,
                )
            } finally {
                _isSaving.value = false
            }
        }
    }

    /** Replaces the context (and page number) of the words that were already in the book. */
    fun updateConflictContexts() {
        val bookId = pendingBookId ?: return
        val conflicts = pendingConflicts
        if (conflicts.isEmpty()) return
        viewModelScope.launch {
            conflicts.forEach { pending ->
                bookRepository.updateWordContext(
                    bookId = bookId,
                    word = pending.word,
                    contextSentence = pending.contextSentence,
                    pageNumber = pending.pageNumber,
                )
            }
            val current = _saveOutcome.value
            pendingConflicts = emptyList()
            _saveOutcome.value = SaveOutcome(
                bookName = current?.bookName.orEmpty(),
                savedCount = current?.savedCount ?: 0,
                conflicts = emptyList(),
                updatedCount = conflicts.size,
            )
        }
    }

    /** Keeps the existing words as they are and closes the conflict dialog. */
    fun keepExistingWords() {
        val current = _saveOutcome.value ?: return
        pendingConflicts = emptyList()
        _saveOutcome.value = current.copy(conflicts = emptyList())
    }

    fun dismissSaveOutcome() {
        _saveOutcome.value = null
        pendingConflicts = emptyList()
        pendingBookId = null
    }

    private fun startLookup(word: String) {
        lookupJob?.cancel()
        _wordLookup.value = WordLookupUiState.Loading(word)
        lookupJob = viewModelScope.launch {
            val result = dictionary.lookup(word)
            _wordLookup.value = WordLookupUiState.Loaded(word, result)
        }
    }

    private suspend fun resolveActiveBook(): Book? {
        val storedId = activeBookStore.lastBookId
        if (storedId != null) {
            bookRepository.getBook(storedId)?.let { return it }
        }
        return bookRepository.getFirstBook()
    }

    private suspend fun analyze() {
        _uiState.value = try {
            val bitmap = withContext(Dispatchers.Default) {
                ImageLoader.loadUpright(imagePath)
            }
            val blurScore = withContext(Dispatchers.Default) {
                BlurDetector.computeBlurScore(bitmap)
            }
            val recognized = recognizer.recognize(bitmap)
            val words = withContext(Dispatchers.Default) {
                val paper = PaperEstimator.estimate(bitmap)
                val marks = MarkDetector.detect(
                    boxes = recognized.map { it.box },
                    reader = BitmapRegionReader(bitmap),
                    paper = paper,
                )
                recognized.mapIndexed { index, word ->
                    val mark = marks.getOrNull(index)
                    word.copy(
                        highlighted = mark?.highlighted ?: false,
                        underlined = mark?.underlined ?: false,
                    )
                }
            }
            ReviewUiState.Ready(
                bitmap = bitmap,
                words = words,
                blurScore = blurScore,
                isBlurry = BlurDetector.isBlurry(blurScore),
                acceptedBlurry = savedStateHandle.get<Boolean>(KEY_ACCEPTED_BLURRY) ?: false,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ReviewUiState.Error
        }
    }

    companion object {
        // Keys in SavedStateHandle survive process death.
        private const val KEY_SHEET_WORD = "review_sheet_word"
        private const val KEY_ACCEPTED_BLURRY = "review_accepted_blurry"

        fun factory(imagePath: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PageWordsApplication
                ReviewViewModel(
                    imagePath = imagePath,
                    recognizer = application.pageRecognizer,
                    dictionary = application.dictionaryRepository,
                    bookRepository = application.bookRepository,
                    activeBookStore = application.activeBookStore,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}
