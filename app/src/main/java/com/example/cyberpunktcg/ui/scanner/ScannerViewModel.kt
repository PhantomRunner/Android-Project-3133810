package com.example.cyberpunktcg.ui.scanner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyberpunktcg.data.local.collection.CollectionPrinting
import com.example.cyberpunktcg.ui.collection.ActiveCatalog
import java.io.File
import java.io.IOException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Give the camera and review screens the same photo, text and search results.
internal data class ScannerUiState(
    val photoFile: File? = null,
    val isPreparing: Boolean = true,
    val isCapturing: Boolean = false,
    val hasCaptureError: Boolean = false,
    val ocr: ScannerOcrState = ScannerOcrState.Idle,
    val matchState: ScannerMatchState = ScannerMatchState.Idle,
    val selectedSuggestion: ScannerCardMatch? = null,
)

// Give each shot a file and an ID. The ID tells us which photo the camera result belongs to.
internal data class PhotoCaptureRequest(val id: Long, val file: File)

// Tell the review screen whether reading is in progress, found text, found nothing or failed.
internal sealed interface ScannerOcrState {
    // There is no text result yet.
    data object Idle : ScannerOcrState
    // Show progress while ML Kit reads the photo.
    data object Reading : ScannerOcrState
    // Keep the text for review and for another card search if needed.
    data class Recognized(val text: String) : ScannerOcrState
    // The photo was read but gave no usable text.
    data object Empty : ScannerOcrState
    // Reading failed. The user can retry with the same photo.
    data object Failed : ScannerOcrState
}

// Reading text and finding cards are two steps. The first can work even if the second fails.
internal sealed interface ScannerMatchState {
    // Wait for text before looking for cards.
    data object Idle : ScannerMatchState
    // Wait for the catalog or the card search to finish.
    data object Searching : ScannerMatchState
    // There is no catalog file to search.
    data object CatalogMissing : ScannerMatchState
    // Keep the text so we can try the card search again.
    data object Failed : ScannerMatchState
    // No cards in the list means the search finished with no matches.
    data class Results(val cards: List<ScannerCardMatch>) : ScannerMatchState
}

// Use one confirmation step for manual picks and suggestions.
internal sealed interface ManualAddState {
    // Show the camera or the last photo.
    data object Inactive : ManualAddState
    // Let the user pick an edition without taking a photo.
    data object Browsing : ManualAddState
    // Keep the chosen edition and the screen it came from so Back knows where to go.
    data class Confirming(
        val printing: CollectionPrinting,
        val isSaving: Boolean = false,
        val error: ManualAddError? = null,
        val source: ConfirmationSource = ConfirmationSource.CATALOG,
    ) : ManualAddState
    // Keep the card name for the message after saving.
    data class Added(val printing: CollectionPrinting) : ManualAddState
}

// Show whether saving failed or the count is already at its limit.
internal enum class ManualAddError { SAVE_FAILED, QUANTITY_LIMIT }
// Remember where the choice came from. Cancelling a suggestion goes back to the photo.
internal enum class ConfirmationSource { CATALOG, SUGGESTION }

// Keep the scan when Android recreates the Activity.
// The photo is temporary. Only a card the user confirms is saved to the collection.
internal class ScannerViewModel(
    private val photoDirectory: File,
    private val recognizeText: suspend (File) -> String,
    private val loadCatalog: suspend (retry: Boolean) -> ActiveCatalog,
    private val matchingDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val addOwnedCopy: suspend (String) -> Boolean,
) : ViewModel() {
    var uiState by mutableStateOf(ScannerUiState())
        private set
    var manualAddState by mutableStateOf<ManualAddState>(ManualAddState.Inactive)
        private set

    // Raise this ID when a shot starts or is dropped. Use it to ignore old results.
    private var requestId = 0L
    private var pendingCapture: PhotoCaptureRequest? = null
    private var photoJob: Job? = null
    private var closed = false


    // Delete old photos when a new scan session starts, even after Android stopped the app.
    private val cachePreparation = viewModelScope.async(Dispatchers.IO) {
        try {
            ensurePhotoDirectory()
            val files = photoDirectory.listFiles() ?: throw IOException("Unable to read scanner photo directory")
            files.filter { it.isFile }.forEach { file ->
                if (!file.delete() && file.exists()) throw IOException("Unable to remove old photograph")
            }
            true
        } catch (_: IOException) {
            false
        }
    }

    // Wait for old photo files to be cleared before turning on capture. Show an error if
    // cleanup fails.
    suspend fun prepare() {
        if (!uiState.isPreparing) return
        val prepared = cachePreparation.await()
        if (!closed) uiState = uiState.copy(isPreparing = false, hasCaptureError = !prepared)
    }

    // Mark the shot as started before making the file so another tap cannot start a second
    // shot.
    suspend fun beginCapture(): PhotoCaptureRequest? {
        if (closed || uiState.isPreparing || uiState.isCapturing || uiState.photoFile != null) return null
        val id = ++requestId
        uiState = uiState.copy(isCapturing = true, hasCaptureError = false)
        var file: File? = null
        try {
            withContext(Dispatchers.IO) {
                ensurePhotoDirectory()
                file = File.createTempFile("photo_", ".jpg", photoDirectory)
            }
        } catch (error: CancellationException) {
            deletePhoto(file)
            if (id == requestId) cancelPendingCapture()
            throw error
        } catch (_: IOException) {
            if (id == requestId) uiState = uiState.copy(isCapturing = false, hasCaptureError = true)
            return null
        }
        // Make the file off the main thread. The user may leave or cancel before it is ready.
        if (closed || id != requestId) {
            deletePhoto(file)
            return null
        }
        return PhotoCaptureRequest(id, checkNotNull(file)).also { pendingCapture = it }
    }

    // A camera result can arrive after Retake or after leaving the preview.
    // Only the current request can supply the next photo.
    fun photoCaptured(request: PhotoCaptureRequest) {
        // If a cancelled shot still returns a file, delete it unless it is already open in
        // review.
        if (closed || request != pendingCapture) {
            if (request.file != uiState.photoFile) deletePhoto(request.file)
            return
        }
        pendingCapture = null
        uiState = uiState.copy(photoFile = request.file, isCapturing = false, hasCaptureError = false)
        recognizePhoto(request.file)
    }

    // Show an error only for the current shot. An old error should not stop a new one.
    fun captureFailed(request: PhotoCaptureRequest) {
        if (request.file != uiState.photoFile) deletePhoto(request.file)
        if (!closed && request == pendingCapture) {
            pendingCapture = null
            uiState = uiState.copy(isCapturing = false, hasCaptureError = true)
        }
    }

    // Cancel a shot that is still in progress when the camera closes. Keep a photo already in
    // review.
    fun cancelPendingCapture() {
        if (!uiState.isCapturing) return
        ++requestId
        deletePhoto(pendingCapture?.file)
        pendingCapture = null
        uiState = uiState.copy(isCapturing = false, hasCaptureError = false)
    }

    // Stop the old scan, ignore late results and delete its photo.
    fun reset() {
        ++requestId
        photoJob?.cancel()
        photoJob = null
        deletePhoto(pendingCapture?.file)
        deletePhoto(uiState.photoFile)
        pendingCapture = null
        uiState = uiState.copy(
            photoFile = null,
            isCapturing = false,
            hasCaptureError = false,
            ocr = ScannerOcrState.Idle,
            matchState = ScannerMatchState.Idle,
            selectedSuggestion = null,
        )
    }

    // Read the same photo again if the first try fails.
    fun retryRecognition() {
        val state = uiState
        val photo = state.photoFile ?: return
        if (state.ocr == ScannerOcrState.Failed) recognizePhoto(photo)
    }

    // Try the card search again with the same text.
    fun retryMatching() {
        val state = uiState
        if (state.matchState != ScannerMatchState.Failed) return
        val text = (state.ocr as? ScannerOcrState.Recognized)?.text ?: return
        val photoRequestId = requestId
        uiState = state.copy(matchState = ScannerMatchState.Searching)
        photoJob = viewModelScope.launch { findMatches(text, photoRequestId, retry = true) }
    }

    // Search the catalog only after ML Kit finds text for this photo.
    private fun recognizePhoto(photo: File) {
        val photoRequestId = requestId
        uiState = uiState.copy(ocr = ScannerOcrState.Reading, matchState = ScannerMatchState.Idle)
        photoJob = viewModelScope.launch {
            val result = try {
                val text = recognizeText(photo)
                if (text.isBlank()) ScannerOcrState.Empty else ScannerOcrState.Recognized(text)
            } catch (_: Exception) {
                ensureActive()
                ScannerOcrState.Failed
            }
            ensureActive()
            // Retake can happen while ML Kit is still reading. Ignore text from the old photo.
            if (photoRequestId != requestId) return@launch
            if (result is ScannerOcrState.Recognized) {
                uiState = uiState.copy(ocr = result, matchState = ScannerMatchState.Searching)
                findMatches(result.text, photoRequestId, retry = false)
            } else {
                uiState = uiState.copy(ocr = result)
            }
        }
    }

    // Wait for the catalog, then search it off the main thread.
    private suspend fun findMatches(text: String, photoRequestId: Long, retry: Boolean) {
        val result = try {
            when (val catalog = loadCatalog(retry)) {
                ActiveCatalog.Missing -> ScannerMatchState.CatalogMissing
                ActiveCatalog.Failed -> ScannerMatchState.Failed
                is ActiveCatalog.Ready -> withContext(matchingDispatcher) {
                    ScannerMatchState.Results(matchScannerCards(text, catalog.printings))
                }
            }
        } catch (_: Exception) {
            coroutineContext.ensureActive()
            ScannerMatchState.Failed
        }
        coroutineContext.ensureActive()
        if (photoRequestId == requestId) uiState = uiState.copy(matchState = result)
    }

    // Stop any unfinished shot and close the edition picker before opening manual search.
    fun findCardManually() {
        if (manualAddState != ManualAddState.Inactive) return
        cancelPendingCapture()
        dismissSuggestedEditions()
        manualAddState = ManualAddState.Browsing
    }

    // If the suggested card has more than one edition, ask which one to add.
    fun selectSuggestedCard(cardId: String) {
        if (manualAddState != ManualAddState.Inactive) return
        val results = uiState.matchState as? ScannerMatchState.Results ?: return
        val suggestion = results.cards.firstOrNull { it.card.id == cardId } ?: return
        if (suggestion.editions.size == 1) {
            showSuggestionConfirmation(suggestion.editions.single())
        } else {
            uiState = uiState.copy(selectedSuggestion = suggestion)
        }
    }

    // Only accept an edition from the open suggestion.
    fun selectSuggestedEdition(printingId: String) {
        if (manualAddState != ManualAddState.Inactive) return
        val printing = uiState.selectedSuggestion?.editions
            ?.firstOrNull { it.printing.id == printingId } ?: return
        showSuggestionConfirmation(printing)
    }

    fun dismissSuggestedEditions() {
        uiState = uiState.copy(selectedSuggestion = null)
    }

    private fun showSuggestionConfirmation(printing: CollectionPrinting) {
        dismissSuggestedEditions()
        manualAddState = ManualAddState.Confirming(printing, source = ConfirmationSource.SUGGESTION)
    }

    // Picking an edition opens the confirmation. Wait for another tap before saving.
    fun selectPrinting(printing: CollectionPrinting) {
        if (manualAddState == ManualAddState.Browsing) {
            manualAddState = ManualAddState.Confirming(printing)
        }
    }

    // Go back to the catalog or the photo, depending on where the card was picked.
    fun backFromManualAdd() {
        when (val state = manualAddState) {
            ManualAddState.Browsing -> manualAddState = ManualAddState.Inactive
            is ManualAddState.Confirming -> if (!state.isSaving) {
                manualAddState = when (state.source) {
                    ConfirmationSource.CATALOG -> ManualAddState.Browsing
                    ConfirmationSource.SUGGESTION -> ManualAddState.Inactive
                }
            }
            else -> Unit
        }
    }

    // Add one copy. If saving fails, leave the same edition open for Retry.
    fun confirmPrinting() {
        val confirmation = manualAddState as? ManualAddState.Confirming ?: return
        if (confirmation.isSaving) return
        manualAddState = confirmation.copy(isSaving = true, error = null)
        viewModelScope.launch {
            val error = try {
                if (addOwnedCopy(confirmation.printing.printing.id)) null else ManualAddError.QUANTITY_LIMIT
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ManualAddError.SAVE_FAILED
            }
            // Keep the photo and choice if saving fails. Clear them once the copy is saved.
            if (error == null) {
                reset()
                manualAddState = ManualAddState.Added(confirmation.printing)
            } else {
                manualAddState = confirmation.copy(error = error)
            }
        }
    }

    // Close the success message to return to the camera. The last photo is already gone.
    fun scanAnother() {
        if (manualAddState is ManualAddState.Added) manualAddState = ManualAddState.Inactive
    }

    // Clear the scan when Android clears this ViewModel. Rotation keeps the ViewModel and the
    // photo.
    override fun onCleared() {
        closed = true
        reset()
    }

    private fun ensurePhotoDirectory() {
        if (!photoDirectory.isDirectory && !photoDirectory.mkdirs()) {
            throw IOException("Unable to create scanner photo directory")
        }
    }

    // Delete files in the background, even after the ViewModel's jobs have stopped.
    private fun deletePhoto(file: File?) {

        if (file != null) Dispatchers.IO.asExecutor().execute { file.delete() }
    }
}
