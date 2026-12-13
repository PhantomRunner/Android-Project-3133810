package com.example.cyberpunktcg.data.local.decks

import android.content.Context
import com.example.cyberpunktcg.data.local.collection.CollectionDatabase
import com.example.cyberpunktcg.data.local.collection.CollectionRepository
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.data.model.Deck
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Give the editor each card's details and total owned count.
internal data class DeckCatalog(val cards: List<Card>, val ownedQuantities: Map<String, Int>)

// This interface lets tests give the deck ViewModel their own data without Room.
internal interface DeckRepository {
    val decks: Flow<List<Deck>>
    val catalog: Flow<DeckCatalog>
    suspend fun loadCatalog()
    suspend fun createDeck(deck: Deck)
    suspend fun saveDeck(deck: Deck): Boolean
    suspend fun deleteDeck(deckId: String)
}

// Read saved decks from Room and get the editor's cards from the collection.
internal class RoomDeckRepository(
    context: Context,
    database: CollectionDatabase = CollectionDatabase.get(context),
) : DeckRepository {
    private val collection = CollectionRepository(context, database.collectionDao())
    private val dao = database.deckDao()

    override val decks = dao.observeDecks().map { decks -> decks.map { it.toDeck() } }
    // A deck uses one ID for all editions of a card. Pick an edition with art for the preview
    // if there is one.
    override val catalog = collection.printings.map { printings ->
        val byCard = printings.groupBy { it.card.id }
        val cards = byCard.values.map { editions ->
            val representative = editions.firstOrNull { it.printing.imagePath != null } ?: editions.first()
            val card = representative.card
            Card(
                id = card.id, name = card.name, subtitle = card.subtitle, type = card.type, color = card.color,
                cost = card.cost, power = card.power, ram = card.ram, unitTypes = card.unitTypes,
                description = "", powerLabel = card.powerLabel, eddies = card.eddies,
                imagePath = representative.printing.imagePath,
            )
        }
        // Add up copies from every edition to see whether the player can use another copy.
        val quantities = byCard.mapValues { (_, editions) ->
            editions.sumOf { it.quantity.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        }
        DeckCatalog(cards, quantities)
    }

    override suspend fun loadCatalog() {
        collection.loadCatalog()
    }

    // Set the time only when the deck is created. Renaming it should not make it look new on
    // Home.
    override suspend fun createDeck(deck: Deck) {
        dao.createDeck(DeckEntity(deck.id, deck.name, System.currentTimeMillis()))
    }

    override suspend fun saveDeck(deck: Deck): Boolean = dao.saveDeck(deck)

    override suspend fun deleteDeck(deckId: String) {
        dao.deleteDeck(deckId)
    }
}
