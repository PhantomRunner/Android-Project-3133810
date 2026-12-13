package com.example.cyberpunktcg.ui.home

import androidx.compose.runtime.Composable
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.data.model.Deck
import com.example.cyberpunktcg.ui.components.DeckSummaryCard

// Use the same deck card as My Decks, with just a tap to open the editor.
@Composable
internal fun HomeDeckCard(deck: Deck, legends: List<Card>, onClick: () -> Unit) {
    DeckSummaryCard(deck = deck, legends = legends, onClick = onClick)
}
