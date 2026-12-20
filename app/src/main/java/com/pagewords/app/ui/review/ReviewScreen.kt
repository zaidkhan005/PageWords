package com.pagewords.app.ui.review

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pagewords.app.R
import com.pagewords.app.data.scan.ScanFiles
import com.pagewords.app.scan.ImageGeometry

private val WordBoxColor = Color(0xFFFFB300)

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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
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
                onRetake = onRetake,
                onUseAnyway = viewModel::usePhotoAnyway,
                modifier = contentModifier,
            )
        }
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

@Composable
private fun ReviewContent(
    state: ReviewUiState.Ready,
    onRetake: () -> Unit,
    onUseAnyway: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(state.bitmap) { state.bitmap.asImageBitmap() }

    Column(
        modifier = modifier.padding(horizontal = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = stringResource(R.string.review_photo_description),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            // The image is drawn with ContentScale.Fit in this same box, so
            // mapBoxToView gives the exact place of each word on the screen.
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokeWidth = 2.dp.toPx()
                val bitmapWidth = state.bitmap.width
                val bitmapHeight = state.bitmap.height
                state.words.forEach { word ->
                    val viewBox = ImageGeometry.mapBoxToView(
                        box = word.box,
                        bitmapWidth = bitmapWidth,
                        bitmapHeight = bitmapHeight,
                        viewWidth = size.width,
                        viewHeight = size.height,
                    )
                    drawRect(
                        color = WordBoxColor,
                        topLeft = Offset(viewBox.left, viewBox.top),
                        size = Size(viewBox.width, viewBox.height),
                        style = Stroke(width = strokeWidth),
                    )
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
                onRetake = onRetake,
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
    onRetake: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = pluralStringResource(R.plurals.review_words_found, wordCount, wordCount),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.review_boxes_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onRetake) {
            Text(stringResource(R.string.review_retake))
        }
    }
}
