package com.example.cyberpunktcg.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.BrowsableCard

// Share the card details between Collection and decks. Collection can add the edition details.
@Composable
internal fun CardDetailsContent(
    card: BrowsableCard,
    subtitle: String,
    imagePath: String?,
    powerLabel: String?,
    unitTypes: List<String>,
    showsSell: Boolean,
    description: String? = null,
    editionContent: @Composable (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    // Show the same details below the art on narrow screens and beside it on wide screens.
    val details: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            DetailPanel {
                CardBrowserStats(card, powerLabel, MaterialTheme.typography.titleSmall)
                if (unitTypes.isNotEmpty()) {
                    Text(
                        text = unitTypes.joinToString(" • "),
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (showsSell) Text(stringResource(R.string.card_sell_indicator), style = MaterialTheme.typography.bodyMedium)
            }
            if (!description.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailHeading(R.string.card_rules)
                    Text(description, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (editionContent != null) {
                DetailPanel {
                    DetailHeading(R.string.card_edition)
                    editionContent()
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
            // Put the details beside the artwork only when the screen has room for both.
            val wide = maxWidth >= 560.dp
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(
                            R.string.card_type_and_color,
                            stringResource(card.type.labelResId),
                            stringResource(card.color.labelResId),
                        ),
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                    }
                }
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        CardArtworkFrame(imagePath, card.color, Modifier.widthIn(max = 208.dp).fillMaxWidth())
                        details(Modifier.weight(1f))
                    }
                } else {
                    CardArtworkFrame(
                        imagePath,
                        card.color,
                        Modifier.align(Alignment.CenterHorizontally).widthIn(max = 184.dp).fillMaxWidth(),
                    )
                    details(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun DetailPanel(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
private fun DetailHeading(label: Int) {
    Text(
        stringResource(label),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}
