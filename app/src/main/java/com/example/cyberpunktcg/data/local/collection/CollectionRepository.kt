package com.example.cyberpunktcg.data.local.collection

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException

internal const val COLLECTION_ASSET_DIRECTORY = "collection"

// Give Collection, Home and Scanner the same list of editions from Room.
internal class CollectionRepository(
    context: Context,
    private val dao: CollectionDao = CollectionDatabase.get(context).collectionDao(),
) {
    private val assets = context.applicationContext.assets

    val printings = dao.observePrintings()
    // Count cards off the main thread. Send Home a new total only when the numbers change.
    val statistics = printings.map(::calculateCollectionStatistics)
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    // Read the file off the main thread. Some builds may not include a catalog.
    suspend fun loadCatalog(): Set<String>? = withContext(Dispatchers.IO) {
        dao.loadBundledCatalog {
            val input = try {
                assets.open("$COLLECTION_ASSET_DIRECTORY/catalog.json")
            } catch (_: FileNotFoundException) {
                return@loadBundledCatalog null
            }
            input.use { it.readBytes() }
        }
    }

    suspend fun changeQuantity(printingId: String, delta: Int): Boolean =
        dao.changeQuantity(printingId, delta)
}
