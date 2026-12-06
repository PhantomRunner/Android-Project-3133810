package com.example.cyberpunktcg.ui.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.local.collection.CollectionPrinting
import com.example.cyberpunktcg.ui.components.CardBrowserPreview
import com.example.cyberpunktcg.ui.components.CardDetailsContent

@Composable
internal fun CollectionCardPreview(
    printing: CollectionPrinting,
    onClick: () -> Unit,
    actionLabel: String? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val card = printing.card
    CardBrowserPreview(
        card = card,
        subtitle = card.subtitle,
        imagePath = printing.printing.imagePath,
        powerLabel = card.powerLabel,
        onClick = onClick,
        actionLabel = actionLabel,
        footer = footer,
    )
}

@Composable
internal fun CollectionCardDetailsScreen(printing: CollectionPrinting?) {
    if (printing == null) {
        CollectionMessage(stringResource(R.string.card_not_found))
        return
    }
    val card = printing.card
    CardDetailsContent(
        card = card,
        subtitle = card.subtitle,
        imagePath = printing.printing.imagePath,
        powerLabel = card.powerLabel,
        unitTypes = card.unitTypes,
        showsSell = card.eddies == true,
        editionContent = {
            PrintingLabel(printing, includeVariantAndFinish = true)
            Text(stringResource(R.string.collection_owned_count, printing.quantity))
        },
    )
}

@Composable
internal fun PrintingLabel(
    printing: CollectionPrinting,
    includeVariantAndFinish: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Text(
        stringResource(R.string.collection_printing_label, printing.cardSet.name, printing.printing.collectorNumber),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
    if (includeVariantAndFinish) {
        val unknown = stringResource(R.string.collection_unknown_value)
        Text(stringResource(R.string.collection_variant, printing.printing.variant ?: unknown))
        Text(stringResource(R.string.collection_finish, printing.printing.finish ?: unknown))
    }
}

// Send the printing ID and the requested change to the caller, which owns the quantity.
@Composable
internal fun OwnedQuantityControls(printing: CollectionPrinting, onChangeQuantity: (String, Int) -> Unit) {
    val removeLabel = stringResource(R.string.remove_card_copy, printing.card.name)
    val addLabel = stringResource(R.string.add_card_copy, printing.card.name)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.collection_owned_count, printing.quantity),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(end = 4.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedIconButton(
                onClick = { onChangeQuantity(printing.printing.id, -1) },
                enabled = printing.quantity > 0,
            ) {
                Icon(painterResource(R.drawable.ic_remove), contentDescription = removeLabel)
            }
            FilledTonalIconButton(
                onClick = { onChangeQuantity(printing.printing.id, 1) },
                enabled = printing.quantity < Int.MAX_VALUE,
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = addLabel)
            }
        }
    }
}

@Composable
internal fun QuantitySaveError(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.collection_quantity_failed),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier,
    )
}

@Composable
internal fun CollectionMessage(message: String, action: @Composable () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        action()
    }
}
