package com.example.cyberpunktcg.ui.browser

import com.example.cyberpunktcg.data.model.BrowsableCard

// Match the search, types and colours. An empty filter lets every value through.
internal fun <T : BrowsableCard> filterCards(cards: List<T>, state: CardBrowserState): List<T> {
    // Trim extra spaces. A blank search shows all names.
    val query = state.query.trim()
    return cards.filter { card ->
        val matchesName = card.name.contains(query, ignoreCase = true)
        val matchesType = state.selectedTypes.isEmpty() || card.type in state.selectedTypes
        val matchesColor = state.selectedColors.isEmpty() || card.color in state.selectedColors
        matchesName && matchesType && matchesColor
    }
}
