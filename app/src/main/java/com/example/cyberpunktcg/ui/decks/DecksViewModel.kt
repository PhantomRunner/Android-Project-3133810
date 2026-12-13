package com.example.cyberpunktcg.ui.decks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyberpunktcg.data.local.decks.DeckRepository
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.data.model.CardType
import com.example.cyberpunktcg.data.model.Deck
import com.example.cyberpunktcg.data.model.DeckItem
import java.util.UUID
import com.example.cyberpunktcg.domain.DeckValidation
import com.example.cyberpunktcg.domain.countCardCopies
import com.example.cyberpunktcg.domain.validateDeck
import com.example.cyberpunktcg.domain.selectedLegendColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Home shows saved decks. The editor keeps its changes in a draft until Save.
internal class DecksViewModel(private val repository: DeckRepository) : ViewModel() {
    var decks: List<Deck> by mutableStateOf(emptyList())
        private set

    // Keep one draft per deck when the user switches screens or rotates.
    // Unsaved drafts are lost if Android stops the app process.
    private var workingCopies: Map<String, Deck> by mutableStateOf(emptyMap())
    private var previewOrders: Map<String, List<String>> by mutableStateOf(emptyMap())

    private var cards: List<Card> by mutableStateOf(emptyList())
    private var ownedQuantities: Map<String, Int> by mutableStateOf(emptyMap())
    var isLoading by mutableStateOf(true)
        private set
    var loadFailed by mutableStateOf(false)
        private set
    var writeFailed by mutableStateOf(false)
        private set
    var isSaving by mutableStateOf(false)
        private set
    private var loadJob: Job? = null
    private val writes = Mutex()

    val legends: List<Card> get() = cards.filter { it.type == CardType.LEGEND }
    val mainCards: List<Card> get() = cards.filter { it.type != CardType.LEGEND }
    val ownedLegends: List<Card> get() = legends.filter { ownedQuantity(it.id) > 0 }

    init {
        retry()
    }

    // Restart loading after an error. Leave the current job alone if it is still running.
    fun retry() {
        if (loadJob?.isActive == true) return
        isLoading = true
        loadFailed = false
        // viewModelScope keeps the job running through rotation and stops it when the ViewModel
        // is cleared.
        loadJob = viewModelScope.launch {
            try {
                repository.loadCatalog()
                // Update the screen when either the deck list or the owned cards change.
                combine(repository.decks, repository.catalog) { saved, catalog -> saved to catalog }
                    .collect { (saved, catalog) ->
                        decks = saved
                        cards = catalog.cards
                        ownedQuantities = catalog.ownedQuantities
                        // Remove drafts and preview orders for decks no longer in Room.
                        workingCopies = workingCopies.filterKeys { id -> saved.any { it.id == id } }
                        previewOrders = previewOrders.filterKeys { id -> saved.any { it.id == id } }
                        isLoading = false
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                loadFailed = true
                isLoading = false
            }
        }
    }

    fun ownedQuantity(cardId: String): Int = ownedQuantities[cardId] ?: 0

    fun findCard(cardId: String?): Card? = cards.firstOrNull { it.id == cardId }

    // Keep cards already in the draft visible at zero owned copies so they can be removed.
    fun selectableMainCards(deckId: String?): List<Card> {
        val selected = editingDeck(deckId)?.items.orEmpty().map { it.cardId }.toSet()
        return mainCards.filter { ownedQuantity(it.id) > 0 || it.id in selected }
    }

    // Create an empty saved deck before the editor opens.
    suspend fun createDeck(name: String): Deck? {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || isLoading || loadFailed) {
            return null
        }

        val deck = Deck(id = UUID.randomUUID().toString(), name = trimmedName)
        val saved = write {
            repository.createDeck(deck)
            decks = decks.filterNot { it.id == deck.id } + deck
            true
        }
        return deck.takeIf { saved }
    }

    fun findDeck(deckId: String?): Deck? {
        return decks.firstOrNull { it.id == deckId }
    }

    fun randomSavedDeckId(): String? = decks.randomOrNull()?.id

    // Keep the shuffled order while the draft still has the same card IDs.
    fun previewItems(deckId: String?): List<DeckItem> {
        val deck = editingDeck(deckId) ?: return emptyList()
        val order = previewOrders[deck.id] ?: return deck.items
        if (order.toSet() != deck.items.map { it.cardId }.toSet()) return deck.items
        val positions = order.withIndex().associate { it.value to it.index }
        return deck.items.sortedBy { positions.getValue(it.cardId) }
    }

    // Shuffle what Preview shows. Leave the draft itself in the same order.
    fun shufflePreview(deckId: String?) {
        val deck = editingDeck(deckId) ?: return
        val current = previewItems(deckId).map { it.cardId }
        if (current.size < 2) return
        val shuffled = current.shuffled()
        // If the shuffle gives the same order, move the first card to the end.
        val order = if (shuffled == current) current.drop(1) + current.first() else shuffled
        previewOrders = previewOrders + (deck.id to order)
    }

    // Use the draft if there is one. Otherwise show the saved deck.
    fun editingDeck(deckId: String?): Deck? {
        val saved = findDeck(deckId) ?: return null
        return workingCopies[deckId] ?: saved
    }

    // Before going back, compare the draft with the saved deck to see if the player needs a
    // warning.
    fun hasUnsavedChanges(deckId: String?): Boolean {
        return editingDeck(deckId) != findDeck(deckId)
    }

    // Keep the name as typed in the draft. Check it and trim spaces when saving.
    fun renameDeck(deckId: String, name: String) {
        val deck = editingDeck(deckId) ?: return
        workingCopies = workingCopies + (deckId to deck.copy(name = name))
    }

    // The player must own the Legend and its name must be new to the deck.
    fun canAddLegend(deckId: String, cardId: String): Boolean {
        val deck = editingDeck(deckId) ?: return false
        val legend = legends.firstOrNull { it.id == cardId } ?: return false
        if (ownedQuantity(cardId) == 0) return false
        val selectedNames = legends.filter { it.id in deck.legendIds }.map { it.name }
        return deck.legendIds.size < 3 && legend.name !in selectedNames
    }

    // Check the Legend rules again before adding it, even if the button was enabled.
    fun addLegend(deckId: String, cardId: String) {
        if (!canAddLegend(deckId, cardId)) return
        val deck = editingDeck(deckId) ?: return
        workingCopies = workingCopies + (deckId to deck.copy(legendIds = deck.legendIds + cardId))
    }

    // Leave the Main cards where they are. The editor can warn about cards that lost their
    // matching Legend colour.
    fun removeLegend(deckId: String, cardId: String) {
        val deck = editingDeck(deckId) ?: return
        workingCopies = workingCopies + (deckId to deck.copy(legendIds = deck.legendIds - cardId))
    }

    fun cardQuantity(deckId: String, cardId: String): Int {
        return editingDeck(deckId)?.items?.firstOrNull { it.cardId == cardId }?.quantity ?: 0
    }

    // To add a Main card, check its Legend colour, the copy limit and the number owned.
    fun canAddCard(deckId: String, cardId: String): Boolean {
        val deck = editingDeck(deckId) ?: return false
        val card = mainCards.firstOrNull { it.id == cardId } ?: return false
        if (card.color !in selectedLegendColors(deck, cards)) return false
        return countCardCopies(deck.items, cards, card) < 3 && cardQuantity(deckId, cardId) < ownedQuantity(cardId)
    }

    // Keep one line per Main card ID. Adding another copy raises its count.
    fun addCard(deckId: String, cardId: String) {
        if (!canAddCard(deckId, cardId)) return
        val deck = editingDeck(deckId) ?: return
        val quantity = cardQuantity(deckId, cardId)
        val items = if (quantity == 0) {
            deck.items + DeckItem(cardId, 1)
        } else {
            deck.items.map { if (it.cardId == cardId) it.copy(quantity = it.quantity + 1) else it }
        }
        workingCopies = workingCopies + (deckId to deck.copy(items = items))
        previewOrders = previewOrders - deckId
    }

    // Remove the card at zero copies. Changing the count also resets Preview order.
    fun removeCard(deckId: String, cardId: String) {
        val deck = editingDeck(deckId) ?: return
        val items = deck.items.mapNotNull { item ->
            when {
                item.cardId != cardId -> item
                item.quantity > 1 -> item.copy(quantity = item.quantity - 1)
                else -> null
            }
        }
        workingCopies = workingCopies + (deckId to deck.copy(items = items))
        previewOrders = previewOrders - deckId
    }

    // Check the draft against the latest cards and counts so warnings stay up to date.
    fun validation(deckId: String?): DeckValidation? {
        val deck = editingDeck(deckId) ?: return null
        return validateDeck(deck, cards, ownedQuantities)
    }

    // Save the draft as it was when Save was tapped.
    suspend fun saveDraft(deckId: String): Boolean {
        val deck = editingDeck(deckId) ?: return false
        val name = deck.name.trim()
        if (name.isEmpty()) return false
        // Write the name without extra spaces. Use the draft as typed to check for later edits.
        val saved = deck.copy(name = name)
        return write {
            if (!repository.saveDeck(saved)) return@write false
            decks = decks.map { if (it.id == deckId) saved else it }
            // The player can keep editing while Room saves.
            // Clear the draft only if it still matches what we started saving.
            if (workingCopies[deckId] == deck) workingCopies = workingCopies - deckId
            true
        }
    }

    // After deleting the deck, remove its draft and preview order too.
    suspend fun deleteDeck(deckId: String) {
        write {
            repository.deleteDeck(deckId)
            decks = decks.filterNot { it.id == deckId }
            workingCopies = workingCopies - deckId
            previewOrders = previewOrders - deckId
            true
        }
    }

    // Throw away the edits and preview order. Keep the saved deck.
    fun discardChanges(deckId: String) {
        workingCopies = workingCopies - deckId
        previewOrders = previewOrders - deckId
    }

    // Run one database write at a time so create, save and delete cannot overlap.
    private suspend fun write(operation: suspend () -> Boolean): Boolean = writes.withLock {
        isSaving = true
        writeFailed = false
        try {
            operation().also { writeFailed = !it }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            writeFailed = true
            false
        } finally {
            isSaving = false
        }
    }
}
