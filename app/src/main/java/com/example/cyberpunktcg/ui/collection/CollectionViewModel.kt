package com.example.cyberpunktcg.ui.collection

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyberpunktcg.data.local.collection.CollectionPrinting
import com.example.cyberpunktcg.data.local.collection.CollectionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Tell the browser whether the catalog loaded, is missing or could not open.
internal sealed interface CatalogStatus {
    // Wait for the first load or a retry to finish.
    data object Loading : CatalogStatus
    // The app was built without a catalog file.
    data object Missing : CatalogStatus
    // Show Retry if the catalog did not load.
    data object Failed : CatalogStatus
    // Keep these IDs so we can tell the current editions from old ones in Room.
    data class Ready(val printingIds: Set<String>) : CatalogStatus
}

// Scanner needs the edition rows to match text to a card.
internal sealed interface ActiveCatalog {
    // There is no catalog to search.
    data object Missing : ActiveCatalog
    // Let the scanner retry if the catalog could not be read or loaded.
    data object Failed : ActiveCatalog
    // All the current editions are ready for Scanner to search.
    data class Ready(val printings: List<CollectionPrinting>) : ActiveCatalog
}

// Keep the card list, the catalog load result and any save error separate.
internal data class CollectionUiState(
    val printings: List<CollectionPrinting>? = null,
    val catalog: CatalogStatus = CatalogStatus.Loading,
    val readFailed: Boolean = false,
    val saveFailed: Boolean = false,
) {
    // All Cards uses IDs from the current file. Owned can still show older editions.
    fun activeCatalogPrintings(): List<CollectionPrinting>? {
        val readyCatalog = catalog as? CatalogStatus.Ready ?: return null
        val activePrintings = printings?.filter { it.printing.id in readyCatalog.printingIds } ?: return null
        // Wait for Room to send every new edition. The import can finish before the list
        // updates.
        return activePrintings.takeIf { it.size == readyCatalog.printingIds.size }
    }
}

// Collection and Scanner use the same code to load cards and change counts.
internal class CollectionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CollectionRepository(application)
    // Give the screens read-only state so count changes go through the ViewModel.
    private val mutableState = MutableStateFlow(CollectionUiState())
    val state = mutableState.asStateFlow()

    private var observeJob: Job? = null
    private var importJob: Job? = null
    private val quantityChanges = Mutex()

    init {
        retry()
    }

    // Wait until Scanner can use the catalog or show why it is not available.
    suspend fun awaitActiveCatalog(): ActiveCatalog = state.mapNotNull { snapshot ->
        when {
            snapshot.readFailed || snapshot.catalog == CatalogStatus.Failed -> ActiveCatalog.Failed
            snapshot.catalog == CatalogStatus.Missing -> ActiveCatalog.Missing
            else -> snapshot.activeCatalogPrintings()?.let { ActiveCatalog.Ready(it) }
        }
    }.first()

    // Restart only the work that stopped or failed.
    fun retry() {
        // Keep reading Room even if the app has no catalog file.
        if (observeJob?.isActive != true) {
            mutableState.update { it.copy(readFailed = false) }
            observeJob = viewModelScope.launch {
                repository.printings.catch { error ->
                    Log.w(TAG, "Could not read collection", error)
                    mutableState.update { it.copy(readFailed = true) }
                }.collect { printings ->
                    mutableState.update { it.copy(printings = printings) }
                }
            }
        }
        if (importJob?.isActive != true && mutableState.value.catalog !is CatalogStatus.Ready) {
            mutableState.update { it.copy(catalog = CatalogStatus.Loading) }
            importJob = viewModelScope.launch {
                // If loading is cancelled, stop quietly without showing a load error.
                val status = try {
                    val ids = repository.loadCatalog()
                    if (ids == null) CatalogStatus.Missing else CatalogStatus.Ready(ids)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.w(TAG, "Could not load local catalog", error)
                    CatalogStatus.Failed
                }
                mutableState.update { it.copy(catalog = status) }
            }
        }
    }

    // Handle one tap at a time. Room sends the new count after each write.
    fun changeQuantity(printingId: String, delta: Int) {
        viewModelScope.launch {
            quantityChanges.withLock {
                val failed = try {
                    repository.changeQuantity(printingId, delta)
                    false
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.w(TAG, "Could not update collection quantity", error)
                    true
                }
                // Set the error here. Room sends the new count.
                mutableState.update { it.copy(saveFailed = failed) }
            }
        }
    }

    // Use the same log tag when a read, import or count change fails.
    private companion object {
        const val TAG = "CollectionViewModel"
    }
}
