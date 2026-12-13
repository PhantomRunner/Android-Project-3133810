package com.example.cyberpunktcg.data.model

// The deck screens use this card's stats and art.
data class Card(
    override val id: String,
    override val name: String,
    override val type: CardType,
    override val color: CardColor,
    override val cost: Int?,
    override val power: Int?,
    override val ram: Int?,
    val subtitle: String,
    val unitTypes: List<String>,
    val description: String,
    // Show the written power value if there is one. Sort by the number when it is known.
    val powerLabel: String? = null,
    val eddies: Boolean? = null,
    val imagePath: String? = null,
) : BrowsableCard
