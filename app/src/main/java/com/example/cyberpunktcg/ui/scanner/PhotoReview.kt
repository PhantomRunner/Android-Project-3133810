package com.example.cyberpunktcg.ui.scanner

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.ui.components.CardArtworkFrame
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Show the photo and results for this shot while the live preview is closed.
@Composable
internal fun PhotoReview(
    photo: File,
    ocr: ScannerOcrState,
    matchState: ScannerMatchState,
    onRetake: () -> Unit,
    onRetry: () -> Unit,
    onRetryMatching: () -> Unit,
    onSelectCard: (String) -> Unit,
    onFindManually: () -> Unit,
) {
    var bitmap by remember(photo) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(photo) { mutableStateOf(true) }
    // Load the photo off the main thread when it first appears or changes.
    LaunchedEffect(photo) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                decodeScannerPhoto(photo, maxSide = 1600)
            } catch (_: IOException) {
                null
            }
        }
        isLoading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val photoHeight = (maxHeight * 0.46f).coerceIn(112.dp, 280.dp)
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(photoHeight),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val image = bitmap
                            when {
                                isLoading -> CircularProgressIndicator()
                                image != null -> Image(
                                    bitmap = image.asImageBitmap(),
                                    contentDescription = stringResource(R.string.camera_captured_photo),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                )
                                else -> Text(
                                    stringResource(R.string.camera_photo_unavailable),
                                    modifier = Modifier.padding(16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    // Show the text from the photo even if the catalog search finds no cards.
                    when (ocr) {
                        ScannerOcrState.Idle -> Unit
                        ScannerOcrState.Reading -> ScannerProgress(stringResource(R.string.scanner_ocr_reading))
                        ScannerOcrState.Empty -> ScannerNote(stringResource(R.string.scanner_ocr_empty))
                        ScannerOcrState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.scanner_ocr_failed),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            TextButton(onClick = onRetry) { Text(stringResource(R.string.camera_retry)) }
                        }
                        is ScannerOcrState.Recognized -> {
                            ScannerSuggestions(matchState, onRetryMatching, onSelectCard)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        stringResource(R.string.scanner_ocr_result),
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Text(
                                        ocr.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        ScannerActions(stringResource(R.string.camera_retake), onRetake, onFindManually)
    }
}

// Retry the card search using the text we already have.
@Composable
private fun ScannerSuggestions(
    state: ScannerMatchState,
    onRetry: () -> Unit,
    onSelectCard: (String) -> Unit,
) {
    when (state) {
        ScannerMatchState.Idle -> Unit
        ScannerMatchState.Searching -> ScannerProgress(stringResource(R.string.scanner_matches_searching))
        ScannerMatchState.CatalogMissing -> ScannerNote(stringResource(R.string.collection_catalog_missing))
        ScannerMatchState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.collection_catalog_failed),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.collection_retry)) }
        }
        is ScannerMatchState.Results -> if (state.cards.isEmpty()) {
            ScannerNote(stringResource(R.string.scanner_matches_empty))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.scanner_matches_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                state.cards.forEach { match ->
                    Surface(
                        onClick = { onSelectCard(match.card.id) },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CardArtworkFrame(
                                path = match.editions.firstNotNullOfOrNull { it.printing.imagePath },
                                color = match.card.color,
                                modifier = Modifier.width(52.dp),
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(match.card.name, style = MaterialTheme.typography.titleSmall)
                                if (match.card.subtitle.isNotBlank()) {
                                    Text(
                                        match.card.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (match.isApproximate) {
                                    Text(
                                        stringResource(R.string.scanner_match_possible),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerProgress(message: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        ScannerNote(message)
    }
}

@Composable
private fun ScannerNote(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
