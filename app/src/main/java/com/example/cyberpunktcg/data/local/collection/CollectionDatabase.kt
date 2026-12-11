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

// Room stores the collection and saved decks in one database.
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

    companion object {
        @Volatile private var instance: CollectionDatabase? = null

        // All callers in this process reuse one database with the application context.
        fun get(context: Context): CollectionDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                CollectionDatabase::class.java,
                "collection.db",
            ).build().also { instance = it }
        }
    }
}

@Dao
internal abstract class CollectionDao {
    private val catalogLoadLock = Mutex()
    private var bundledPrintingIds: Set<String>? = null

    @Transaction
    @Query("SELECT * FROM card_printings ORDER BY id")
    abstract fun observePrintings(): Flow<List<CollectionPrinting>>

    suspend fun loadBundledCatalog(readAsset: () -> ByteArray?): Set<String>? = catalogLoadLock.withLock {
        bundledPrintingIds?.let { return@withLock it }
        val bytes = readAsset() ?: return@withLock null
        val fingerprint = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
        val imported = findCatalogImport(fingerprint) ?: run {
            val catalog = parseCollectionCatalog(bytes.decodeToString())
            val state = CatalogImportEntity(fingerprint, catalog.printings.map { it.id })
            writeCatalog(catalog, state)
            state
        }
        imported.printingIds.toSet().also { bundledPrintingIds = it }
    }

    suspend fun importCatalog(catalog: CollectionCatalog) = catalogLoadLock.withLock {
        bundledPrintingIds = null
        writeCatalog(catalog, state = null)
    }

    @Transaction
    protected open suspend fun writeCatalog(catalog: CollectionCatalog, state: CatalogImportEntity?) {
        if (state != null && findCatalogImport(state.fingerprint) != null) return

        // Upsert keeps existing rows and their ownership references intact.
        upsertSets(catalog.sets)
        upsertCards(catalog.cards)
        upsertPrintings(catalog.printings)
        if (state == null) clearCatalogImport() else upsertCatalogImport(state)
    }

    // Read and update the count in one transaction so two writes cannot use the same old count.
    // A missing ownership row represents zero copies.
    @Transaction
    open suspend fun changeQuantity(printingId: String, delta: Int): Boolean {
        require(delta == -1 || delta == 1)
        val current = findQuantity(printingId) ?: 0
        val quantity = (current.toLong() + delta).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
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
