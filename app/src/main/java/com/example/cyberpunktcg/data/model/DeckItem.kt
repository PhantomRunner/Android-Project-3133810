package com.example.cyberpunktcg.data.model

// Keep a single count for each Main card ID. Adding or removing copies changes that count.
data class DeckItem(
    val cardId: String,
    val quantity: Int,
)
