package com.example.cyberpunktcg.data.model

// The catalog, browser and deck rules use the same list of card types.
enum class CardType {
    // Legends have their own slots in a deck. The other types belong in Main.
    LEGEND,
    UNIT,
    PROGRAM,
    GEAR,
}
