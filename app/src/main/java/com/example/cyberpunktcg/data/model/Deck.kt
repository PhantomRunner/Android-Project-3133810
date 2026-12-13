package com.example.cyberpunktcg.data.model

// A deck keeps card IDs. The editor uses them to find the details when it shows the deck.
data class Deck(
    val id: String,
    val name: String,
    val legendIds: List<String> = emptyList(),
    val items: List<DeckItem> = emptyList(),
) {
    // Three copies of one card take three slots in Main.
    val mainCardCount: Int
        get() = items.sumOf { it.quantity }
}
