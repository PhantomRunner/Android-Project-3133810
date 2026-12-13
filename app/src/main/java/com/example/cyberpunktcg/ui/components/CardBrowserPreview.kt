package com.example.cyberpunktcg.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.BrowsableCard

// Collection and deck preview share the tile. Each decides what a tap does.
@Composable
internal fun CardBrowserPreview(
    card: BrowsableCard,
    subtitle: String,
    imagePath: String?,
    powerLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
    ) {
        // The whole tile can open the card when it has no buttons. Otherwise only the top does.
        if (footer == null) {
            CardBrowserPreviewBody(card, subtitle, imagePath, powerLabel, actionLabel, onClick)
        } else {
            Column {
                CardBrowserPreviewBody(card, subtitle, imagePath, powerLabel, actionLabel, onClick)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) { footer() }
            }
        }
    }
}

@Composable
private fun CardBrowserPreviewBody(
    card: BrowsableCard,
    subtitle: String,
    imagePath: String?,
    powerLabel: String?,
    actionLabel: String?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClickLabel = actionLabel, role = Role.Button, onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CardArtworkFrame(imagePath, card.color, Modifier.fillMaxWidth())
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                card.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                stringResource(card.type.labelResId),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        CardBrowserStats(card, powerLabel, MaterialTheme.typography.labelMedium)
        if (actionLabel != null) {
            Text(
                actionLabel,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
internal fun CardBrowserStats(card: BrowsableCard, powerLabel: String?, style: TextStyle) {
    // Show the written power value if there is one. Use a dash for a missing stat.
    val unknown = stringResource(R.string.collection_unknown_value)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.collection_card_cost, card.cost?.toString() ?: unknown), style = style)
        Text(stringResource(R.string.collection_card_power, powerLabel ?: card.power?.toString() ?: unknown), style = style)
        Text(stringResource(R.string.collection_card_ram, card.ram?.toString() ?: unknown), style = style)
    }
}
