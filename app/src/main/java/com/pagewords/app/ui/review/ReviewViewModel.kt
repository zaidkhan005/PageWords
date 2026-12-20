package com.pagewords.app.ui.review

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pagewords.app.PageWordsApplication
import com.pagewords.app.data.scan.DetectedWord
import com.pagewords.app.data.scan.ImageLoader
import com.pagewords.app.data.scan.PageRecognizer
import com.pagewords.app.scan.BlurDetector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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

class ReviewViewModel(
    private val imagePath: String,
    private val recognizer: PageRecognizer,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReviewUiState>(ReviewUiState.Loading)
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { analyze() }
    }

    /** The reader chose to keep a blurry photo: show the detected words. */
    fun usePhotoAnyway() {
        val current = _uiState.value
        if (current is ReviewUiState.Ready) {
            _uiState.value = current.copy(acceptedBlurry = true)
        }
    }

    private suspend fun analyze() {
        _uiState.value = try {
            val bitmap = withContext(Dispatchers.Default) {
                ImageLoader.loadUpright(imagePath)
            }
            val blurScore = withContext(Dispatchers.Default) {
                BlurDetector.computeBlurScore(bitmap)
            }
            val words = recognizer.recognize(bitmap)
            ReviewUiState.Ready(
                bitmap = bitmap,
                words = words,
                blurScore = blurScore,
                isBlurry = BlurDetector.isBlurry(blurScore),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ReviewUiState.Error
        }
    }

    companion object {
        fun factory(imagePath: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PageWordsApplication
                ReviewViewModel(imagePath, application.pageRecognizer)
            }
        }
    }
}
