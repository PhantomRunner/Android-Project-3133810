package com.example.cyberpunktcg.data.local.collection

// Home shows how many copies, different cards and different editions the user owns.
internal data class CollectionStatistics(
    val totalCards: Long,
    val uniqueCards: Int,
    val ownedEditions: Int,
)

// Count only owned editions. Two editions of one card still count as one different card.
internal fun calculateCollectionStatistics(printings: List<CollectionPrinting>): CollectionStatistics {
    var totalCards = 0L
    val cardIds = mutableSetOf<String>()
    val printingIds = mutableSetOf<String>()
    printings.forEach { printing ->
        if (printing.quantity > 0) {
            totalCards += printing.quantity.toLong()
            cardIds += printing.card.id
            printingIds += printing.printing.id
        }
    }
    return CollectionStatistics(totalCards, cardIds.size, printingIds.size)
}
