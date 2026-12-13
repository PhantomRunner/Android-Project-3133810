package com.example.cyberpunktcg.ui.decks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.data.model.CardColor
import com.example.cyberpunktcg.data.model.CardType
import com.example.cyberpunktcg.data.model.Deck
import com.example.cyberpunktcg.domain.DeckValidation
import com.example.cyberpunktcg.ui.browser.CardBrowser
import com.example.cyberpunktcg.ui.browser.CardBrowserState
import com.example.cyberpunktcg.ui.browser.CardSortField
import com.example.cyberpunktcg.ui.browser.SortDirection
import com.example.cyberpunktcg.ui.components.CardArtworkFrame
import com.example.cyberpunktcg.ui.components.CardBrowserStats
import com.example.cyberpunktcg.ui.components.labelResId

// Show owned Main cards and cards already in the draft. The editor checks what can be added.
@Composable
internal fun DeckCardsScreen(
    deck: Deck?,
    validation: DeckValidation?,
    cards: List<Card>,
    state: CardBrowserState,
    onQueryChange: (String) -> Unit,
    onTypesChange: (Set<CardType>) -> Unit,
    onColorsChange: (Set<CardColor>) -> Unit,
    onSortFieldChange: (CardSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    canAddCard: (String) -> Boolean,
    ownedQuantity: (String) -> Int,
    onAddCard: (String) -> Unit,
    onRemoveCard: (String) -> Unit,
    onBackToDecks: () -> Unit,
) {
    if (deck == null) {
        DeckNotFoundScreen(onBackToDecks)
        return
    }
    CardBrowser(
        cards = cards,
        itemKey = Card::id,
        state = state,
        onQueryChange = onQueryChange,
        onTypesChange = onTypesChange,
        onColorsChange = onColorsChange,
        onSortFieldChange = onSortFieldChange,
        onSortDirectionChange = onSortDirectionChange,
        // Pick Legends in the editor. They are left out of the Main browser.
        availableTypes = CardType.entries.filter { it != CardType.LEGEND },
        header = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        deck.name.ifBlank { stringResource(R.string.unnamed_draft) },
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            stringResource(R.string.deck_main_count, deck.mainCardCount),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (validation != null) DeckAllowedColorsText(validation)
                    }
                    Text(
                        stringResource(R.string.deck_cards_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        cardContent = { card ->
            // Show how many copies are in the draft next to how many the player owns.
            val quantity = deck.items.firstOrNull { it.cardId == card.id }?.quantity ?: 0
            val addLabel = stringResource(R.string.add_card_copy, card.name)
            val removeLabel = stringResource(R.string.remove_card_copy, card.name)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeckBrowserCardPreview(card)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            stringResource(R.string.deck_card_copies, quantity),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (quantity > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            stringResource(R.string.collection_owned_count, ownedQuantity(card.id)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedIconButton(onClick = { onRemoveCard(card.id) }, enabled = quantity > 0) {
                            Icon(painterResource(R.drawable.ic_remove), contentDescription = removeLabel)
                        }
                        FilledTonalIconButton(onClick = { onAddCard(card.id) }, enabled = canAddCard(card.id)) {
                            Icon(painterResource(R.drawable.ic_add), contentDescription = addLabel)
                        }
                    }
                    if (validation != null && card.color !in validation.allowedColors) {
                        CardColorWarningText(card)
                    }
                    validation?.ramWarnings?.firstOrNull { it.cardId == card.id }?.let { warning ->
                        CardRamWarningText(warning)
                    }
                }
            }
        },
    )
}

// Put the art and stats above the copy buttons so the player can check them here.
@Composable
private fun DeckBrowserCardPreview(card: Card) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CardArtworkFrame(card.imagePath, card.color, Modifier.fillMaxWidth())
        Text(
            card.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (card.subtitle.isNotBlank()) {
            Text(
                card.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(stringResource(card.type.labelResId), style = MaterialTheme.typography.labelMedium)
        CardBrowserStats(card, card.powerLabel, MaterialTheme.typography.labelMedium)
    }
}
