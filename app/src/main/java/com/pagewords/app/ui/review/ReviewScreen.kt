package com.pagewords.app.ui.review

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pagewords.app.R
import com.pagewords.app.data.dictionary.DictionarySense
import com.pagewords.app.data.dictionary.LookupResult
import com.pagewords.app.data.dictionary.WordForms
import com.pagewords.app.data.scan.DetectedWord
import com.pagewords.app.data.scan.ScanFiles
import com.pagewords.app.scan.ImageGeometry
import kotlinx.coroutines.launch

private val WordBoxColor = Color(0xFFFFB300)
private val HighlightMarkColor = Color(0xFF8E24AA)
private val UnderlineMarkColor = Color(0xFF1E88E5)
private const val MIN_SCALE = 1f
private const val MAX_SCALE = 5f
private val TouchPadding = 12.dp
private const val MAX_PAGE_NUMBER_DIGITS = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    imageFileName: String,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val imagePath = remember(imageFileName) {
        ScanFiles.scanFile(context, imageFileName).absolutePath
    }
    val viewModel: ReviewViewModel = viewModel(
        key = imageFileName,
        factory = ReviewViewModel.factory(imagePath),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val wordLookup by viewModel.wordLookup.collectAsStateWithLifecycle()
    val activeBook by viewModel.activeBook.collectAsStateWithLifecycle()
    val saveOutcome by viewModel.saveOutcome.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Show a short message when a save or an update finished (no conflicts left).
    val outcome = saveOutcome
    LaunchedEffect(outcome) {
        if (outcome != null && outcome.conflicts.isEmpty()) {
            val message = when {
                outcome.updatedCount > 0 -> context.resources.getQuantityString(
                    R.plurals.save_updated_message,
                    outcome.updatedCount,
                    outcome.updatedCount,
                )
                outcome.savedCount > 0 -> context.resources.getQuantityString(
                    R.plurals.save_saved_message,
                    outcome.savedCount,
                    outcome.savedCount,
                    outcome.bookName,
                )
                else -> null
            }
            viewModel.dismissSaveOutcome()
            if (message != null) {
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.review_title)) },
                navigationIcon = {
                    IconButton(onClick = onRetake) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        when (val state = uiState) {
            ReviewUiState.Loading -> LoadingState(modifier = contentModifier)
            ReviewUiState.Error -> ErrorState(onRetake = onRetake, modifier = contentModifier)
            is ReviewUiState.Ready -> ReviewContent(
                state = state,
                wordLookup = wordLookup,
                activeBookName = activeBook?.name,
                isSaving = isSaving,
                onWordTapped = viewModel::onWordTapped,
                onDismissWordLookup = viewModel::dismissWordLookup,
                onSaveWords = viewModel::saveSelectedWords,
                onRetake = onRetake,
                onUseAnyway = viewModel::usePhotoAnyway,
                modifier = contentModifier,
            )
        }
    }

    // Words that are already in the book: tell the reader and offer to update the context.
    if (outcome != null && outcome.conflicts.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::keepExistingWords,
            title = { Text(stringResource(R.string.save_conflict_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.save_conflict_message,
                        outcome.bookName,
                        outcome.conflicts.joinToString("\n") { "• ${it.word}" },
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::updateConflictContexts) {
                    Text(stringResource(R.string.save_conflict_update))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::keepExistingWords) {
                    Text(stringResource(R.string.save_conflict_keep))
                }
            },
        )
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.review_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorState(
    onRetake: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.review_error),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetake) {
            Text(stringResource(R.string.review_retake))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewContent(
    state: ReviewUiState.Ready,
    wordLookup: WordLookupUiState?,
    activeBookName: String?,
    isSaving: Boolean,
    onWordTapped: (String) -> Unit,
    onDismissWordLookup: () -> Unit,
    onSaveWords: (Set<Int>, Int?) -> Unit,
    onRetake: () -> Unit,
    onUseAnyway: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(state.bitmap) { state.bitmap.asImageBitmap() }

    // Selection, zoom, pan and the save dialog survive rotation and process death.
    // Highlighted and underlined words start selected; the reader can change that.
    var selectedIndices by rememberSaveable {
        mutableStateOf(
            state.words.indices.filter { state.words[it].marked }.toIntArray(),
        )
    }
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var offsetX by rememberSaveable { mutableFloatStateOf(0f) }
    var offsetY by rememberSaveable { mutableFloatStateOf(0f) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var pageText by rememberSaveable { mutableStateOf("") }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }

    // Values read inside the gesture handler must always be the latest ones.
    val words by rememberUpdatedState(state.words)
    val bitmapWidth by rememberUpdatedState(state.bitmap.width)
    val bitmapHeight by rememberUpdatedState(state.bitmap.height)
    val currentOnWordTapped by rememberUpdatedState(onWordTapped)

    Column(
        modifier = modifier.padding(horizontal = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .onSizeChanged { viewSize = it }
                .pointerInput(Unit) {
                    // 12 dp padding around each word box makes small words easier to tap.
                    val touchPaddingPx = TouchPadding.toPx()

                    fun wordIndexAt(screenPosition: Offset): Int? {
                        val contentPosition = Offset(
                            x = (screenPosition.x - offsetX) / scale,
                            y = (screenPosition.y - offsetY) / scale,
                        )
                        return findWordAt(
                            position = contentPosition,
                            words = words,
                            bitmapWidth = bitmapWidth,
                            bitmapHeight = bitmapHeight,
                            viewWidth = viewSize.width.toFloat(),
                            viewHeight = viewSize.height.toFloat(),
                            paddingPx = touchPaddingPx / scale,
                        )
                    }

                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val downPosition = firstDown.position
                        var transforming = false
                        var selecting = false
                        var anchorIndex: Int? = null
                        var lastRangeEnd: Int? = null

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break

                            if (pressed.size >= 2) {
                                // Two fingers: pinch to zoom and pan around the centroid.
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = true)
                                if (centroid.isSpecified) {
                                    val newScale = (scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                                    val zoomFactor = newScale / scale
                                    val currentOffset = Offset(offsetX, offsetY)
                                    val moved =
                                        centroid - (centroid - currentOffset) * zoomFactor + pan
                                    val clamped = clampOffset(
                                        offset = moved,
                                        scale = newScale,
                                        width = viewSize.width.toFloat(),
                                        height = viewSize.height.toFloat(),
                                    )
                                    scale = newScale
                                    offsetX = clamped.x
                                    offsetY = clamped.y
                                }
                                transforming = true
                                selecting = false
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (!transforming) {
                                // One finger: a tap selects a word, a drag selects a range.
                                val change = pressed.first()
                                if (!selecting &&
                                    (change.position - downPosition).getDistance() > viewConfiguration.touchSlop
                                ) {
                                    selecting = true
                                    anchorIndex = wordIndexAt(downPosition)
                                    lastRangeEnd = null
                                }
                                if (selecting) {
                                    val anchor = anchorIndex
                                    if (anchor != null) {
                                        val current = wordIndexAt(change.position)
                                        if (current != null && current != lastRangeEnd) {
                                            lastRangeEnd = current
                                            selectedIndices = if (anchor <= current) {
                                                IntArray(current - anchor + 1) { anchor + it }
                                            } else {
                                                IntArray(anchor - current + 1) { current + it }
                                            }
                                        }
                                    }
                                    change.consume()
                                }
                            }
                        }

                        if (!transforming && !selecting) {
                            // A tap (no drag, no pinch).
                            val index = wordIndexAt(downPosition)
                            if (index != null) {
                                selectedIndices = if (index in selectedIndices) {
                                    selectedIndices.filter { it != index }.toIntArray()
                                } else {
                                    selectedIndices + index
                                }
                                currentOnWordTapped(words[index].text)
                            }
                        }
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                        transformOrigin = TransformOrigin(0f, 0f)
                    },
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = stringResource(R.string.review_photo_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                // The image is drawn with ContentScale.Fit in this same box, so
                // mapBoxToView gives the exact place of each word before zoom/pan.
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokeWidth = 2.dp.toPx()
                    val selectedStrokeWidth = 3.dp.toPx()
                    val markStrokeWidth = 2.dp.toPx()
                    val markGap = 3.dp.toPx()
                    words.forEachIndexed { index, word ->
                        val viewBox = ImageGeometry.mapBoxToView(
                            box = word.box,
                            bitmapWidth = bitmapWidth,
                            bitmapHeight = bitmapHeight,
                            viewWidth = size.width,
                            viewHeight = size.height,
                        )
                        val topLeft = Offset(viewBox.left, viewBox.top)
                        val boxSize = Size(viewBox.width, viewBox.height)
                        // Detected marks: a purple box for highlight, a blue line for underline.
                        if (word.highlighted) {
                            drawRect(
                                color = HighlightMarkColor,
                                topLeft = Offset(viewBox.left - markGap, viewBox.top - markGap),
                                size = Size(
                                    viewBox.width + 2 * markGap,
                                    viewBox.height + 2 * markGap,
                                ),
                                style = Stroke(width = markStrokeWidth),
                            )
                        }
                        if (word.underlined) {
                            val lineY = viewBox.bottom + markGap
                            drawLine(
                                color = UnderlineMarkColor,
                                start = Offset(viewBox.left - markGap, lineY),
                                end = Offset(viewBox.right + markGap, lineY),
                                strokeWidth = markStrokeWidth,
                            )
                        }
                        if (index in selectedIndices) {
                            drawRect(
                                color = WordBoxColor.copy(alpha = 0.35f),
                                topLeft = topLeft,
                                size = boxSize,
                            )
                            drawRect(
                                color = WordBoxColor,
                                topLeft = topLeft,
                                size = boxSize,
                                style = Stroke(width = selectedStrokeWidth),
                            )
                        } else {
                            drawRect(
                                color = WordBoxColor,
                                topLeft = topLeft,
                                size = boxSize,
                                style = Stroke(width = strokeWidth),
                            )
                        }
                    }
                }
            }
        }

        when {
            state.showBlurPrompt -> PromptPanel(
                title = stringResource(R.string.review_blur_title),
                message = stringResource(R.string.review_blur_message),
                primaryLabel = stringResource(R.string.review_retake),
                onPrimary = onRetake,
                secondaryLabel = stringResource(R.string.review_use_anyway),
                onSecondary = onUseAnyway,
            )

            state.showNoText -> PromptPanel(
                title = stringResource(R.string.review_no_text_title),
                message = stringResource(R.string.review_no_text_message),
                primaryLabel = stringResource(R.string.review_retake),
                onPrimary = onRetake,
            )

            else -> WordsFoundPanel(
                wordCount = state.words.size,
                highlightedCount = state.words.count { it.highlighted },
                underlinedCount = state.words.count { it.underlined },
                selectedCount = selectedIndices.size,
                activeBookName = activeBookName,
                isSaving = isSaving,
                onSaveClick = { showSaveDialog = true },
                onRetake = onRetake,
            )
        }
    }

    if (showSaveDialog && activeBookName != null) {
        SaveDialog(
            bookName = activeBookName,
            selectedCount = selectedIndices.size,
            pageText = pageText,
            onPageTextChange = { pageText = it },
            onConfirm = {
                showSaveDialog = false
                onSaveWords(selectedIndices.toSet(), pageText.trim().toIntOrNull())
            },
            onDismiss = { showSaveDialog = false },
        )
    }

    if (wordLookup != null) {
        ModalBottomSheet(
            onDismissRequest = onDismissWordLookup,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            WordLookupSheet(
                state = wordLookup,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            )
        }
    }
}

/** Index of the word under [position] (in untransformed view pixels), or null. */
private fun findWordAt(
    position: Offset,
    words: List<DetectedWord>,
    bitmapWidth: Int,
    bitmapHeight: Int,
    viewWidth: Float,
    viewHeight: Float,
    paddingPx: Float,
): Int? {
    var bestIndex: Int? = null
    var bestArea = Float.MAX_VALUE
    words.forEachIndexed { index, word ->
        val box = ImageGeometry.mapBoxToView(
            box = word.box,
            bitmapWidth = bitmapWidth,
            bitmapHeight = bitmapHeight,
            viewWidth = viewWidth,
            viewHeight = viewHeight,
        )
        val inside = position.x >= box.left - paddingPx &&
            position.x <= box.right + paddingPx &&
            position.y >= box.top - paddingPx &&
            position.y <= box.bottom + paddingPx
        if (inside) {
            // When padded boxes overlap, pick the smallest word (most specific).
            val area = (box.width + 2 * paddingPx) * (box.height + 2 * paddingPx)
            if (area < bestArea) {
                bestArea = area
                bestIndex = index
            }
        }
    }
    return bestIndex
}

/** Keeps the zoomed photo covering the view: no empty space on any side. */
private fun clampOffset(offset: Offset, scale: Float, width: Float, height: Float): Offset {
    val minX = width - width * scale
    val minY = height - height * scale
    return Offset(
        x = offset.x.coerceIn(minX, 0f),
        y = offset.y.coerceIn(minY, 0f),
    )
}

@Composable
private fun SaveDialog(
    bookName: String,
    selectedCount: Int,
    pageText: String,
    onPageTextChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.save_dialog_title, bookName),
                maxLines = 2,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = pluralStringResource(
                        R.plurals.save_selected_count,
                        selectedCount,
                        selectedCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pageText,
                    onValueChange = { newValue ->
                        if (newValue.length <= MAX_PAGE_NUMBER_DIGITS && newValue.all { it.isDigit() }) {
                            onPageTextChange(newValue)
                        }
                    },
                    label = { Text(stringResource(R.string.save_page_number_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onConfirm() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.save_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}

@Composable
private fun WordLookupSheet(
    state: WordLookupUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = state.word,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        when (state) {
            is WordLookupUiState.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                )
                Text(
                    text = stringResource(R.string.dictionary_looking_up),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is WordLookupUiState.Loaded -> when (val result = state.result) {
                is LookupResult.Found -> {
                    if (!result.matchedWord.equals(WordForms.normalize(state.word), ignoreCase = true)) {
                        Text(
                            text = stringResource(R.string.dictionary_base_form, result.matchedWord),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    result.senses.forEach { sense ->
                        SenseRow(sense)
                    }
                }

                LookupResult.NotFound -> Text(
                    text = stringResource(R.string.dictionary_no_definition),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                LookupResult.Unavailable -> Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.dictionary_unavailable_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.dictionary_unavailable_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SenseRow(sense: DictionarySense) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = sense.partOfSpeech,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = sense.definition,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        sense.example?.let { example ->
            Text(
                text = "\u201c$example\u201d",
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PromptPanel(
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        if (secondaryLabel != null && onSecondary != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onSecondary,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(secondaryLabel, maxLines = 2, textAlign = TextAlign.Center)
                }
                Button(
                    onClick = onPrimary,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(primaryLabel)
                }
            }
        } else {
            Button(
                onClick = onPrimary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(primaryLabel)
            }
        }
    }
}

@Composable
private fun WordsFoundPanel(
    wordCount: Int,
    highlightedCount: Int,
    underlinedCount: Int,
    selectedCount: Int,
    activeBookName: String?,
    isSaving: Boolean,
    onSaveClick: () -> Unit,
    onRetake: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedCount > 0) {
                        pluralStringResource(
                            R.plurals.review_selected_count,
                            selectedCount,
                            selectedCount,
                        )
                    } else {
                        pluralStringResource(R.plurals.review_words_found, wordCount, wordCount)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.review_select_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (highlightedCount + underlinedCount > 0) {
                    Text(
                        text = stringResource(
                            R.string.review_marks_found,
                            highlightedCount,
                            underlinedCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.review_marks_legend),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = onRetake) {
                Text(stringResource(R.string.review_retake))
            }
        }
        if (selectedCount > 0) {
            if (activeBookName != null) {
                Button(
                    onClick = onSaveClick,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        pluralStringResource(
                            R.plurals.save_button,
                            selectedCount,
                            selectedCount,
                        ),
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.save_no_book_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
