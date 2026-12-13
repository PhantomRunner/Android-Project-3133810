package com.example.cyberpunktcg.data.local.collection

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.Upsert
import com.example.cyberpunktcg.data.local.decks.DeckDao
import com.example.cyberpunktcg.data.local.decks.DeckEntity
import com.example.cyberpunktcg.data.local.decks.DeckItemEntity
import com.example.cyberpunktcg.data.local.decks.DeckLegendEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest

// Decks and the collection use one database because decks refer to cards in the collection.
@Database(
    entities = [
        CardEntity::class, CardSetEntity::class, CardPrintingEntity::class, OwnedPrintingEntity::class,
        DeckEntity::class, DeckLegendEntity::class, DeckItemEntity::class, CatalogImportEntity::class,
    ],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
    exportSchema = true,
)
@TypeConverters(CollectionConverters::class)
internal abstract class CollectionDatabase : RoomDatabase() {
    abstract fun collectionDao(): CollectionDao
    abstract fun deckDao(): DeckDao

    // Share one Room database. Use the app context so Room does not hold on to either Activity.
    companion object {
        @Volatile private var instance: CollectionDatabase? = null

        // Check again after taking the lock. Another caller may have opened the database first.
        fun get(context: Context): CollectionDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                CollectionDatabase::class.java,
                "collection.db",
            ).build().also { instance = it }
        }
    }
}

// The collection uses this DAO to load the catalog and read or change how many copies are
// owned.
@Dao
internal abstract class CollectionDao {
    private val catalogLoadLock = Mutex()
    private var bundledPrintingIds: Set<String>? = null

    // Read each edition with its card, set and owned count. Room sends a new list when those
    // rows change.
    @Transaction
    @Query("SELECT * FROM card_printings ORDER BY id")
    abstract fun observePrintings(): Flow<List<CollectionPrinting>>

    // Return the IDs from the catalog file, or null if the file is missing.
    suspend fun loadBundledCatalog(readAsset: () -> ByteArray?): Set<String>? = catalogLoadLock.withLock {
        // Keep these IDs in memory so the next screen can skip opening the file.
        bundledPrintingIds?.let { return@withLock it }
        val bytes = readAsset() ?: return@withLock null
        val fingerprint = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
        // Save the IDs with a hash of the file. If the file is the same after a restart, skip
        // the import.
        val imported = findCatalogImport(fingerprint) ?: run {
            val catalog = parseCollectionCatalog(bytes.decodeToString())
            val state = CatalogImportEntity(fingerprint, catalog.printings.map { it.id })
            writeCatalog(catalog, state)
            state
        }
        imported.printingIds.toSet().also { bundledPrintingIds = it }
    }

    // A manual import clears the saved check for the app's catalog file.
    suspend fun importCatalog(catalog: CollectionCatalog) = catalogLoadLock.withLock {
        bundledPrintingIds = null
        writeCatalog(catalog, state = null)
    }

    // Save the cards and the import status together. If the write fails, Room rolls back both.
    @Transaction
    protected open suspend fun writeCatalog(catalog: CollectionCatalog, state: CatalogImportEntity?) {
        if (state != null && findCatalogImport(state.fingerprint) != null) return

        // Update rows in place so they keep their links to owned copies.
        upsertSets(catalog.sets)
        upsertCards(catalog.cards)
        upsertPrintings(catalog.printings)
        if (state == null) clearCatalogImport() else upsertCatalogImport(state)
    }

    // Read and write the count together so two taps cannot use the same old count.
    // No row means the user owns zero copies.
    @Transaction
    open suspend fun changeQuantity(printingId: String, delta: Int): Boolean {
        require(delta == -1 || delta == 1)
        val current = findQuantity(printingId) ?: 0
        // Use Long for the sum so adding one to the largest Int does not turn it negative.
        val quantity = (current.toLong() + delta).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        // At zero copies, remove the entry from Owned. The edition stays in the catalog.
        if (quantity == 0) {
            deleteOwned(printingId)
        } else {
            upsertOwned(OwnedPrintingEntity(printingId, quantity))
        }
        return quantity != current
    }

    @Upsert
    protected abstract suspend fun upsertSets(sets: List<CardSetEntity>)

    @Upsert
    protected abstract suspend fun upsertCards(cards: List<CardEntity>)

    @Upsert
    protected abstract suspend fun upsertPrintings(printings: List<CardPrintingEntity>)

    @Query("SELECT * FROM catalog_import WHERE id = 0 AND fingerprint = :fingerprint")
    protected abstract suspend fun findCatalogImport(fingerprint: String): CatalogImportEntity?

    @Upsert
    protected abstract suspend fun upsertCatalogImport(state: CatalogImportEntity)

    @Query("DELETE FROM catalog_import")
    protected abstract suspend fun clearCatalogImport()

    @Upsert
    protected abstract suspend fun upsertOwned(printing: OwnedPrintingEntity)

    @Query("SELECT quantity FROM owned_printings WHERE printingId = :printingId")
    protected abstract suspend fun findQuantity(printingId: String): Int?

    @Query("DELETE FROM owned_printings WHERE printingId = :printingId")
    protected abstract suspend fun deleteOwned(printingId: String)
}
