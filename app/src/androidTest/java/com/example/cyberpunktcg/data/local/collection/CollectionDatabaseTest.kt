package com.example.cyberpunktcg.data.local.collection

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class CollectionDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "collection-test-${UUID.randomUUID()}.db"
    private lateinit var database: CollectionDatabase

    @Before
    fun openDatabase() {
        database = Room.databaseBuilder(context, CollectionDatabase::class.java, databaseName).build()
    }

    @After
    fun deleteDatabase() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun editionsKeepIndependentQuantitiesAfterImportAndReopen() = runBlocking {
        val catalog = parseCollectionCatalog(SAMPLE_CATALOG)
        val dao = database.collectionDao()
        dao.importCatalog(catalog)

        dao.changeQuantity("paper", 1)
        dao.changeQuantity("paper", 1)
        dao.changeQuantity("foil", 1)
        val updatedCard = catalog.cards.single().copy(name = "Signal Relay")
        dao.importCatalog(catalog.copy(cards = listOf(updatedCard)))
        database.close()
        openDatabase()

        val printings = database.collectionDao().observePrintings().first().associateBy { it.printing.id }
        assertEquals(2, printings.getValue("paper").quantity)
        assertEquals(1, printings.getValue("foil").quantity)
        val card = printings.getValue("foil").card
        assertEquals("Signal Relay", card.name)
        assertEquals(0, card.power)
        assertNull(card.cost)
        assertEquals(listOf("Tech"), card.unitTypes)
    }

    @Test
    fun rapidChangesAreAtomicAndZeroRemovesOwnership() = runBlocking {
        val dao = database.collectionDao()
        dao.importCatalog(parseCollectionCatalog(SAMPLE_CATALOG))
        coroutineScope {
            repeat(12) { launch(Dispatchers.Default) { dao.changeQuantity("paper", 1) } }
        }
        assertEquals(12, dao.observePrintings().first().single { it.printing.id == "paper" }.quantity)

        coroutineScope {
            repeat(13) { launch(Dispatchers.Default) { dao.changeQuantity("paper", -1) } }
        }
        assertNull(dao.observePrintings().first().single { it.printing.id == "paper" }.owned)
    }

    @Test
    fun statisticsObserveQuantityChangesAndSurviveReimportAndReopen() = runBlocking {
        val catalog = parseCollectionCatalog(SAMPLE_CATALOG)
        val dao = database.collectionDao()
        dao.importCatalog(catalog)
        val repository = CollectionRepository(context, dao)
        val updates = Channel<CollectionStatistics>(Channel.UNLIMITED)
        val observer = launch { repository.statistics.collect { updates.send(it) } }
        try {
            assertEquals(CollectionStatistics(0L, 0, 0), withTimeout(5_000) { updates.receive() })
            repository.changeQuantity("paper", 1)
            assertEquals(CollectionStatistics(1L, 1, 1), withTimeout(5_000) { updates.receive() })
            repository.changeQuantity("paper", 1)
            assertEquals(CollectionStatistics(2L, 1, 1), withTimeout(5_000) { updates.receive() })
            repository.changeQuantity("foil", 1)
            assertEquals(CollectionStatistics(3L, 1, 2), withTimeout(5_000) { updates.receive() })
            repository.changeQuantity("foil", -1)
            assertEquals(CollectionStatistics(2L, 1, 1), withTimeout(5_000) { updates.receive() })
            dao.importCatalog(catalog)
        } finally {
            observer.cancelAndJoin()
            updates.close()
        }
        database.close()
        openDatabase()
        val reopened = CollectionRepository(context, database.collectionDao())
        assertEquals(CollectionStatistics(2L, 1, 1), reopened.statistics.first())
    }

    @Test
    fun bundledCatalogSharesAnImportAndSkipsWritesAfterReopen() = runBlocking {
        val reads = AtomicInteger()
        val readAsset = {
            reads.incrementAndGet()
            SAMPLE_CATALOG.encodeToByteArray()
        }
        val ids = setOf("paper", "foil")
        val dao = database.collectionDao()
        val results = coroutineScope {
            List(3) { async(Dispatchers.Default) { dao.loadBundledCatalog(readAsset) } }.awaitAll()
        }
        assertEquals(List(3) { ids }, results)
        assertEquals(1, reads.get())

        database.close()
        openDatabase()
        database.openHelper.writableDatabase.execSQL(
            """
                CREATE TRIGGER reject_reimport BEFORE UPDATE ON cards
                BEGIN SELECT RAISE(ABORT, 'Unexpected catalog reimport'); END
            """.trimIndent(),
        )
        assertEquals(ids, database.collectionDao().loadBundledCatalog(readAsset))
        assertEquals(2, reads.get())
    }

    @Test
    fun failedBundledCatalogUpdateRollsBackAndCanBeRetried() = runBlocking {
        val changedCatalog = SAMPLE_CATALOG.replace("Signal Coil", "Signal Relay")
            .replace("\"foil\"", "\"holo\"")
        database.collectionDao().apply {
            loadBundledCatalog { SAMPLE_CATALOG.encodeToByteArray() }
            changeQuantity("foil", 1)
        }
        database.close()
        openDatabase()

        val dao = database.collectionDao()
        val sqlite = database.openHelper.writableDatabase
        sqlite.execSQL(
            """
                CREATE TRIGGER reject_new_printing BEFORE INSERT ON card_printings
                WHEN NEW.id = 'holo'
                BEGIN SELECT RAISE(ABORT, 'Test import failure'); END
            """.trimIndent(),
        )
        try {
            dao.loadBundledCatalog { changedCatalog.encodeToByteArray() }
            fail("A failed write must fail the bundled catalog import")
        } catch (_: SQLiteConstraintException) {
            val stored = dao.observePrintings().first()
            assertEquals(setOf("paper", "foil"), stored.map { it.printing.id }.toSet())
            assertEquals("Signal Coil", stored.first().card.name)
        }

        sqlite.execSQL("DROP TRIGGER reject_new_printing")
        assertEquals(setOf("paper", "holo"), dao.loadBundledCatalog { changedCatalog.encodeToByteArray() })
        val stored = dao.observePrintings().first().associateBy { it.printing.id }
        assertEquals(1, stored.getValue("foil").quantity)
        assertEquals("Signal Relay", stored.getValue("holo").card.name)
    }

    private companion object {
        const val SAMPLE_CATALOG = """
            {
              "version": 1,
              "sets": [{"id": "relay", "name": "Relay Test Set", "language": "en"}],
              "cards": [{
                "id": "signal", "name": "Signal Coil", "subtitle": "", "type": "GEAR",
                "color": "BLUE", "cost": null, "power": 0, "ram": 1, "unitTypes": ["Tech"]
              }],
              "printings": [
                {"id": "paper", "cardId": "signal", "setId": "relay", "collectorNumber": "001"},
                {"id": "foil", "cardId": "signal", "setId": "relay", "collectorNumber": "001", "finish": "Foil"}
              ]
            }
        """
    }
}
