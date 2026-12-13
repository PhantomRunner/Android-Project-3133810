package com.example.cyberpunktcg.data.model

// Keep the fields that both catalog cards and deck cards need for search and sort.
interface BrowsableCard {
    val id: String
    val name: String
    val type: CardType
    val color: CardColor
    val cost: Int?
    val power: Int?
    val ram: Int?
}
