package com.example.cyberpunktcg.ui.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.ui.collection.CollectionMessage
import com.example.cyberpunktcg.ui.components.CardDetailsContent

// Find the deck card by ID. If it is gone, show a message.
@Composable
internal fun CardDetailsScreen(card: Card?) {
    if (card == null) {
        CollectionMessage(stringResource(R.string.card_not_found))
        return
    }
    CardDetailsContent(
        card = card,
        subtitle = card.subtitle,
        imagePath = card.imagePath,
        powerLabel = card.powerLabel,
        unitTypes = card.unitTypes,
        showsSell = card.eddies == true,
        description = card.description,
    )
}
